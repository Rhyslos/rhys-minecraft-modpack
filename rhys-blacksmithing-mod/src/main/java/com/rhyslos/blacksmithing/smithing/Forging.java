package com.rhyslos.blacksmithing.smithing;

import net.minecraft.core.registries.Registries;
import com.rhyslos.blacksmithing.Blacksmithing;
import com.rhyslos.blacksmithing.BlacksmithingConfig;
import com.rhyslos.blacksmithing.metal.Hot;
import com.rhyslos.blacksmithing.metal.Metal;
import com.rhyslos.blacksmithing.metal.Shape;
import com.rhyslos.blacksmithing.registry.ModBlocks;
import com.rhyslos.blacksmithing.registry.ModComponents;
import com.rhyslos.blacksmithing.registry.ModItems;
import com.rhyslos.rhylib.skills.SkillBox;
import com.rhyslos.rhylib.skills.Skills;
import com.rhyslos.blacksmithing.registry.ModParticles;
import com.rhyslos.rhylib.network.PlayerActions;
import com.rhyslos.rhylib.network.PlayerLooks;
import com.rhyslos.rhylib.shared.ArmourPieces;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** Everything that happens at an anvil: laying metal on it, hammering it and taking it off again. */
public final class Forging {
    /** Good enough for a flat stone. An iron anvil needs a real smithing hammer. */
    public static final TagKey<Item> CRUDE_HAMMERS = TagKey.create(Registries.ITEM, Blacksmithing.id("crude_hammers"));
    public static final TagKey<Item> HAMMERS = TagKey.create(Registries.ITEM, Blacksmithing.id("hammers"));

    public static final ResourceLocation BEGIN = Blacksmithing.id("begin_piece");
    public static final ResourceLocation RAISE = Blacksmithing.id("raise_hammer");
    public static final ResourceLocation STRIKE = Blacksmithing.id("strike");
    /** Goes up by one each time the hammer goes up or down, so it's up when the number is odd. */
    public static final ResourceLocation HAMMERING = Blacksmithing.id("hammering");

    private static final int REPAIRS = 10_000;
    /** Which shape of a piece of armour you picked is sent together with the number of the piece. */
    private static final int SHAPE_BIT = 20;
    private static final List<String> ORDER = List.of("sword", "pickaxe", "axe", "spear", "daggers", "shovel", "hoe",
            "skull_cap", "visor", "pauldrons", "breastplate", "gauntlets", "cuisses", "greaves", "sabatons");
    private static final Map<Player, Integer> SWINGS = new WeakHashMap<>();
    /** Opens the list of things to make. Set by the player's game. */
    public static Consumer<BlockPos> openList = pos -> {
    };

    /** Something besides metal, like sticks. */
    public record Extra(Ingredient ingredient, int count) {
    }

    /** One line in the list of things to make. The number is how the player's game tells the server which one. */
    public record Choice(int number, ItemStack made, Item look, Metal metal, int cost, int hits, List<Extra> extras, boolean repair) {
    }

    private Forging() {
    }

    public static void init() {
        PlayerActions.handle(BEGIN, (player, number) -> {
            if (player.pick(player.blockInteractionRange() + 1, 1, false) instanceof BlockHitResult hit) {
                begin(player, hit.getBlockPos(), number);
            }
        });
        PlayerActions.handle(RAISE, (player, up) -> swing(player, up != 0));
        PlayerActions.handle(STRIKE, (player, value) -> {
            swing(player, false);
            if (player.level().getEntity(value >>> 7) instanceof WorkpieceEntity piece) {
                strike(player, piece, Math.min(value & 127, 100) / 100F);
            }
        });
        PlayerLooks.add(HAMMERING, player -> SWINGS.getOrDefault(player, 0));
    }

    private static void swing(ServerPlayer player, boolean up) {
        int swings = SWINGS.getOrDefault(player, 0);
        if (swings % 2 == 1 != up) {
            SWINGS.put(player, swings + 1);
            PlayerLooks.update(player, HAMMERING);
        }
    }

    public static boolean isAnvil(BlockState state) {
        return state.is(BlockTags.ANVIL) || state.is(ModBlocks.FLAT_STONE_ANVIL);
    }

    private static boolean isFlatStone(Level level, BlockPos pos) {
        return level.getBlockState(pos).is(ModBlocks.FLAT_STONE_ANVIL);
    }

    public static TagKey<Item> hammersFor(Level level, BlockPos anvil) {
        return isFlatStone(level, anvil) ? CRUDE_HAMMERS : HAMMERS;
    }

    // Laying metal on the anvil

