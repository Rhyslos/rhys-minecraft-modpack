package com.rhyslos.blacksmithing.metal;

import com.rhyslos.blacksmithing.BlacksmithingConfig;
import com.rhyslos.blacksmithing.registry.ModBlocks;
import com.rhyslos.blacksmithing.registry.ModComponents;
import com.rhyslos.blacksmithing.registry.ModItems;
import com.rhyslos.blacksmithing.smithing.QuenchingTubBlock;
import com.rhyslos.blacksmithing.smithing.QuenchingTubBlockEntity;
import com.rhyslos.blacksmithing.smithing.TongsItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import java.util.Map;
import java.util.WeakHashMap;

/** Holding hot metal in water until it's cold. The use button is held down, and the game asks again every few ticks for as long as it is. */
public final class Quenching {
    /** Letting go for longer than this starts over. */
    private static final int LET_GO = 10;
    private static final Map<Player, Dip> DIPS = new WeakHashMap<>();

    private static class Dip {
        private final ItemStack stack;
        private final float warmth;
        private int ticks;
        private long last;

        private Dip(ItemStack stack, float warmth, long now) {
            this.stack = stack;
            this.warmth = warmth;
            last = now;
        }
    }

    private Quenching() {
    }

    private static int ticksNeeded() {
        return Math.max((int) Math.round(BlacksmithingConfig.QUENCH_SECONDS.get() * 20), 1);
    }

    /** Things you've made. Ingots and unfinished pieces stay hot when you dip the tongs. */
    private static boolean isMade(ItemStack stack) {
        return Hot.isHot(stack) && Metal.ofIngot(stack) == null && !stack.is(ModItems.UNFINISHED_PIECE);
    }

    private static boolean canCool(Player player, ItemStack held) {
        return Hot.isHot(held) || held.getItem() instanceof TongsItem && player.getInventory().contains(Quenching::isMade);
    }

    @SubscribeEvent
    public static void onUse(PlayerInteractEvent.RightClickItem event) {
        if (canCool(event.getEntity(), event.getItemStack()) && looksAtWater(event.getEntity())) {
            dip(event.getEntity(), event.getItemStack(), null);
            // Without swinging the arm, because you're holding it still.
            event.setCancellationResult(InteractionResult.CONSUME);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!canCool(event.getEntity(), event.getItemStack())) {
            return;
        }
        BlockState state = event.getLevel().getBlockState(event.getPos());
        boolean tub = state.is(ModBlocks.QUENCHING_TUB) && state.getValue(QuenchingTubBlock.WATER);
        if (tub || state.is(Blocks.WATER_CAULDRON) || looksAtWater(event.getEntity())) {
            dip(event.getEntity(), event.getItemStack(), tub ? event.getPos() : null);
            event.setCancellationResult(InteractionResult.CONSUME);
            event.setCanceled(true);
        }
    }

    private static boolean looksAtWater(Player player) {
        Level level = player.level();
        Vec3 from = player.getEyePosition();
        BlockHitResult hit = level.clip(new ClipContext(from, from.add(player.getViewVector(1).scale(player.blockInteractionRange())), ClipContext.Block.OUTLINE, ClipContext.Fluid.ANY, player));
        return hit.getType() == HitResult.Type.BLOCK && level.getFluidState(hit.getBlockPos()).is(FluidTags.WATER);
    }

    private static ItemStack toCool(Player player, ItemStack held) {
        return Hot.isHot(held) ? held : player.getInventory().items.stream().filter(Quenching::isMade).findFirst().orElse(held);
    }

    private static void dip(Player player, ItemStack held, BlockPos tub) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        long now = level.getGameTime();
        ItemStack stack = toCool(player, held);
        Vec3 at = tub != null ? Vec3.atBottomCenterOf(tub).add(0, 0.65, 0) : player.getEyePosition().add(player.getLookAngle().scale(1.5)).subtract(0, 0.5, 0);
        Dip dip = DIPS.get(player);
        if (dip == null || dip.stack != stack || now - dip.last > LET_GO) {
            dip = new Dip(stack, Math.max(Hot.warmth(stack, level), 0.3F), now);
            DIPS.put(player, dip);
            level.playSound(null, BlockPos.containing(at), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.5F, 0.8F);
        }
        dip.ticks += (int) Math.min(now - dip.last, 5);
        dip.last = now;
        float done = dip.ticks / (float) ticksNeeded();
        if (done >= 1) {
            Hot.quench(stack);
            DIPS.remove(player);
            level.playSound(null, BlockPos.containing(at), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.8F, 1.4F);
            level.sendParticles(ParticleTypes.CLOUD, at.x, at.y + 0.2, at.z, 12, 0.2, 0.2, 0.2, 0.02);
        } else {
            stack.set(ModComponents.HOT, new Hot(now + Math.max(Math.round(Hot.life(Metal.of(stack)) * dip.warmth * (1 - done)), 30)));
            // It steams less and less.
            level.sendParticles(ParticleTypes.WHITE_SMOKE, at.x, at.y + 0.1, at.z, 1 + Math.round(2 * (1 - done)), 0.15, 0.05, 0.15, 0.015);
            if (level.random.nextFloat() < 0.5F * (1 - done)) {
                level.playSound(null, BlockPos.containing(at), SoundEvents.LAVA_EXTINGUISH, SoundSource.PLAYERS, 0.12F, 1.6F);
            }
        }
        if (tub != null && level.getBlockEntity(tub) instanceof QuenchingTubBlockEntity shown) {
            shown.show(stack);
        }
    }

    /** Throwing hot metal in water works too, and takes as long. */
    @SubscribeEvent
    public static void onItemTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof ItemEntity item) || !(item.level() instanceof ServerLevel level) || !Hot.isHot(item.getItem())) {
            return;
        }
        if (!item.isInWaterOrRain()) {
            Hot.coolDown(item.getItem(), level);
        } else if (item.tickCount % 5 == 0) {
            ItemStack cooled = item.getItem().copy();
            long until = cooled.get(ModComponents.HOT).until() - Hot.life(Metal.of(cooled)) * 5 / ticksNeeded();
            if (until <= level.getGameTime()) {
                Hot.quench(cooled);
                level.playSound(null, item.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.8F, 1.2F);
            } else {
                cooled.set(ModComponents.HOT, new Hot(until));
            }
            item.setItem(cooled);
            level.sendParticles(ParticleTypes.CLOUD, item.getX(), item.getY() + 0.3, item.getZ(), 3, 0.15, 0.1, 0.15, 0.01);
        }
    }
}
