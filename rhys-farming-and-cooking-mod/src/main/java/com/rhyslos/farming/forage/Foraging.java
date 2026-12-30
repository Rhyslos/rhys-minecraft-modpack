package com.rhyslos.farming.forage;

import com.rhyslos.farming.registry.ModBlocks;
import com.rhyslos.rhylib.shared.Calendar;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** New mushrooms come up in the forests around players. Most of them in fall. */
public final class Foraging {
    private Foraging() {
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.tickCount % 200 == 0) {
            float chance = switch (Calendar.month(player.level())) {
                case FALL -> 0.5F;
                case SPRING -> 0.12F;
                case SUMMER -> 0.08F;
                case WINTER -> 0.01F;
            };
            if (player.getRandom().nextFloat() < chance) {
                sprout(player.serverLevel(), player.blockPosition(), player.getRandom());
            }
        }
    }

    private static void sprout(ServerLevel level, BlockPos around, RandomSource random) {
        double turn = random.nextDouble() * Math.PI * 2;
        double distance = 20 + random.nextInt(28);
        BlockPos spot = around.offset((int) (Math.cos(turn) * distance), 0, (int) (Math.sin(turn) * distance));
        if (!level.isLoaded(spot)) {
            return;
        }
        spot = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spot);
        Holder<Biome> biome = level.getBiome(spot);
        if (!biome.is(BiomeTags.IS_FOREST) && !biome.is(BiomeTags.IS_TAIGA) || hasMushrooms(level, spot)) {
            return;
        }
        BlockState mushroom = ModBlocks.mushroom(Mushroom.values()[random.nextInt(Mushroom.values().length)]).defaultBlockState();
        for (int i = 0; i < 1 + random.nextInt(3); i++) {
            BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spot.offset(random.nextInt(4) - 2, 0, random.nextInt(4) - 2));
            if (level.isEmptyBlock(pos) && mushroom.canSurvive(level, pos)) {
                level.setBlock(pos, mushroom, Block.UPDATE_CLIENTS);
            }
        }
    }

    /** Keeps a forest from filling up with them. */
    private static boolean hasMushrooms(ServerLevel level, BlockPos spot) {
        return BlockPos.betweenClosedStream(spot.offset(-8, -4, -8), spot.offset(8, 4, 8)).anyMatch(pos -> level.getBlockState(pos).getBlock() instanceof WildMushroomBlock);
    }
}
