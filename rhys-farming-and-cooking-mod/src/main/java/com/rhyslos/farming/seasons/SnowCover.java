package com.rhyslos.farming.seasons;

import com.rhyslos.farming.FarmingConfig;
import com.rhyslos.farming.registry.ModBlocks;
import com.rhyslos.rhylib.shared.Calendar;
import com.rhyslos.rhylib.shared.Calendar.Month;
import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * A thin layer of snow on the ground in winter. It comes during the first day and melts during the first day of spring.
 * Only a blizzard makes it deeper.
 */
public final class SnowCover {
    /** How long it takes for the snow to cover everything, and to melt again. */
    private static final float COMES_AND_GOES = 18000;
    /** Snow keeps away from torches and fires. */
    private static final int WARM_LIGHT = 10;
    private static final int NEW_CHUNKS_PER_TICK = 6;
    /** Every place is looked at about once a minute. */
    private static final int TICKS_PER_ROUND = 1200;
    /** Drawn on the client, but nothing around it needs to know. */
    private static final int QUIETLY = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private static final LongLinkedOpenHashSet ARRIVED = new LongLinkedOpenHashSet();
    private static final LongLinkedOpenHashSet LOADED = new LongLinkedOpenHashSet();

    private SnowCover() {
    }

    @SubscribeEvent
    public static void onLoad(ChunkEvent.Load event) {
        // Too early to change anything in it, so it has to wait for the next tick.
        if (event.getLevel() instanceof ServerLevel level && level.dimension() == Level.OVERWORLD) {
            ARRIVED.add(event.getChunk().getPos().toLong());
        }
    }

    @SubscribeEvent
    public static void onUnload(ChunkEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level && level.dimension() == Level.OVERWORLD) {
            ARRIVED.remove(event.getChunk().getPos().toLong());
            LOADED.remove(event.getChunk().getPos().toLong());
        }
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        ARRIVED.clear();
        LOADED.clear();
    }

    @SubscribeEvent
    public static void onTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) {
            return;
        }
        for (int i = Math.min(NEW_CHUNKS_PER_TICK, ARRIVED.size()); i > 0; i--) {
            long chunk = ARRIVED.removeFirstLong();
            LOADED.add(chunk);
            settle(level, chunk, true);
        }
        Month month = Calendar.month(level);
        if (month == Month.WINTER || month == Month.SPRING && Winter.sinceMonthBegan(level) < 48000) {
            for (int i = Math.min(Mth.positiveCeilDiv(LOADED.size(), TICKS_PER_ROUND), LOADED.size()); i > 0; i--) {
                long chunk = LOADED.firstLong();
                LOADED.addAndMoveToLast(chunk);
                settle(level, chunk, false);
            }
        }
    }

    private static void settle(ServerLevel level, long at, boolean arrived) {
        LevelChunk chunk = level.getChunkSource().getChunkNow(ChunkPos.getX(at), ChunkPos.getZ(at));
        if (chunk == null) {
            return;
        }
        float cover = cover(level);
        float depth = Blizzard.depth(level);
        for (int i = 0; i < 256; i++) {
            settle(level, chunk, chunk.getPos().getMinBlockX() + (i & 15), chunk.getPos().getMinBlockZ() + (i >> 4), arrived, cover, depth);
        }
    }

    /** How much of the ground is white, from 0 to 1. */
    public static float cover(ServerLevel level) {
        if (!FarmingConfig.WINTER_SNOW.get() || !FarmingConfig.SNOW_ON_GROUND.get()) {
            return 0;
        }
        float progress = Mth.clamp(Winter.sinceMonthBegan(level) / COMES_AND_GOES, 0, 1);
        boolean firstSpring = level.getDayTime() < 24000L * FarmingConfig.DAYS_PER_MONTH.get();
        return switch (Calendar.month(level)) {
            case WINTER -> progress;
            case SPRING -> firstSpring ? 0 : 1 - progress;
            default -> 0;
        };
    }

    /** How many layers belong here. One, or up to four after a blizzard. */
    public static int layers(int x, int z, float cover, float depth) {
        // Every spot has its own moment, so the snow comes and goes in patches.
        float moment = (Mth.getSeed(x, 0, z) >>> 8 & 0xFFFF) / 65536F;
        if (cover <= moment) {
            return 0;
        }
        double drift = 2 + Math.sin(x * 0.31 + Math.sin(z * 0.17) * 2) * 0.6 + Math.cos(z * 0.27 + Math.sin(x * 0.13) * 2) * 0.6;
        return 1 + Mth.clamp((int) Math.round(drift * depth), 0, 3);
    }

    /** Makes one spot look like it should. */
    public static void settle(ServerLevel level, LevelChunk chunk, int x, int z, boolean arrived, float cover, float depth) {
        BlockPos pos = new BlockPos(x, chunk.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) + 1, z);
        BlockState state = chunk.getBlockState(pos);
        boolean ours = state.is(ModBlocks.WINTER_SNOW);
        boolean usual = state.is(Blocks.SNOW) && state.getValue(SnowLayerBlock.LAYERS) == 1;
        if (!ours && !usual && !state.isAir()) {
            return;
        }
        int want = layers(x, z, cover, depth);
        if (!ours && want <= (usual ? 1 : 0)) {
            return;
        }
        int has = ours ? state.getValue(SnowLayerBlock.LAYERS) : usual ? 1 : 0;
        if (!arrived && !Blizzard.isHere(level)) {
            // Snow that someone cleared away comes back slowly, and never as a drift.
            want = has > 0 ? Math.min(has, want) : level.random.nextInt(4) == 0 ? 1 : 0;
        }
        boolean warm = level.getBrightness(LightLayer.BLOCK, pos) >= WARM_LIGHT;
        if (warm) {
            want = 0;
        }
        if (want == has || usual && want < 1) {
            return;
        }
        Biome biome = level.getBiome(pos).value();
        // Where it's cold all year, Minecraft lays the first layer itself, and it stays.
        boolean coldAllYear = biome.coldEnoughToSnow(pos);
        BlockState snow = ModBlocks.WINTER_SNOW.get().defaultBlockState();
        if (!ours) {
            BlockState below = chunk.getBlockState(pos.below());
            // Not on top of workstations, where it would only be in the way.
            if (!Winter.snowsIn(biome) || coldAllYear != usual || below.hasBlockEntity() || !snow.canSurvive(level, pos)) {
                return;
            }
        }
        put(level, pos, want > 1 || want == 1 && !coldAllYear ? snow.setValue(SnowLayerBlock.LAYERS, want) : coldAllYear && !warm ? Blocks.SNOW.defaultBlockState() : Blocks.AIR.defaultBlockState());
    }

    static void put(ServerLevel level, BlockPos pos, BlockState snow) {
        level.setBlock(pos, snow, QUIETLY);
        BlockState below = level.getBlockState(pos.below());
        if (below.hasProperty(BlockStateProperties.SNOWY) && below.getValue(BlockStateProperties.SNOWY) == snow.isAir()) {
            level.setBlock(pos.below(), below.setValue(BlockStateProperties.SNOWY, !snow.isAir()), QUIETLY);
        }
    }
}
