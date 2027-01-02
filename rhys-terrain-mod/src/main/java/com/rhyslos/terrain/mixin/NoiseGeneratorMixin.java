package com.rhyslos.terrain.mixin;

import com.rhyslos.rhylib.shared.Landscape;
import com.rhyslos.terrain.plan.Plan;
import com.rhyslos.terrain.plan.Shape;
import com.rhyslos.terrain.plan.Tile;
import com.rhyslos.terrain.world.WorldPlan;
import net.minecraft.util.Mth;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Our world is tall, and most of it is sky. Minecraft would ask about every block up there, and the plan already knows that it's empty. */
@Mixin(NoiseBasedChunkGenerator.class)
abstract class NoiseGeneratorMixin {
    /** Blocks above the ground that still get a closer look, since villages can raise the ground a little. */
    private static final int ROOM = 24;
    /** There's lava in everything open below this. */
    @Unique
    private static final int LAVA = -118;

    /** Villages and other buildings ask how high the ground is at many places, and it takes long to work out a whole column of blocks each time. The plan already knows. */
    @Inject(method = "getBaseHeight", at = @At("HEAD"), cancellable = true)
    private void rhys_terrain$asPlanned(int x, int z, Heightmap.Types type, LevelHeightAccessor height, RandomState random, CallbackInfoReturnable<Integer> result) {
        WorldPlan world = WorldPlan.current();
        if (world == null || !WorldPlan.isOurs((NoiseBasedChunkGenerator) (Object) this)) {
            return;
        }
        Plan plan = world.plan();
        int ground = Landscape.isBeforeRoads() ? plan.ground(x, z) : plan.top(x, z);
        boolean water = type == Heightmap.Types.WORLD_SURFACE || type == Heightmap.Types.WORLD_SURFACE_WG || type == Heightmap.Types.MOTION_BLOCKING || type == Heightmap.Types.MOTION_BLOCKING_NO_LEAVES;
        int surface = plan.water(x, z) != Tile.DRY ? plan.water(x, z) : plan.inland(x, z) < 0 ? Shape.SEA : ground;
        result.setReturnValue((water ? Math.max(ground, surface) : ground) + 1);
    }

    /** The world goes further down here, so the sea of lava does too. Otherwise half of the Deeps would be under it. */
    @Inject(method = "createFluidPicker", at = @At("HEAD"), cancellable = true)
    private static void rhys_terrain$lavaFurtherDown(NoiseGeneratorSettings settings, CallbackInfoReturnable<Aquifer.FluidPicker> result) {
        if (settings.noiseSettings().minY() != WorldPlan.BOTTOM || settings.noiseSettings().height() != WorldPlan.TALL) {
            return;
        }
        Aquifer.FluidStatus lava = new Aquifer.FluidStatus(LAVA, Blocks.LAVA.defaultBlockState());
        Aquifer.FluidStatus sea = new Aquifer.FluidStatus(settings.seaLevel(), settings.defaultFluid());
        result.setReturnValue((x, y, z) -> y < LAVA ? lava : sea);
    }

    /** The last number is how many cells there are from the bottom to the top of the world. */
    @ModifyVariable(method = "doFill", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private int rhys_terrain$skipTheSky(int cells, Blender blender, StructureManager structures, RandomState random, ChunkAccess chunk, int lowest, int all) {
        WorldPlan world = WorldPlan.current();
        NoiseBasedChunkGenerator generator = (NoiseBasedChunkGenerator) (Object) this;
        if (world == null || !WorldPlan.isOurs(generator)) {
            return cells;
        }
        int startX = chunk.getPos().getMinBlockX();
        int startZ = chunk.getPos().getMinBlockZ();
        Tile tile = world.plan().finished(startX, startZ);
        double highest = Shape.SEA;
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                highest = Math.max(highest, tile.height(startX + x, startZ + z));
            }
        }
        int tall = generator.generatorSettings().value().noiseSettings().getCellHeight();
        return Math.min(cells, Mth.floorDiv((int) highest + ROOM, tall) - lowest + 1);
    }
}
