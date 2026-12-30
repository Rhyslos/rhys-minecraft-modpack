package com.rhyslos.survival.wood;

import com.mojang.serialization.MapCodec;
import com.rhyslos.survival.SurvivalConfig;
import com.rhyslos.survival.registry.ModBlockEntities;
import com.rhyslos.survival.registry.ModBlocks;
import com.rhyslos.survival.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

/** A log standing on a woodcutting log, ready to be split. One hit with an axe is enough. */
public class SplittingLogBlock extends BaseEntityBlock {
    public static final MapCodec<SplittingLogBlock> CODEC = simpleCodec(SplittingLogBlock::new);
    /** As wide as the post of a stone wall. */
    private static final VoxelShape SHAPE = Block.box(4, 0, 4, 12, 14, 12);
    /** The time between two swings. */
    public static final int COOLDOWN_TICKS = 20;

    public SplittingLogBlock(Properties properties) {
        super(properties);
    }

    /** Remembers which kind of log it is. */
    public static class Entity extends BlockEntity {
        private ItemStack log = new ItemStack(Items.OAK_LOG);

        public Entity(BlockPos pos, BlockState state) {
            super(ModBlockEntities.SPLITTING_LOG.get(), pos, state);
        }

        public ItemStack log() {
            return log;
        }

        /** The log as a block, for its looks. */
        public BlockState logState() {
            return log.getItem() instanceof BlockItem item ? item.getBlock().defaultBlockState() : Blocks.OAK_LOG.defaultBlockState();
        }

        public void setLog(ItemStack log) {
            this.log = log;
            setChanged();
            if (level != null) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
            }
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            tag.put("Log", log.save(registries));
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            ItemStack.parse(registries, tag.getCompound("Log")).ifPresent(stack -> log = stack);
        }

        @Override
        public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
            return saveWithoutMetadata(registries);
        }

        @Override
        public Packet<ClientGamePacketListener> getUpdatePacket() {
            return ClientboundBlockEntityDataPacket.create(this);
        }
    }

    /** Runs once for each left click. */
    @Override
    protected void attack(BlockState state, Level level, BlockPos pos, Player player) {
        ItemStack axe = player.getMainHandItem();
        if (!(level instanceof ServerLevel server) || !WoodEvents.isAxe(axe) || player.getCooldowns().isOnCooldown(axe.getItem())) {
            return;
        }
        BlockState log = server.getBlockEntity(pos) instanceof Entity entity ? entity.logState() : Blocks.OAK_LOG.defaultBlockState();
        server.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, log), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 20, 0.15, 0.25, 0.15, 0.05);
        server.playSound(null, pos, SoundEvents.WOOD_BREAK, SoundSource.BLOCKS, 1.0F, 0.8F);

        // The pieces fall to each side.
        Direction side = player.getDirection().getClockWise();
        for (int i = 0; i < SurvivalConfig.CRUDE_PLANKS_PER_LOG.get(); i++) {
            double push = i % 2 == 0 ? 0.1 : -0.1;
            ItemEntity plank = new ItemEntity(server, pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, new ItemStack(ModItems.CRUDE_PLANKS.get()),
                    side.getStepX() * push, 0.15, side.getStepZ() * push);
            plank.setDefaultPickUpDelay();
            server.addFreshEntity(plank);
        }

        player.getCooldowns().addCooldown(axe.getItem(), COOLDOWN_TICKS);
        axe.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
    }

    /** An axe splits it instead of slowly breaking it. Anything else takes the log back. */
    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        return WoodEvents.isAxe(player.getMainHandItem()) ? 0 : super.getDestroyProgress(state, player, level, pos);
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        return params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof Entity entity ? List.of(entity.log().copy()) : List.of();
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return level.getBlockEntity(pos) instanceof Entity entity ? entity.log().copy() : ItemStack.EMPTY;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).is(ModBlocks.WOODCUTTING_LOG);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        return canSurvive(state, level, pos) ? state : Blocks.AIR.defaultBlockState();
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Entity(pos, state);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }
}
