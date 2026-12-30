package com.rhyslos.survival.gametest;

import com.rhyslos.survival.Survival;
import com.rhyslos.survival.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.FeatureSorter;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterLists;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

@GameTestHolder(Survival.MOD_ID)
@PrefixGameTestTemplate(false)
public class WorldTests {
    /** Minecraft refuses to make a world if two biomes place the same things in a different order. */
    @GameTest(template = "empty")
    public static void normalWorldsCanBeMade(GameTestHelper helper) {
        var presets = helper.getLevel().registryAccess().registryOrThrow(Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST);
        for (var preset : List.of(MultiNoiseBiomeSourceParameterLists.OVERWORLD, MultiNoiseBiomeSourceParameterLists.NETHER)) {
            List<Holder<Biome>> biomes = List.copyOf(MultiNoiseBiomeSource.createFromPreset(presets.getHolderOrThrow(preset)).possibleBiomes());
            var steps = FeatureSorter.buildFeaturesPerStep(biomes, biome -> biome.value().getGenerationSettings().features(), true);
            helper.assertTrue(biomes.size() > 3 && !steps.isEmpty(), "there should be something to place");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void rockSaltGrowsInStone(GameTestHelper helper) {
        BlockPos.betweenClosed(0, 0, 0, 6, 8, 6).forEach(pos -> helper.setBlock(pos.immutable(), Blocks.STONE));
        var salt = helper.getLevel().registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).get(ResourceLocation.fromNamespaceAndPath(Survival.MOD_ID, "rock_salt"));
        for (int i = 0; i < 10; i++) {
            salt.place(helper.getLevel(), helper.getLevel().getChunkSource().getGenerator(), helper.getLevel().random, helper.absolutePos(new BlockPos(3, 4, 3)));
        }
        helper.assertTrue(BlockPos.betweenClosedStream(0, 0, 0, 6, 8, 6).anyMatch(pos -> helper.getBlockState(pos).is(ModBlocks.ROCK_SALT)), "there should be rock salt in the stone");
        helper.succeed();
    }
}