    /** Right-clicking an anvil. Returns false if it has nothing to do with smithing. */
    public static boolean use(Player player, BlockPos pos) {
        Level level = player.level();
        WorkpieceEntity lying = WorkpieceEntity.at(level, pos);
        if (lying != null) {
            take(player, lying);
            return true;
        }
        Metal metal = hotMetal(player);
        ItemStack unfinished = find(player, stack -> stack.is(ModItems.UNFINISHED_PIECE));
        if (metal == null && unfinished.isEmpty()) {
            if (!isFlatStone(level, pos) && !TongsItem.isHeldBy(player)) {
                return false;
            }
            tell(player, find(player, stack -> Metal.ofIngot(stack) != null).isEmpty() ? "bring_hot_metal" : "not_hot");
        } else if (!TongsItem.isHeldBy(player)) {
            tell(player, "needs_tongs");
        } else if (!unfinished.isEmpty() && (Hot.isHot(unfinished) || metal == null)) {
            Work work = unfinished.get(ModComponents.WORK);
            if (!Hot.isHot(unfinished)) {
                tell(player, "not_hot");
            } else if (work != null && work.metal().needsAnvil && isFlatStone(level, pos)) {
                tell(player, "needs_iron_anvil");
            } else if (!level.isClientSide) {
                lay(player, pos, unfinished.split(1));
            }
        } else if (metal.needsAnvil && isFlatStone(level, pos)) {
            tell(player, "needs_iron_anvil");
        } else if (level.isClientSide) {
            openList.accept(pos);
        }
        return true;
    }

    private static void lay(Player player, BlockPos pos, ItemStack piece) {
        WorkpieceEntity.place(player, pos, piece);
        player.level().playSound(null, pos, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 0.8F, 0.9F);
        tell(player, player.isHolding(stack -> stack.is(hammersFor(player.level(), pos))) ? "how_to_hit" : isFlatStone(player.level(), pos) ? "needs_mallet" : "needs_hammer");
    }

    public static Metal hotMetal(Player player) {
        return Metal.ofIngot(find(player, stack -> Hot.isHot(stack) && Metal.ofIngot(stack) != null));
    }

    /** The first one, starting with the hands. */
    private static ItemStack find(Player player, Predicate<ItemStack> wanted) {
        for (ItemStack stack : player.getHandSlots()) {
            if (wanted.test(stack)) {
                return stack;
            }
        }
        return player.getInventory().items.stream().filter(wanted).findFirst().orElse(ItemStack.EMPTY);
    }

