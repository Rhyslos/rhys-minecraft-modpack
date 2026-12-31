package com.rhyslos.blacksmithing.metal;

import net.minecraft.world.item.Items;
import java.util.WeakHashMap;
import java.util.Map;
import net.minecraft.network.chat.Component;
import com.rhyslos.blacksmithing.smithing.TongsItem;
import com.rhyslos.blacksmithing.Blacksmithing;
import com.rhyslos.blacksmithing.BlacksmithingConfig;
import com.rhyslos.blacksmithing.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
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

    /** Throwing hot metal in water works too. */
    @SubscribeEvent
    public static void onItemTick(EntityTickEvent.Post event) {
        if (event.getEntity() instanceof ItemEntity item && item.level() instanceof ServerLevel level && Hot.isHot(item.getItem())) {
            if (item.isInWaterOrRain()) {
                ItemStack cooled = item.getItem().copy();
                Hot.quench(cooled);
                item.setItem(cooled);
                hiss(level, item.position());
            } else {
                Hot.coolDown(item.getItem(), level);
            }
        }
    }

    private static void hiss(ServerLevel level, Vec3 at) {
        level.playSound(null, BlockPos.containing(at), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.8F, 1.2F);
        level.sendParticles(ParticleTypes.CLOUD, at.x, at.y + 0.3, at.z, 12, 0.2, 0.2, 0.2, 0.02);
    }

    @SubscribeEvent
    public static void onUse(PlayerInteractEvent.RightClickItem event) {
        if (canCool(event.getEntity(), event.getItemStack()) && looksAtWater(event.getEntity())) {
            cool(event.getEntity(), event.getItemStack());
            event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!canCool(event.getEntity(), event.getItemStack())) {
            return;
        }
        if (event.getLevel().getBlockState(event.getPos()).is(Blocks.WATER_CAULDRON) || looksAtWater(event.getEntity())) {
            cool(event.getEntity(), event.getItemStack());
            event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
            event.setCanceled(true);
        }
    }

    /** Things you've made. Ingots and unfinished pieces stay hot when you dip the tongs. */
    private static boolean isMade(ItemStack stack) {
        return Hot.isHot(stack) && Metal.ofIngot(stack) == null && !stack.is(ModItems.UNFINISHED_PIECE);
    }

    private static boolean canCool(Player player, ItemStack held) {
        return Hot.isHot(held) || held.getItem() instanceof TongsItem && player.getInventory().contains(MetalEvents::isMade);
    }

    private static void cool(Player player, ItemStack held) {
        if (Hot.isHot(held)) {
            quench(player, held);
            return;
        }
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (isMade(player.getInventory().getItem(i))) {
                quench(player, player.getInventory().getItem(i));
            }
        }
    }

    private static void quench(Player player, ItemStack stack) {
        if (player.level() instanceof ServerLevel level) {
            Hot.quench(stack);
            hiss(level, player.getEyePosition().add(player.getLookAngle().scale(1.5)).subtract(0, 0.5, 0));
        }
    }

    private static boolean looksAtWater(Player player) {
        Level level = player.level();
        Vec3 from = player.getEyePosition();
        BlockHitResult hit = level.clip(new ClipContext(from, from.add(player.getViewVector(1).scale(player.blockInteractionRange())), ClipContext.Block.OUTLINE, ClipContext.Fluid.ANY, player));
        return hit.getType() == HitResult.Type.BLOCK && level.getFluidState(hit.getBlockPos()).is(FluidTags.WATER);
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

    /** Mithril is light and netherite is heavy. */
    @SubscribeEvent
    public static void onAttributes(ItemAttributeModifierEvent event) {
        if (!(event.getItemStack().getItem() instanceof ArmorItem armour)) {
            return;
        }
        double speed = Metal.ofGear(event.getItemStack()) == Metal.MITHRIL ? 0.02 : armour.getMaterial().is(ArmorMaterials.NETHERITE) ? -0.03 : 0;
        if (speed != 0) {
            event.addModifier(Attributes.MOVEMENT_SPEED, new AttributeModifier(Blacksmithing.id("weight_" + armour.getType().getName()), speed, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL),
                    EquipmentSlotGroup.bySlot(armour.getEquipmentSlot()));
        }
    }
}
