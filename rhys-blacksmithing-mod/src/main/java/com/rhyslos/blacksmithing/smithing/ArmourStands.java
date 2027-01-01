package com.rhyslos.blacksmithing.smithing;

import com.rhyslos.blacksmithing.metal.Hot;
import com.rhyslos.blacksmithing.metal.Metal;
import com.rhyslos.blacksmithing.metal.Shape;
import com.rhyslos.blacksmithing.registry.ModItems;
import com.rhyslos.rhylib.shared.ArmourPieces;
import com.rhyslos.rhylib.skills.Skills;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Iron armour and better is put together on an armour stand: hang the pieces on it, and strap them together.
 * With the Combat mod, pieces of different metals and kinds can be mixed, and some can be left out.
 */
public final class ArmourStands {
    private static final Map<EquipmentSlot, ArmorItem.Type> SLOTS = Map.of(EquipmentSlot.HEAD, ArmorItem.Type.HELMET, EquipmentSlot.CHEST, ArmorItem.Type.CHESTPLATE,
            EquipmentSlot.LEGS, ArmorItem.Type.LEGGINGS, EquipmentSlot.FEET, ArmorItem.Type.BOOTS);

    private static final List<EquipmentSlot> ORDER = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);

    private ArmourStands() {
    }

    /** Whether this armour is too much work for a crafting table. */
    public static boolean isNeededFor(ItemStack armour) {
        Metal metal = armour.getItem() instanceof ArmorItem ? Metal.ofGear(armour) : null;
        return metal != null && metal.needsAnvil;
    }

    @SubscribeEvent
    public static void onUse(PlayerInteractEvent.EntityInteractSpecific event) {
        if (event.getTarget() instanceof ArmorStand stand && !stand.isMarker() && event.getHand() == InteractionHand.MAIN_HAND && !event.getEntity().isSpectator()
                && use(event.getEntity(), stand, event.getLocalPos().y / stand.getScale())) {
            event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
            event.setCanceled(true);
        }
    }

    /** @return false when it has nothing to do with smithing, so the stand works like normal */
    public static boolean use(Player player, ArmorStand stand, double height) {
        ItemStack held = player.getMainHandItem();
        ArmourPieces.Maker maker = ArmourPieces.maker();
        if (maker != null && maker.slot(held) != null) {
            hangFreely(player, stand, held, maker);
            return true;
        }
        Shape shape = Shape.of(held);
        if (shape != null && shape.armour() != null) {
            hang(player, stand, held, shape);
            return true;
        }
        if (held.is(ModItems.LEATHER_STRAPS)) {
            return maker != null ? strapFreely(player, stand, held, maker) : strap(player, stand, held);
        }
        return held.isEmpty() && takeBack(player, stand, height);
    }

    private static void hang(Player player, ArmorStand stand, ItemStack held, Shape shape) {
        EquipmentSlot slot = shape.armour().getSlot();
        ItemStack there = stand.getItemBySlot(slot);
        List<ItemStack> pieces = new ArrayList<>(UnfinishedArmourItem.pieces(there));
        Metal metal = Metal.of(held);
        if (!metal.needsAnvil) {
            Forging.tell(player, "strap_by_hand");
        } else if (Hot.isHot(held)) {
            Forging.tell(player, "cool_it");
        } else if (!there.isEmpty() && pieces.isEmpty()) {
            Forging.tell(player, "stand_taken");
        } else if (!pieces.isEmpty() && Metal.of(pieces.getFirst()) != metal) {
            Forging.tell(player, "stand_other_metal");
        } else if (pieces.stream().anyMatch(piece -> Shape.of(piece) == shape)) {
            Forging.tell(player, "stand_has_it");
        } else if (!player.level().isClientSide) {
            pieces.add(held.copyWithCount(1));
            held.consume(1, player);
            stand.setItemSlot(slot, UnfinishedArmourItem.of(pieces));
            sound(stand, 1);
            sayWhatsMissing(player, shape.armour(), pieces);
        }
    }

    /** Like hang, but everything goes together. */
    private static void hangFreely(Player player, ArmorStand stand, ItemStack held, ArmourPieces.Maker maker) {
        EquipmentSlot slot = maker.slot(held).getSlot();
        ItemStack there = stand.getItemBySlot(slot);
        List<ItemStack> pieces = new ArrayList<>(UnfinishedArmourItem.pieces(there));
        if (Hot.isHot(held)) {
            Forging.tell(player, "cool_it");
        } else if (!there.isEmpty() && pieces.isEmpty()) {
            Forging.tell(player, "stand_taken");
        } else if (pieces.stream().anyMatch(piece -> maker.name(piece).equals(maker.name(held)))) {
            Forging.tell(player, "stand_has_it");
        } else if (!player.level().isClientSide) {
            pieces.add(held.copyWithCount(1));
            held.consume(1, player);
            stand.setItemSlot(slot, UnfinishedArmourItem.of(pieces));
            sound(stand, 1);
            List<Component> missing = maker.missing(pieces);
            if (missing.isEmpty()) {
                Forging.tell(player, "stand_needs_straps");
            } else {
                player.displayClientMessage(Component.translatable("message.rhys_blacksmithing.stand_missing", missing.getFirst()), true);
            }
        }
    }

    /** Straps together the first armour that's ready. Sneak to leave out what's missing. */
    private static boolean strapFreely(Player player, ArmorStand stand, ItemStack straps, ArmourPieces.Maker maker) {
        Component problem = null;
        for (EquipmentSlot slot : ORDER) {
            List<ItemStack> pieces = UnfinishedArmourItem.pieces(stand.getItemBySlot(slot));
            if (pieces.isEmpty()) {
                continue;
            }
            List<Component> missing = maker.missing(pieces);
            ItemStack armour = maker.join(pieces);
            if (armour.isEmpty() || !missing.isEmpty() && !player.isSecondaryUseActive()) {
                problem = problem != null ? problem : Component.translatable(armour.isEmpty() ? "message.rhys_blacksmithing.stand_missing" : "message.rhys_blacksmithing.stand_leave_out", missing.getFirst());
                continue;
            }
            // One for each boot.
            int needed = slot == EquipmentSlot.FEET ? 2 : 1;
            if (straps.getCount() < needed && !player.hasInfiniteMaterials()) {
                problem = problem != null ? problem : Component.translatable("message.rhys_blacksmithing.more_straps", needed);
                continue;
            }
            if (player instanceof ServerPlayer smith) {
                finish(smith, stand, slot, AssemblyRecipe.join(armour, pieces), straps, needed);
            }
            return true;
        }
        if (problem != null && !player.level().isClientSide) {
            player.displayClientMessage(problem, true);
        }
        return problem != null;
    }

    private static void sayWhatsMissing(Player player, ArmorItem.Type armour, List<ItemStack> pieces) {
        Metal metal = Metal.of(pieces.getFirst());
        Shape missing = missing(armour, pieces);
        if (missing == null) {
            Forging.tell(player, "stand_needs_straps");
        } else {
            player.displayClientMessage(Component.translatable("message.rhys_blacksmithing.stand_missing", missing.made(metal).getHoverName()), true);
        }
    }

    private static Shape missing(ArmorItem.Type armour, List<ItemStack> pieces) {
        return Shape.ARMOUR.get(armour).stream().filter(shape -> pieces.stream().noneMatch(piece -> Shape.of(piece) == shape)).findFirst().orElse(null);
    }

    private static boolean strap(Player player, ArmorStand stand, ItemStack straps) {
        List<ItemStack> waiting = List.of();
        ArmorItem.Type waitingFor = null;
        int tooFew = 0;
        for (EquipmentSlot slot : ORDER) {
            List<ItemStack> pieces = UnfinishedArmourItem.pieces(stand.getItemBySlot(slot));
            if (pieces.isEmpty()) {
                continue;
            }
            waiting = pieces;
            waitingFor = SLOTS.get(slot);
            AssemblyRecipe recipe = missing(waitingFor, pieces) == null ? recipe(player.level(), waitingFor, Metal.of(pieces.getFirst())) : null;
            if (recipe == null) {
                continue;
            }
            int needed = (int) recipe.getIngredients().stream().filter(part -> part.test(straps)).count();
            if (straps.getCount() < needed && !player.hasInfiniteMaterials()) {
                tooFew = needed;
                continue;
            }
            if (player instanceof ServerPlayer smith) {
                finish(smith, stand, slot, AssemblyRecipe.join(recipe.getResultItem(player.registryAccess()).copy(), pieces), straps, needed);
            }
            return true;
        }
        if (waitingFor != null && !player.level().isClientSide) {
            if (tooFew > 0) {
                player.displayClientMessage(Component.translatable("message.rhys_blacksmithing.more_straps", tooFew), true);
            } else {
                sayWhatsMissing(player, waitingFor, waiting);
            }
        }
        return waitingFor != null;
    }

    private static void finish(ServerPlayer player, ArmorStand stand, EquipmentSlot slot, ItemStack armour, ItemStack straps, int needed) {
        straps.consume(needed, player);
        stand.setItemSlot(slot, armour);
        sound(stand, 0.7F);
        stand.level().playSound(null, stand.blockPosition(), SoundEvents.SMITHING_TABLE_USE, SoundSource.PLAYERS, 0.8F, 1.1F);
        Skills.made(player, armour);
        Forging.tell(player, "armour_done");
    }

    /** The same recipe as for a crafting table, so they always agree. */
    private static AssemblyRecipe recipe(Level level, ArmorItem.Type type, Metal metal) {
        return level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING).stream().map(holder -> holder.value())
                .filter(recipe -> recipe instanceof AssemblyRecipe && recipe.getResultItem(level.registryAccess()).getItem() instanceof ArmorItem armour && armour.getType() == type
                        && Metal.ofGear(recipe.getResultItem(level.registryAccess())) == metal)
                .map(AssemblyRecipe.class::cast).findFirst().orElse(null);
    }

    /** An empty hand takes the last piece off again. Armour that's done comes off like normal. */
    private static boolean takeBack(Player player, ArmorStand stand, double height) {
        EquipmentSlot slot = height > 1.55 ? EquipmentSlot.HEAD : height > 0.95 ? EquipmentSlot.CHEST : height > 0.4 ? EquipmentSlot.LEGS : EquipmentSlot.FEET;
        List<ItemStack> pieces = UnfinishedArmourItem.pieces(stand.getItemBySlot(slot));
        if (pieces.isEmpty()) {
            return false;
        }
        if (!player.level().isClientSide) {
            player.setItemInHand(InteractionHand.MAIN_HAND, pieces.getLast().copy());
            List<ItemStack> left = pieces.subList(0, pieces.size() - 1);
            stand.setItemSlot(slot, left.isEmpty() ? ItemStack.EMPTY : UnfinishedArmourItem.of(left));
            sound(stand, 1.3F);
        }
        return true;
    }

    private static void sound(ArmorStand stand, float pitch) {
        stand.level().playSound(null, stand.blockPosition(), SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.PLAYERS, 1, pitch);
    }
}
