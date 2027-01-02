package com.rhyslos.terrain.world;

import com.rhyslos.rhylib.RhyMods;
import com.rhyslos.terrain.plan.Plan;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.features.CaveFeatures;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import net.minecraft.world.level.levelgen.structure.templatesystem.TagMatchTest;

import java.util.ArrayList;
import java.util.List;

/**
 * Ore on top of what Minecraft and the Blacksmithing mod place themselves. The Deeps are rich, and have the only mithril and
 * sinanite there is. Mountains are worth digging into as well, and the heart of a mega mountain most of all.
 */
public class OreFeature extends Feature<NoneFeatureConfiguration> {
    /** One kind of ore: how many veins there are in a chunk, how big they are, and between which heights. */
    private record Vein(OreConfiguration ore, double many, int low, int high) {
    }

    private record Veins(List<Vein> under, List<Vein> mountain, List<Vein> heart) {
    }

    /** Nothing is this close to the outside of a mountain, so you have to dig for it. */
    private static final int COVER = 25;
    /** How high up the land has to be before it counts as a mountain. */
    private static final int MOUNTAIN = 105;
    /** Blocks out from the middle of a mega mountain. */
    private static final int HEART = 270;
    private volatile Veins veins;

    public OreFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    private static Block block(String mod, String name) {
        return BuiltInRegistries.BLOCK.getOptional(ResourceLocation.fromNamespaceAndPath(mod, name)).orElse(null);
    }

    /** Leaves it out if the mod it belongs to isn't there. */
    private static void add(List<Vein> veins, String mod, String name, int size, double many, int low, int high) {
        Block ore = block(mod, name + "_ore");
        Block deep = block(mod, "deepslate_" + name + "_ore");
        List<OreConfiguration.TargetBlockState> targets = new ArrayList<>();
        if (ore != null) {
            targets.add(OreConfiguration.target(new TagMatchTest(BlockTags.STONE_ORE_REPLACEABLES), ore.defaultBlockState()));
        }
        if (deep != null) {
            targets.add(OreConfiguration.target(new TagMatchTest(BlockTags.DEEPSLATE_ORE_REPLACEABLES), deep.defaultBlockState()));
        }
        if (!targets.isEmpty()) {
            veins.add(new Vein(new OreConfiguration(targets, size), many, low, high));
        }
    }

    private Veins veins() {
        Veins found = veins;
        if (found == null) {
            String own = ResourceLocation.DEFAULT_NAMESPACE;
            String smith = RhyMods.BLACKSMITHING;
            List<Vein> under = new ArrayList<>();
            add(under, smith, "silver", 5, 8, -45, 20);
            // The Deeps. Redstone and diamonds move down here by themselves, since Minecraft counts them from the bottom of the world.
            add(under, smith, "silver", 6, 4, -120, -60);
            add(under, own, "iron", 9, 5, -122, -62);
            add(under, own, "gold", 8, 4, -122, -62);
            add(under, own, "copper", 9, 2, -110, -62);
            add(under, own, "lapis", 6, 2, -122, -62);
            add(under, smith, "mithril", 3, 3, -106, -68);
            add(under, smith, "sinanite", 3, 2, -112, -78);
            List<Vein> mountain = new ArrayList<>();
            add(mountain, own, "coal", 13, 6, 66, 340);
            add(mountain, own, "iron", 9, 6, 66, 340);
            add(mountain, smith, "silver", 5, 4, 66, 340);
            add(mountain, own, "copper", 10, 2, 66, 340);
            add(mountain, own, "gold", 7, 1.5, 66, 340);
            add(mountain, own, "redstone", 6, 0.7, 66, 340);
            add(mountain, own, "lapis", 6, 0.6, 66, 340);
            List<Vein> heart = new ArrayList<>();
            add(heart, own, "gold", 9, 2.5, 80, 260);
            add(heart, own, "diamond", 4, 0.9, 80, 210);
            add(heart, own, "emerald", 3, 2, 80, 260);
            found = new Veins(under, mountain, heart);
            veins = found;
        }
        return found;
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        Plan plan = WorldPlan.of(level);
        if (plan == null) {
            return false;
        }
        RandomSource random = context.random();
        ChunkPos chunk = new ChunkPos(context.origin());
        ChunkGenerator generator = context.chunkGenerator();
        Veins veins = veins();
        boolean placed = false;
        for (Vein vein : veins.under) {
            for (int i = count(vein.many, random); i > 0; i--) {
                placed |= ORE.place(vein.ore, level, generator, random, spot(chunk, random).atY(random.nextIntBetweenInclusive(vein.low, vein.high)));
            }
        }
        int middleX = chunk.getMiddleBlockX();
        int middleZ = chunk.getMiddleBlockZ();
        int high = plan.top(middleX, middleZ);
        if (high < MOUNTAIN) {
            return placed;
        }
        double mega = plan.mega(middleX, middleZ);
        // The taller the mountain, the more there is, since there's more of it to look through.
        double much = Math.min(2.2, 0.5 + (high - MOUNTAIN) / 70.0) * (1 + 0.5 * mega);
        for (Vein vein : veins.mountain) {
            placed |= inside(vein, much, level, plan, generator, random, chunk);
        }
        int[] top = mega > 0.5 ? plan.megaMountain(middleX, middleZ) : null;
        if (top != null && Math.hypot(top[0] - middleX, top[1] - middleZ) < HEART) {
            for (Vein vein : veins.heart) {
                placed |= inside(vein, 1, level, plan, generator, random, chunk);
            }
            if (random.nextInt(9) == 0) {
                BlockPos spot = spot(chunk, random);
                var geode = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).getOrThrow(CaveFeatures.AMETHYST_GEODE);
                placed |= geode.place(level, generator, random, spot.atY(random.nextIntBetweenInclusive(85, Math.max(90, high - 60))));
            }
        }
        return placed;
    }

    private static boolean inside(Vein vein, double much, WorldGenLevel level, Plan plan, ChunkGenerator generator, RandomSource random, ChunkPos chunk) {
        boolean placed = false;
        for (int i = count(vein.many * much, random); i > 0; i--) {
            BlockPos spot = spot(chunk, random);
            int most = Math.min(vein.high, plan.top(spot.getX(), spot.getZ()) - COVER);
            if (most > vein.low) {
                placed |= ORE.place(vein.ore, level, generator, random, spot.atY(random.nextIntBetweenInclusive(vein.low, most)));
            }
        }
        return placed;
    }

    private static BlockPos spot(ChunkPos chunk, RandomSource random) {
        return new BlockPos(chunk.getMinBlockX() + random.nextInt(16), 0, chunk.getMinBlockZ() + random.nextInt(16));
    }

    /** Half a vein means that every other chunk has one. */
    private static int count(double many, RandomSource random) {
        return (int) (many + random.nextDouble());
    }
}
