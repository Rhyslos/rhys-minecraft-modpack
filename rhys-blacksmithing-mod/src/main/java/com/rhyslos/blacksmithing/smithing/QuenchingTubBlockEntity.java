package com.rhyslos.blacksmithing.smithing;

import com.rhyslos.blacksmithing.registry.ModBlocks;
import com.rhyslos.rhylib.block.ShownBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Shows what someone is holding in the water. The thing itself never leaves their hands. */
public class QuenchingTubBlockEntity extends ShownBlockEntity {
    private static final int LET_GO = 8;

    private ItemStack dipped = ItemStack.EMPTY;
    private long seen;

    public QuenchingTubBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.QUENCHING_TUB_ENTITY.get(), pos, state);
    }

    public ItemStack dipped() {
        return dipped;
    }

    public void show(ItemStack stack) {
        dipped = stack.copyWithCount(1);
        seen = level.getGameTime();
        changed();
    }

    public static void tick(Level level, BlockPos pos, BlockState state, QuenchingTubBlockEntity tub) {
        if (!tub.dipped.isEmpty() && level.getGameTime() - tub.seen > LET_GO) {
            tub.dipped = ItemStack.EMPTY;
            tub.changed();
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Dipped", dipped.saveOptional(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        dipped = ItemStack.parseOptional(registries, tag.getCompound("Dipped"));
    }
}
