package com.rhyslos.farming.crops;

import com.rhyslos.farming.Farming;
import com.rhyslos.farming.FarmingConfig;
import com.rhyslos.farming.registry.ModBlocks;
import com.rhyslos.farming.registry.ModItems;
import com.rhyslos.rhylib.shared.Calendar;
import com.rhyslos.rhylib.shared.Calendar.Month;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.BonemealEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.level.block.CropGrowEvent;

/** How fast crops grow, and how much they give. Both depend on how well you look after them. */
public final class GrowthEvents {
    /** How many ticks pass on average between two chances to grow, at Minecraft's normal speed. */
    private static final float TICKS_BETWEEN_CHANCES = 4096 / 3F;
    private static final int DAY = 24000;
    /** Land where everything grows a little faster. Mods with biomes of their own can add to it. */
    private static final TagKey<Biome> FERTILE = TagKey.create(Registries.BIOME, Farming.id("fertile"));

    private GrowthEvents() {
    }

    private static boolean isTended(Level level, BlockPos pos, BlockState state) {
        return (state.getBlock() instanceof CropBlock || state.getBlock() instanceof StemBlock) && level.getBlockState(pos.below()).getBlock() instanceof FarmBlock;
    }

    @SubscribeEvent
    public static void onGrow(CropGrowEvent.Pre event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !isTended(level, event.getPos(), event.getState())) {
            return;
        }
        boolean moist = level.getBlockState(event.getPos().below()).getValue(FarmBlock.MOISTURE) > 0;
        boolean weeds = hasWeedsBeside(level, event.getPos());
        Care.remember(level, event.getPos(), moist && !weeds);
        float fertile = level.getBiome(event.getPos()).is(FERTILE) ? FarmingConfig.FERTILE.get().floatValue() : 1;
        event.setResult(level.random.nextFloat() < chance(event.getState(), Calendar.month(level), moist, weeds) * fertile ? CropGrowEvent.Pre.Result.GROW : CropGrowEvent.Pre.Result.DO_NOT_GROW);
    }

    /** The chance to reach the next stage each time Minecraft asks. */
    public static float chance(BlockState crop, Month month, boolean moist, boolean weeds) {
        int stages = crop.getBlock() instanceof CropBlock block ? block.getMaxAge() : StemBlock.MAX_AGE;
        float chance = stages * TICKS_BETWEEN_CHANCES / (FarmingConfig.GROW_DAYS.get().floatValue() * DAY);
        if (month == Month.SUMMER || month == Month.WINTER) {
            chance *= (isHardy(crop) ? FarmingConfig.BAD_MONTH_HARDY : FarmingConfig.BAD_MONTH).get().floatValue();
        }
        return chance * (moist ? 1 : FarmingConfig.DRY_SOIL.get().floatValue()) * (weeds ? 0.5F : 1);
    }

    private static boolean isHardy(BlockState crop) {
        return crop.is(Blocks.POTATOES) || crop.is(Blocks.CARROTS) || crop.is(Blocks.BEETROOTS) || crop.getBlock() instanceof NewCropBlock block && block.crop().hardy;
    }

    public static boolean hasWeedsBeside(Level level, BlockPos pos) {
        for (BlockPos near : BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(1, 0, 1))) {
            if (level.getBlockState(near).is(ModBlocks.WEEDS)) {
                return true;
            }
        }
        return false;
    }

    /** Bone meal helps with one stage, so it can't replace looking after the crop. */
    @SubscribeEvent
    public static void onBoneMeal(BonemealEvent event) {
        if (event.getState().getBlock() instanceof CropBlock crop && !crop.isMaxAge(event.getState())) {
            if (event.getLevel() instanceof ServerLevel level) {
                level.setBlock(event.getPos(), crop.getStateForAge(crop.getAge(event.getState()) + 1), Block.UPDATE_CLIENTS);
            }
            event.setSuccessful(true);
        }
    }

    @SubscribeEvent
    public static void onDrops(BlockDropsEvent event) {
        ServerLevel level = event.getLevel();
        if (event.getState().getBlock() instanceof CropBlock crop) {
            float care = Care.finish(level, event.getPos());
            if (crop.isMaxAge(event.getState())) {
                harvest(event, care);
            }
        } else if ((event.getState().is(Blocks.SHORT_GRASS) || event.getState().is(Blocks.TALL_GRASS) || event.getState().is(Blocks.FERN)) && event.getBreaker() instanceof Player
                && level.random.nextDouble() < FarmingConfig.SEEDS_FROM_GRASS.get()) {
            Crop found = Crop.values()[level.random.nextInt(Crop.values().length)];
            ItemEntity seeds = new ItemEntity(level, event.getPos().getX() + 0.5, event.getPos().getY() + 0.3, event.getPos().getZ() + 0.5, new ItemStack(ModItems.seeds(found)));
            seeds.setDefaultPickUpDelay();
            event.getDrops().add(seeds);
        }
    }

    /** From a bit over half as much to one and a half times as much, and worse or better food. */
    private static void harvest(BlockDropsEvent event, float care) {
        Grade grade = Grade.from(care);
        RandomSource random = event.getLevel().random;
        for (ItemEntity drop : event.getDrops()) {
            ItemStack stack = drop.getItem();
            float amount = stack.getCount() * (0.6F + care * 0.9F);
            int count = (int) amount + (random.nextFloat() < amount % 1 ? 1 : 0);
            stack.setCount(Math.clamp(count, 1, stack.getMaxStackSize()));
            if (grade != null && stack.has(DataComponents.FOOD)) {
                grade.applyTo(stack);
            }
        }
    }
}
