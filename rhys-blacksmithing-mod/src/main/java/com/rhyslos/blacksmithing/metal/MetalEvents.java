package com.rhyslos.blacksmithing.metal;

import com.rhyslos.rhylib.shared.ArmourPieces;
import net.minecraft.world.item.Items;
import java.util.WeakHashMap;
import java.util.Map;
import net.minecraft.network.chat.Component;
import com.rhyslos.blacksmithing.smithing.TongsItem;
import com.rhyslos.blacksmithing.Blacksmithing;
import com.rhyslos.blacksmithing.BlacksmithingConfig;
import com.rhyslos.blacksmithing.registry.ModItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Hot metal cooling down, tin in river gravel, and how heavy armour is. */
public final class MetalEvents {
    /** How many seconds players have carried hot metal without tongs. */
    private static final Map<Player, Integer> BARE_HANDS = new WeakHashMap<>();

    private MetalEvents() {
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (player.tickCount % 5 == 0) {
            TongsItem.update(player);
        }
        if (player.tickCount % 20 == 0) {
            burn(player);
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                Hot.coolDown(player.getInventory().getItem(i), player.level());
            }
        }
    }

    /** Hot metal needs tongs. You get a few seconds to grab them. */
    private static void burn(ServerPlayer player) {
        if (!BlacksmithingConfig.HOT_METAL_BURNS.get() || TongsItem.isHeldBy(player) || !player.gameMode.isSurvival() || !player.getInventory().contains(Hot::isHot)) {
            BARE_HANDS.remove(player);
            return;
        }
        int seconds = BARE_HANDS.merge(player, 1, Integer::sum);
        player.displayClientMessage(Component.translatable("message.rhys_blacksmithing.needs_tongs"), true);
        if (seconds > 3 && seconds % 2 == 0) {
            player.hurt(player.damageSources().onFire(), 1);
        }
    }

    @SubscribeEvent
    public static void onDrops(BlockDropsEvent event) {
        ServerLevel level = event.getLevel();
        if (event.getState().is(Blocks.GRAVEL) && event.getBreaker() instanceof Player && level.getBiome(event.getPos()).is(BiomeTags.IS_RIVER)
                && level.random.nextDouble() < BlacksmithingConfig.TIN_FROM_GRAVEL_CHANCE.get()) {
            ItemEntity tin = new ItemEntity(level, event.getPos().getX() + 0.5, event.getPos().getY() + 0.5, event.getPos().getZ() + 0.5, new ItemStack(ModItems.RAW_TIN_NUGGET.get()));
            tin.setDefaultPickUpDelay();
            // It takes the place of the gravel, like flint does, so the same gravel can't be dug forever.
            event.getDrops().removeIf(drop -> drop.getItem().is(Items.GRAVEL));
            event.getDrops().add(tin);
        }
    }

    /** Mithril is light and netherite is heavy. The Combat mod weighs every piece instead. */
    @SubscribeEvent
    public static void onAttributes(ItemAttributeModifierEvent event) {
        if (!(event.getItemStack().getItem() instanceof ArmorItem armour) || ArmourPieces.maker() != null) {
            return;
        }
        double speed = Metal.ofGear(event.getItemStack()) == Metal.MITHRIL ? 0.02 : armour.getMaterial().is(ArmorMaterials.NETHERITE) ? -0.03 : 0;
        if (speed != 0) {
            event.addModifier(Attributes.MOVEMENT_SPEED, new AttributeModifier(Blacksmithing.id("weight_" + armour.getType().getName()), speed, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL),
                    EquipmentSlotGroup.bySlot(armour.getEquipmentSlot()));
        }
    }
}
