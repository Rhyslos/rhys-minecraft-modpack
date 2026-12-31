package com.rhyslos.farming.seasons;

import com.rhyslos.farming.FarmingConfig;
import com.rhyslos.farming.registry.ModBlocks;
import com.rhyslos.rhylib.shared.Calendar;
import com.rhyslos.rhylib.shared.WaterPower;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;

/** Snow in the air, and ice on the water at night. {@link SnowCover} puts it on the ground. */
public final class Winter {
    /** Jungles, savannas and deserts are this warm or warmer, and have no winter weather. */
    private static final float TOO_WARM = 0.9F;
    /** The same brightness that keeps Minecraft's own ice away. */
    private static final int WARM_LIGHT = 10;
    /** Ice grows from the shore, so it has to try often to get across a lake in one night. */
    private static final int TRIES = 5;

    private Winter() {
    }

    private static boolean isOn(Level level) {
        return level.dimension() == Level.OVERWORLD && FarmingConfig.SPEC.isLoaded() && Calendar.isWinter(level);
    }

    /** Whether it snows here in winter. */
    public static boolean snows(Level level, Biome biome) {
        return isOn(level) && FarmingConfig.WINTER_SNOW.get() && snowsIn(biome);
    }

    static boolean snowsIn(Biome biome) {
        return biome.hasPrecipitation() && biome.getBaseTemperature() < TOO_WARM;
    }

    /** In ticks. */
    static long sinceMonthBegan(Level level) {
        return (Calendar.dayOfMonth(level) - 1) * 24000L + Math.max(level.getDayTime(), 0) % 24000;
    }

    /** Rain turns to snow. */
    public static Biome.Precipitation weather(Level level, Biome biome, Biome.Precipitation usual) {
        return usual == Biome.Precipitation.RAIN && snows(level, biome) ? Biome.Precipitation.SNOW : usual;
    }

    public static boolean isFrostyNight(Level level) {
        long time = level.getDayTime() % 24000;
        return isOn(level) && FarmingConfig.WINTER_ICE.get() && time >= 13000 && time < 23000;
    }

    /** Minecraft picks random spots all over the world for its own snow and ice. This freezes a few more in the same chunk. */
    public static void freezeAround(ServerLevel level, BlockPos somewhere) {
        if (!isFrostyNight(level)) {
            return;
        }
        for (int i = 0; i < TRIES; i++) {
            int x = (somewhere.getX() & ~15) + level.random.nextInt(16);
            int z = (somewhere.getZ() & ~15) + level.random.nextInt(16);
            BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, new BlockPos(x, 0, z)).below();
            if (level.getBlockState(pos).is(Blocks.WATER) && canFreezeIn(level.getBiome(pos), pos) && canFreeze(level, pos)) {
                level.setBlockAndUpdate(pos, ModBlocks.WINTER_ICE.get().defaultBlockState());
            }
        }
    }

    /** The sea is too salty. Places that are cold all year have ice already. */
    private static boolean canFreezeIn(Holder<Biome> biome, BlockPos pos) {
        return !biome.is(BiomeTags.IS_OCEAN) && !biome.is(BiomeTags.IS_BEACH) && biome.value().getBaseTemperature() < TOO_WARM && !biome.value().coldEnoughToSnow(pos);
    }

    /** Only still water at the edge of something, in the dark, with nobody in it. Streams and water wheels keep going. */
    public static boolean canFreeze(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!state.is(Blocks.WATER) || !state.getFluidState().isSource() || level.getBrightness(LightLayer.BLOCK, pos) >= WARM_LIGHT || WaterPower.hasWheelBeside(level, pos)) {
            return false;
        }
        boolean edge = false;
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos beside = pos.relative(direction);
            if (!level.isLoaded(beside)) {
                return false;
            }
            FluidState fluid = level.getFluidState(beside);
            if (runs(fluid)) {
                return false;
            }
            // Sugar cane can't live without its water.
            if (level.getBlockState(beside.above()).is(Blocks.SUGAR_CANE)) {
                return false;
            }
            edge |= fluid.isEmpty();
        }
        return edge && !runs(level.getFluidState(pos.below())) && level.getEntitiesOfClass(Entity.class, new AABB(pos).inflate(0.3, 0.5, 0.3), entity -> entity.blocksBuilding).isEmpty();
    }

    private static boolean runs(FluidState fluid) {
        return fluid.is(Fluids.FLOWING_WATER);
    }
}
