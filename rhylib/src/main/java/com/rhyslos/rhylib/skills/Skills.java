package com.rhyslos.rhylib.skills;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import com.rhyslos.rhylib.Rhylib;
import com.rhyslos.rhylib.RhylibConfig;
import com.rhyslos.rhylib.mixin.ResultSlotAccessor;
import com.rhyslos.rhylib.network.PlayerStats;
import com.rhyslos.rhylib.network.Send;
import com.rhyslos.rhylib.shared.Discoveries;
import io.netty.buffer.ByteBuf;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BushBlock;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.slf4j.Logger;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * The skill trees. Each craft has a page, written in a file in the mod it belongs to. When a box is open you can attempt
 * to make its key item. It fails often at first, and a bit less every time. When it works out, you've learned the box
 * and the next one opens.
 */
public final class Skills {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int EVERY = 20;
    /** Which box you need for what you're trying to craft, counted from 1, so the screen can say so. */
    public static final ResourceLocation HINT = id("needs_skill");

    private static final DeferredHolder<AttachmentType<?>, AttachmentType<SkillProgress>> PROGRESS = Discoveries.ATTACHMENTS.register("skills",
            () -> AttachmentType.builder(() -> new SkillProgress()).serialize(SkillProgress.CODEC).copyOnDeath().build());

    /** Most tests of the other mods make things without learning them first. */
    public static boolean testing = System.getProperty("neoforge.enabledGameTestNamespaces") != null || System.getProperty("rhys.scene") != null || System.getProperty("rhys.together") != null;

    /** Mod and file name of every page. */
    private static final List<String[]> FILES = new ArrayList<>();
    private static List<SkillPage> pages;
    private static Map<String, SkillBox> boxes = Map.of();

    /** What this game's own player has learned, from the server. */
    private static volatile State received = State.OFF;
    /** Told when something new comes from the server. Set by the player's own game. */
    public static Consumer<State> onNews = before -> {
    };

    /** Everything a player's game needs to show the tree. */
    public record State(boolean on, SkillProgress progress, Odds odds) implements CustomPacketPayload {
        static final State OFF = new State(false, new SkillProgress(), new Odds(1, 0, 1));
        public static final Type<State> TYPE = new Type<>(id("skills"));
        static final StreamCodec<ByteBuf, State> CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, State::on, ByteBufCodecs.fromCodec(SkillProgress.CODEC), State::progress, Odds.CODEC, State::odds, State::new);

        @Override
        public Type<State> type() {
            return TYPE;
        }

        /** Whether you can make everything in it. */
        public boolean isLearned(SkillBox box) {
            return box.rank() == 0 || (box.hasAttempts() ? progress.learned.contains(box.id()) : isOpen(box) && hasNeeds(box));
        }

        /** Whether the next box opens. */
        public boolean isDone(SkillBox box) {
            return (box.hasAttempts() ? progress.learned : progress.done).contains(box.id());
        }

        /** Whether you've had what it needs from somewhere else. */
        public boolean hasNeeds(SkillBox box) {
            return box.needs() == null || progress.found.contains(box.id());
        }

        public boolean isOpen(SkillBox box) {
            return before(box).stream().allMatch(this::isDone);
        }

        public boolean canTry(SkillBox box) {
            return box.hasAttempts() && !isLearned(box) && isOpen(box) && hasNeeds(box);
        }

        public int tries(SkillBox box) {
            return progress.tries.getOrDefault(box.id(), 0);
        }

        /** From 0 to 1, for the next attempt. */
        public float chance(SkillBox box) {
            return odds.after(tries(box));
        }

