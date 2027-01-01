package com.rhyslos.villagers.registry;

import com.rhyslos.villagers.Villagers;
import com.rhyslos.villagers.roads.RoadFeature;
import com.rhyslos.villagers.village.BuildingPiece;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModFeatures {
    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, Villagers.MOD_ID);
    public static final DeferredHolder<Feature<?>, RoadFeature> ROAD = FEATURES.register("road", RoadFeature::new);

    public static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, Villagers.MOD_ID);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> BUILDING = PIECES.register("building", () -> BuildingPiece::new);

    private ModFeatures() {
    }
}