    public static int count(Player player, Predicate<ItemStack> wanted) {
        Inventory inventory = player.getInventory();
        int count = 0;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            count += wanted.test(inventory.getItem(i)) ? inventory.getItem(i).getCount() : 0;
        }
        return count;
    }

    public static Predicate<ItemStack> hot(Metal metal) {
        return stack -> Hot.isHot(stack) && Metal.ofIngot(stack) == metal;
    }

    /** Everything this metal can become. It follows the crafting recipes, so they always agree. */
    public static List<Choice> choices(Player player, Metal metal) {
        List<Choice> choices = everything(player.level(), metal);
        choices.removeIf(choice -> !Skills.canMake(player, choice.made));
        choices.sort(Comparator.comparingInt(choice -> order(choice.made)));
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack gear = player.getInventory().getItem(i);
            if (gear.isDamaged() && !(gear.is(HAMMERS) && player.isHolding(held -> held == gear)) && !Hot.isHot(gear) && Metal.ofGear(gear) == metal) {
                // Each ingot fixes a third. The hammer in your hand can't hit itself.
                int third = (int) Math.ceil(gear.getMaxDamage() / 3.0);
                int cost = Math.clamp((gear.getDamageValue() + third - 1) / third, 1, Math.max(count(player, hot(metal)), 1));
                ItemStack fixed = gear.copy();
                fixed.setDamageValue(Math.max(gear.getDamageValue() - third * cost, 0));
                choices.add(new Choice(REPAIRS + i, fixed, gear.getItem(), metal, cost, BlacksmithingConfig.REPAIR_HITS.get(), List.of(), true));
            }
        }
        return choices;
    }

    /** The same for everyone, whatever they've learned. */
    public static List<Choice> everything(Level level, Metal metal) {
        List<Choice> choices = new ArrayList<>();
        List<RecipeHolder<CraftingRecipe>> recipes = level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING).stream()
                .filter(recipe -> recipe.value() instanceof AssemblyRecipe).sorted(Comparator.comparing(recipe -> recipe.id().toString())).toList();
        for (int i = 0; i < recipes.size(); i++) {
            Choice choice = fromRecipe(i, (AssemblyRecipe) recipes.get(i).value(), metal);
            if (choice != null) {
                choices.add(choice);
            }
        }
        for (Shape shape : Shape.values()) {
            ItemStack made = shape.isPart() && shape.armour() == null ? ItemStack.EMPTY : shape.made(metal);
            if (!made.isEmpty()) {
                choices.add(new Choice(recipes.size() + shape.ordinal(), made, made.getItem(), metal, shape.cost, Work.withSettings(shape.hits), List.of(), false));
            }
        }
        return choices;
    }

    private static int order(ItemStack made) {
        String path = BuiltInRegistries.ITEM.getKey(made.getItem()).getPath();
        for (int i = 0; i < ORDER.size(); i++) {
            if (path.endsWith("_" + ORDER.get(i))) {
                return i;
            }
        }
        return ORDER.size();
    }

    private static Choice fromRecipe(int number, AssemblyRecipe recipe, Metal metal) {
        ItemStack made = recipe.getResultItem(null).copy();
        Item look = made.getItem();
        // Armour is made in pieces, and strapped together afterwards.
        if (made.getItem() instanceof ArmorItem) {
            return null;
        }
        int cost = 0;
        int hits = 0;
        List<Extra> extras = new ArrayList<>();
        for (Ingredient ingredient : recipe.getIngredients()) {
            if (ingredient.isEmpty() || ingredient.getItems().length == 0) {
                continue;
            }
            ItemStack example = ingredient.getItems()[0];
            Shape part = Shape.PARTS.stream().filter(shape -> ingredient.test(shape.made(metal))).findFirst().orElse(null);
            if (part != null) {
                cost += part.cost;
                hits = part.hits;
                look = part.made(metal).getItem();
                continue;
            }
            int same = -1;
            for (int i = 0; i < extras.size(); i++) {
                same = extras.get(i).ingredient.test(example) ? i : same;
            }
            if (same < 0) {
                extras.add(new Extra(ingredient, 1));
            } else {
                extras.set(same, new Extra(ingredient, extras.get(same).count + 1));
            }
        }
        return cost == 0 ? null : new Choice(number, made, look, metal, cost, Work.withSettings(hits), extras, false);
    }

    /** What the player's game sends to start on something in one of its shapes, counted from 0. */
    public static int number(Choice choice, int shape) {
        return choice.number | shape << SHAPE_BIT;
    }

    public static boolean canMake(Player player, Choice choice) {
        return count(player, hot(choice.metal)) >= choice.cost
                && choice.extras.stream().allMatch(extra -> count(player, extra.ingredient) >= extra.count);
    }

    /** Takes the materials and lays the hot metal on the anvil. */
    public static void begin(ServerPlayer player, BlockPos pos, int picked) {
        int number = picked & (1 << SHAPE_BIT) - 1;
        Metal metal = hotMetal(player);
        if (metal == null || !player.isAlive() || player.isSpectator() || !TongsItem.isHeldBy(player) || !isAnvil(player.level().getBlockState(pos)) || !player.canInteractWithBlock(pos, 1)
                || metal.needsAnvil && isFlatStone(player.level(), pos) || WorkpieceEntity.at(player.level(), pos) != null) {
            return;
        }
        Choice choice = choices(player, metal).stream().filter(found -> found.number == number).findFirst().orElse(null);
        if (choice == null || !canMake(player, choice)) {
            return;
        }
        Hot hot = find(player, hot(metal)).get(ModComponents.HOT);
        remove(player, hot(metal), choice.cost);
        choice.extras.forEach(extra -> remove(player, extra.ingredient, extra.count));
        if (choice.repair) {
            player.getInventory().setItem(number - REPAIRS, ItemStack.EMPTY);
        }
        ItemStack made = choice.made.copy();
        if (ArmourPieces.maker() != null && !choice.repair) {
            ArmourPieces.maker().shape(player, made, picked >>> SHAPE_BIT);
        }
        lay(player, pos, Work.start(made, choice.look, metal, choice.hits, choice.repair, hot));
    }

    private static void remove(Player player, Predicate<ItemStack> wanted, int count) {
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize() && count > 0; i++) {
            if (wanted.test(inventory.getItem(i))) {
                count -= inventory.removeItem(i, count).getCount();
            }
        }
    }

    // Hammering

    /** Why the hammer does nothing, as the end of a language key. Null when it's fine to hit. */
    public static String problem(Player player, WorkpieceEntity piece) {
        if (piece.work() == null || piece.work().isDone()) {
            return "take_it";
        }
        if (!player.getMainHandItem().is(hammersFor(player.level(), piece.anvil()))) {
            return isFlatStone(player.level(), piece.anvil()) ? "needs_mallet" : "needs_hammer";
        }
        return null;
    }

    /** @param score 1 when both the aim and the timing were perfect */
    public static void strike(ServerPlayer player, WorkpieceEntity piece, float score) {
        ServerLevel level = player.serverLevel();
        if (!player.isAlive() || player.isSpectator() || piece.distanceToSqr(player) > 36 || !piece.canTakeHit(level.getGameTime())) {
            return;
        }
        String problem = problem(player, piece);
        // The one with the hammer has heard and seen it already, without waiting for the server.
        strikeSound(level, player, piece, problem == null ? score : 0);
        if (problem != null) {
            tell(player, problem);
            return;
        }
        for (ServerPlayer other : level.players()) {
            if (other != player && !piece.isTooCold()) {
                level.sendParticles(other, ModParticles.SPARK.get(), false, piece.getX(), piece.getY() + 0.15, piece.getZ(), 4 + (int) (score * score * 36), 0.05, 0.02, 0.05, 0.13);
            }
        }
        boolean cold = piece.isTooCold();
        piece.hit(score);
        player.getMainHandItem().hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
        if (piece.work().isDone()) {
            tell(player, piece.work().repair() ? "repaired" : "take_it");
        } else if (cold) {
            tell(player, "too_cold");
        }
    }

    /** A clear ring for a good hit, a dull clank for a bad one, and a dead thud when the metal is too cold. */
    public static void strikeSound(Level level, Player hitter, WorkpieceEntity piece, float score) {
        if (piece.canBeHit() && piece.isTooCold()) {
            // No ring at all, however well you hit it.
            level.playSound(hitter, piece, SoundEvents.HEAVY_CORE_HIT, SoundSource.BLOCKS, 1.6F, 0.55F);
            level.playSound(hitter, piece, SoundEvents.NETHERITE_BLOCK_HIT, SoundSource.BLOCKS, 0.8F, 0.5F);
            return;
        }
        if (score >= 0.35F) {
            level.playSound(hitter, piece, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.35F, 0.9F + score * 0.7F);
        } else {
            level.playSound(hitter, piece, SoundEvents.NETHERITE_BLOCK_HIT, SoundSource.BLOCKS, 1, 0.6F);
        }
        if (score >= 0.88F) {
            level.playSound(hitter, piece, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.2F, 1.4F);
        }
    }

    // Taking it off again

    public static void take(Player player, WorkpieceEntity piece) {
        if (player.level().isClientSide || piece.isRemoved()) {
            return;
        }
        ItemStack taken = piece.taken();
        if (Hot.isHot(taken) && !TongsItem.isHeldBy(player)) {
            tell(player, "needs_tongs");
            return;
        }
        // Putting it in the inventory empties this stack, so look first.
        boolean hot = Hot.isHot(taken);
        boolean unfinished = taken.is(ModItems.UNFINISHED_PIECE);
        piece.discard();
        if (!unfinished && !piece.work().repair() && player instanceof ServerPlayer smith) {
            SkillBox trying = Skills.trying(smith, taken);
            if (trying != null && !Skills.attempt(smith, trying)) {
                Metal metal = piece.work().metal();
                ItemStack wanted = taken;
                Choice choice = choices(player, metal).stream().filter(found -> !found.repair && found.made.is(wanted.getItem())).findFirst().orElse(null);
                // Half of the metal can be melted again, and about half of the sticks are still good.
                List<ItemStack> extras = new ArrayList<>();
                if (choice != null) {
                    choice.extras.forEach(extra -> extras.addAll(Collections.nCopies(extra.count, extra.ingredient.getItems()[0].copyWithCount(1))));
                }
                Skills.giveLeftovers(smith, wanted, extras);
                taken = FailedWorkItem.of(metal, choice == null ? 1 : choice.cost);
                hot = false;
            } else {
                Skills.made(smith, taken);
            }
        }
        if (!player.getInventory().add(taken)) {
            player.drop(taken, false);
        }
        player.level().playSound(null, piece.anvil(), SoundEvents.CHAIN_BREAK, SoundSource.BLOCKS, 0.7F, 1.2F);
        if (hot && !unfinished) {
            tell(player, "cool_it");
        } else if (unfinished && !hot) {
            tell(player, "too_cold");
        }
    }

    static void tell(Player player, String message) {
        if (!player.level().isClientSide) {
            player.displayClientMessage(Component.translatable("message.rhys_blacksmithing." + message), true);
        }
    }
}