        public int percent(SkillBox box) {
            return Math.round(chance(box) * 100);
        }
    }

    /**
     * How likely an attempt is to work out.
     *
     * @param most the attempt that always works
     */
    public record Odds(float first, float extra, int most) {
        static final StreamCodec<ByteBuf, Odds> CODEC = StreamCodec.composite(ByteBufCodecs.FLOAT, Odds::first, ByteBufCodecs.FLOAT, Odds::extra, ByteBufCodecs.VAR_INT, Odds::most, Odds::new);

        public float after(int failures) {
            return failures + 1 >= most ? 1 : Math.min(first + extra * failures, 1);
        }
    }

    /** What's left of a failed attempt. Each mod can handle its own kind of material. */
    public interface Leftovers {
        /**
         * @param wanted what it was going to be
         * @param used   the materials, one of each. Take out what you handle.
         * @param back   what the player gets instead
         */
        void collect(ItemStack wanted, List<ItemStack> used, List<ItemStack> back);
    }

    private static final List<Leftovers> LEFTOVERS = new CopyOnWriteArrayList<>();

    private Skills() {
    }

    /** Makes sure that what it saves about players is ready in time. */
    public static void init() {
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(Rhylib.MOD_ID, path);
    }

    // The pages

    /** Adds the page in data/mod/skills/file.json. Called when a mod starts. */
    public static synchronized void addPage(String mod, String file) {
        FILES.add(new String[]{mod, file});
    }

    public static synchronized List<SkillPage> pages() {
        if (pages == null) {
            List<SkillPage> read = new ArrayList<>();
            Map<String, SkillBox> all = new LinkedHashMap<>();
            for (String[] file : FILES) {
                Path path = ModList.get().getModFileById(file[0]).getFile().findResource("data", file[0], "skills", file[1] + ".json");
                try (Reader reader = Files.newBufferedReader(path)) {
                    read.add(read(file[1], JsonParser.parseReader(reader).getAsJsonObject()));
                } catch (IOException | RuntimeException e) {
                    LOGGER.error("Couldn't read the skills in {}", path, e);
                }
            }
            read.sort(Comparator.comparingInt(SkillPage::order));
            read.forEach(page -> page.boxes().forEach(box -> all.put(box.id(), box)));
            boxes = all;
            pages = List.copyOf(read);
        }
        return pages;
    }

    private static SkillPage read(String page, JsonObject json) {
        Map<String, SkillBox> found = new LinkedHashMap<>();
        Map<String, List<String>> after = new HashMap<>();
        for (String name : json.getAsJsonObject("boxes").keySet()) {
            JsonObject box = json.getAsJsonObject("boxes").getAsJsonObject(name);
            List<String> before = new ArrayList<>();
            box.getAsJsonArray("after").forEach(other -> before.add(page + "/" + other.getAsString()));
            after.put(page + "/" + name, before);
            SkillBox read = SkillBox.read(page, name, box);
            if (read != null) {
                found.put(read.id(), read);
            }
        }
        // A box that isn't there is skipped over, so the one after it comes after the one before it.
        List<SkillBox> list = new ArrayList<>();
        for (SkillBox box : found.values()) {
            Set<String> before = new LinkedHashSet<>();
            skipMissing(box.id(), after, found, before);
            list.add(new SkillBox(box.id(), box.title(), box.text(), box.rank(), box.column(), box.row(), List.copyOf(before), box.things(), box.key(), box.gotten(), box.sure(), box.needs()));
        }
        return new SkillPage(page, json.get("name").getAsString(), json.get("order").getAsInt(), 0xFF000000 | Integer.parseInt(json.get("colour").getAsString(), 16), list);
    }

    private static void skipMissing(String box, Map<String, List<String>> after, Map<String, SkillBox> found, Set<String> result) {
        for (String before : after.getOrDefault(box, List.of())) {
            if (found.containsKey(before)) {
                result.add(before);
            } else {
                skipMissing(before, after, found, result);
            }
        }
    }

    public static SkillBox box(String id) {
        pages();
        return boxes.get(id);
    }

    public static List<SkillBox> before(SkillBox box) {
        pages();
        return box.after().stream().map(boxes::get).toList();
    }

    // What players can make

    private static boolean isOn(Player player) {
        return player.level().isClientSide ? received.on : !testing && RhylibConfig.SKILL_TREES.get();
    }

    public static State state(Player player) {
        return player.level().isClientSide ? received : new State(isOn(player), player.getData(PROGRESS), new Odds(RhylibConfig.FIRST_CHANCE.get().floatValue(), RhylibConfig.EXTRA_CHANCE.get().floatValue(), RhylibConfig.MOST_TRIES.get()));
    }

    public static State received() {
        return received;
    }

    /** The box you have to learn before you can make this, or null when you can make it, or at least try. */
    public static SkillBox missing(Player player, ItemStack stack) {
        SkillBox locking = locking(player, stack);
        return locking != null && trying(player, stack) != null ? null : locking;
    }

    /** The box you'd learn if an attempt at this works out, or null when it isn't an attempt. */
    public static SkillBox trying(Player player, ItemStack stack) {
        if (locking(player, stack) == null) {
            return null;
        }
        State state = state(player);
        return boxes.values().stream().filter(box -> box.isKey(stack) && state.canTry(box)).findFirst().orElse(null);
    }

    /** The first box with this in it, when none of them is learned. */
    private static SkillBox locking(Player player, ItemStack stack) {
        if (stack.isEmpty() || !isOn(player) || player.hasInfiniteMaterials()) {
            return null;
        }
        pages();
        State state = state(player);
        SkillBox missing = null;
        for (SkillBox box : boxes.values()) {
            if (box.locks(stack)) {
                if (state.isLearned(box)) {
                    return null;
                }
                missing = missing == null ? box : missing;
            }
        }
        return missing;
    }

    public static boolean canMake(Player player, ItemStack stack) {
        return missing(player, stack) == null;
    }

    /** Says what you have to learn first. */
    public static void tell(ServerPlayer player, SkillBox box) {
        player.displayClientMessage(Component.translatable("message.rhylib.needs_skill", box.title()), true);
    }

    /** Called whenever a player makes something by hand. */
    public static void made(ServerPlayer player, ItemStack stack) {
        check(player, stack, false);
    }

    private static void check(ServerPlayer player, ItemStack stack, boolean onlyGotten) {
        if (stack.isEmpty() || !isOn(player)) {
            return;
        }
        pages();
        SkillProgress progress = player.getData(PROGRESS);
        State state = state(player);
        boolean news = false;
        for (SkillBox box : boxes.values()) {
            if (box.needs() != null && box.needs().thing().is(stack)) {
                news |= progress.found.add(box.id());
            }
            if (!box.hasAttempts() && (box.gotten() || !onlyGotten) && !state.isDone(box) && state.isLearned(box) && box.isKey(stack)) {
                news |= progress.done.add(box.id());
            }
        }
        if (news) {
            send(player);
        }
    }

    /** Takes away what you haven't learned to make from a crafting grid. */
    public static void checkGrid(AbstractContainerMenu menu, Player player, ResultContainer result) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        SkillBox missing = missing(player, result.getItem(0));
        if (missing != null) {
            result.setItem(0, ItemStack.EMPTY);
            menu.setRemoteSlot(0, ItemStack.EMPTY);
            serverPlayer.connection.send(new ClientboundContainerSetSlotPacket(menu.containerId, menu.incrementStateId(), 0, ItemStack.EMPTY));
        }
        SkillBox about = missing == null ? trying(player, result.getItem(0)) : missing;
        PlayerStats.send(serverPlayer, HINT, about == null ? 0 : new ArrayList<>(boxes.keySet()).indexOf(about.id()) + 1);
    }

    /** The box from the hint, or null. */
    public static SkillBox hinted() {
        pages();
        int number = (int) PlayerStats.received(HINT, 0);
        return number <= 0 || number > boxes.size() ? null : new ArrayList<>(boxes.values()).get(number - 1);
    }

    // Attempts

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(State.TYPE, State.CODEC, (state, context) -> {
            State before = received;
            received = state;
            onNews.accept(before);
        });
    }

    public static void addLeftovers(Leftovers leftovers) {
        LEFTOVERS.add(leftovers);
    }

    /** Sees whether an attempt works out. If it does, the player has learned the box. */
    public static boolean attempt(ServerPlayer player, SkillBox box) {
        SkillProgress progress = player.getData(PROGRESS);
        boolean works = player.getRandom().nextFloat() < state(player).chance(box);
        if (works) {
            progress.tries.remove(box.id());
            progress.learned.add(box.id());
            player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7F, 1.2F);
        } else {
            progress.tries.merge(box.id(), 1, Integer::sum);
            player.level().playSound(null, player.blockPosition(), SoundEvents.ITEM_BREAK, SoundSource.PLAYERS, 0.6F, 0.8F);
            player.displayClientMessage(Component.translatable("message.rhylib.failed", state(player).percent(box)), true);
        }
        send(player);
        return works;
    }

    /** Gives back about half of the materials from a failed attempt. */
    public static void giveLeftovers(ServerPlayer player, ItemStack wanted, List<ItemStack> materials) {
        List<ItemStack> used = new ArrayList<>(materials);
        List<ItemStack> back = new ArrayList<>();
        LEFTOVERS.forEach(leftovers -> leftovers.collect(wanted, used, back));
        // Every second one of a kind, and a lucky toss for the last.
        while (!used.isEmpty()) {
            ItemStack first = used.getFirst();
            int count = (int) used.stream().filter(stack -> ItemStack.isSameItemSameComponents(stack, first)).count();
            used.removeIf(stack -> ItemStack.isSameItemSameComponents(stack, first));
            int half = (count + (player.getRandom().nextBoolean() ? 1 : 0)) / 2;
            if (half > 0) {
                back.add(first.copyWithCount(half));
            }
        }
        back.forEach(stack -> give(player, stack));
    }

    private static void give(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    /** Clicking the result of a recipe you're still trying. Returns false when it's a normal one. */
    public static boolean tryGrid(AbstractContainerMenu menu, int index, Player player) {
        if (index < 0 || index >= menu.slots.size() || !(menu.slots.get(index) instanceof ResultSlot slot)) {
            return false;
        }
        SkillBox box = trying(player, slot.getItem());
        if (box == null) {
            return false;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            ItemStack wanted = slot.getItem().copy();
            CraftingContainer grid = ((ResultSlotAccessor) slot).rhylib$grid();
            List<ItemStack> used = new ArrayList<>();
            for (ItemStack stack : grid.getItems()) {
                if (!stack.isEmpty() && !stack.hasCraftingRemainingItem()) {
                    used.add(stack.copyWithCount(1));
                }
            }
            // Uses up the materials, like taking it would.
            slot.onTake(player, wanted.copy());
            if (attempt(serverPlayer, box)) {
                give(serverPlayer, wanted);
            } else {
                giveLeftovers(serverPlayer, wanted, used);
            }
            menu.slotsChanged(grid);
        }
        return true;
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % EVERY != 0 || !isOn(player)) {
            return;
        }
        // Things you've picked up or been given.
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            check(player, inventory.getItem(i), true);
        }
        if (player.tickCount % 600 == 0) {
            send(player);
        }
    }

    @SubscribeEvent
    public static void onCrafted(PlayerEvent.ItemCraftedEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            made(player, event.getCrafting());
        }
    }

    /** Planting counts as making, and has to be learned too. */
    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        ItemStack placed = new ItemStack(event.getPlacedBlock().getBlock());
        if (!(event.getPlacedBlock().getBlock() instanceof BushBlock)) {
            return;
        }
        SkillBox missing = missing(player, placed);
        SkillBox trying = trying(player, placed);
        if (missing != null) {
            event.setCanceled(true);
            tell(player, missing);
        } else if (trying != null && !attempt(player, trying)) {
            // It didn't take root. Every second time you can use it again.
            event.setCanceled(true);
            if (player.getRandom().nextBoolean()) {
                ItemStack held = player.getMainHandItem().is(placed.getItem()) ? player.getMainHandItem() : player.getOffhandItem();
                if (held.is(placed.getItem())) {
                    held.shrink(1);
                }
            }
            player.inventoryMenu.sendAllDataToRemote();
        } else {
            made(player, placed);
        }
    }

    @SubscribeEvent
    public static void onOpen(PlayerContainerEvent.Open event) {
        clearHint(event.getEntity());
    }

    @SubscribeEvent
    public static void onClose(PlayerContainerEvent.Close event) {
        clearHint(event.getEntity());
    }

    private static void clearHint(Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            PlayerStats.send(serverPlayer, HINT, 0);
        }
    }

    @SubscribeEvent
    public static void onLogIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            send(player);
        }
    }

    private static void send(ServerPlayer player) {
        State state = state(player);
        // A copy, because in your own world both sides run in the same game.
        Send.to(player, new State(state.on, state.progress.copy(), state.odds));
    }

    public static void forget() {
        received = State.OFF;
    }

    // For trying things out, and for server owners

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("skills").requires(source -> source.hasPermission(2))
                .then(Commands.literal("all").executes(context -> change(context.getSource(), player -> {
                    pages();
                    SkillProgress progress = player.getData(PROGRESS);
                    progress.learned.addAll(boxes.keySet());
                    progress.done.addAll(boxes.keySet());
                    progress.found.addAll(boxes.keySet());
                })))
                .then(Commands.literal("reset").executes(context -> change(context.getSource(), player -> player.getData(PROGRESS).clear()))));
    }

    private static int change(CommandSourceStack source, Consumer<ServerPlayer> change) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            return 0;
        }
        change.accept(player);
        send(player);
        return 1;
    }
}
