package com.rhyslos.terrain.mixin;

import com.rhyslos.terrain.plan.Shape;
import com.rhyslos.terrain.plan.Tile;
import com.rhyslos.terrain.world.WorldPlan;
import net.minecraft.util.Mth;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Our world is tall, and most of it is sky. Minecraft would ask about every block up there, and the plan already knows that it's empty. */
@Mixin(NoiseBasedChunkGenerator.class)
abstract class NoiseGeneratorMixin {
    /** Blocks above the ground that still get a closer look, since villages can raise the ground a little. */
    private static final int ROOM = 24;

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
