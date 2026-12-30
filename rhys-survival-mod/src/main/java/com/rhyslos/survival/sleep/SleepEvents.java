package com.rhyslos.survival.sleep;

import com.rhyslos.survival.SurvivalConfig;
import com.rhyslos.survival.registry.ModAttachments;
import com.rhyslos.survival.water.Drinking;
import com.rhyslos.survival.water.Thirst;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.player.PlayerSetSpawnEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.level.SleepFinishedTimeEvent;

import java.util.HashSet;
import java.util.Set;

/** Sleeping and setting your spawn point are two separate things, for every bed. */
public final class SleepEvents {
    /** How many chunks around a player catch up on the night. */
    private static final int CATCH_UP_RANGE = 4;

    private static boolean settingSpawn;

    private SleepEvents() {
    }

    /** Sneak and right-click a bed to set your spawn point. */
    @SubscribeEvent
    public static void onUseBed(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        BlockState state = event.getLevel().getBlockState(event.getPos());
        if (!player.isShiftKeyDown() || !(state.getBlock() instanceof BedBlock) || !BedBlock.canSetSpawn(event.getLevel())) {
            return;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            BlockPos head = state.getValue(BedBlock.PART) == BedPart.HEAD ? event.getPos() : event.getPos().relative(state.getValue(BedBlock.FACING));
            settingSpawn = true;
            try {
                serverPlayer.setRespawnPosition(serverPlayer.level().dimension(), head, serverPlayer.getYRot(), false, true);
            } finally {
                settingSpawn = false;
            }
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
    }

    /** Just sleeping, or clicking a bed by day, doesn't move your spawn point. */
    @SubscribeEvent
    public static void onSetSpawn(PlayerSetSpawnEvent event) {
        if (!settingSpawn && !event.isForced() && event.getNewSpawn() != null
                && event.getEntity().level().getBlockState(event.getNewSpawn()).getBlock() instanceof BedBlock) {
            event.setCanceled(true);
        }
    }

    /** Beds are higher than a bedroll, so without this you'd sleep in the air. */
    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        player.getSleepingPos().ifPresent(pos -> {
            if (player.level().getBlockState(pos).getBlock() instanceof BedrollBlock && player.getY() > pos.getY() + 0.2) {
                player.setPos(player.getX(), pos.getY() + 0.125, player.getZ());
            }
        });
    }

    @SubscribeEvent
    public static void onWakeUp(SleepFinishedTimeEvent event) {
        if (event.getLevel() instanceof ServerLevel level) {
            long skipped = event.getNewTime() - level.getDayTime();
            if (skipped > 0) {
                growCrops(level, skipped);
                level.players().stream().filter(Player::isSleeping).forEach(player -> {
                    player.getFoodData().setFoodLevel(Math.max(player.getFoodData().getFoodLevel() - SurvivalConfig.HUNGER_FROM_SLEEP.get(), 1));
                    if (Drinking.getsThirsty(player)) {
                        Thirst thirst = player.getData(ModAttachments.THIRST);
                        thirst.water = Math.max(thirst.water - SurvivalConfig.THIRST_FROM_SLEEP.get(), Math.min(thirst.water, 1));
                    }
                });
            }
        }
    }

    /** Gives crops and saplings near players the growth they would have had during the night. */
    public static void growCrops(ServerLevel level, long skipped) {
        int ticks = (int) (skipped * level.getGameRules().getInt(GameRules.RULE_RANDOMTICKING) / LevelChunkSection.SECTION_SIZE);
        Set<LevelChunk> chunks = new HashSet<>();
        for (ServerPlayer player : level.players()) {
            for (int x = -CATCH_UP_RANGE; x <= CATCH_UP_RANGE; x++) {
                for (int z = -CATCH_UP_RANGE; z <= CATCH_UP_RANGE; z++) {
                    LevelChunk chunk = level.getChunkSource().getChunkNow(player.chunkPosition().x + x, player.chunkPosition().z + z);
                    if (chunk != null) {
                        chunks.add(chunk);
                    }
                }
            }
        }
        chunks.forEach(chunk -> growCrops(level, chunk, ticks));
    }

    private static void growCrops(ServerLevel level, LevelChunk chunk, int ticks) {
        LevelChunkSection[] sections = chunk.getSections();
        for (int i = 0; i < sections.length; i++) {
            if (!sections[i].maybeHas(SleepEvents::grows)) {
                continue;
            }
            BlockPos corner = SectionPos.of(chunk.getPos(), chunk.getSectionYFromSectionIndex(i)).origin();
            for (BlockPos pos : BlockPos.betweenClosed(corner, corner.offset(15, 15, 15))) {
                for (int tick = 0; tick < ticks && grows(level.getBlockState(pos)); tick++) {
                    level.getBlockState(pos).randomTick(level, pos.immutable(), level.random);
                }
            }
        }
    }

    private static boolean grows(BlockState state) {
        return state.is(BlockTags.CROPS) || state.is(BlockTags.SAPLINGS);
    }
}
