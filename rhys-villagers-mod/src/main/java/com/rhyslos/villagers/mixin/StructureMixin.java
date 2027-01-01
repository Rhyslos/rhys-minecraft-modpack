package com.rhyslos.villagers.mixin;

import com.rhyslos.villagers.village.VillageBuildings;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Predicate;

/** Adds our buildings when a village is planned. Works for villages from any mod. */
@Mixin(Structure.class)
abstract class StructureMixin {
    @Inject(method = "generate", at = @At("RETURN"), cancellable = true)
    private void rhys_villagers$addBuildings(RegistryAccess registries, ChunkGenerator generator, BiomeSource biomes, RandomState state, StructureTemplateManager templates, long seed,
                                             ChunkPos chunk, int references, LevelHeightAccessor height, Predicate<Holder<Biome>> wanted, CallbackInfoReturnable<StructureStart> result) {
        StructureStart start = result.getReturnValue();
        if (start.isValid() && registries.registryOrThrow(Registries.STRUCTURE).wrapAsHolder((Structure) (Object) this).is(StructureTags.VILLAGE)) {
            result.setReturnValue(VillageBuildings.add(start, generator, state, height, chunk, references));
        }
    }
}
