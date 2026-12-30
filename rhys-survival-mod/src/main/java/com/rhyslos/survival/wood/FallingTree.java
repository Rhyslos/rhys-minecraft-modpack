package com.rhyslos.survival.wood;

import com.rhyslos.survival.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** A cut tree tipping over. It only shows the fall, and drops the wood where the tree lands. */
public class FallingTree extends Entity {
    public static final int FALL_TICKS = 30;
    /** How far uphill the wood can land. */
    private static final int MAX_LIFT = 4;

    private static final EntityDataAccessor<CompoundTag> BLOCKS = SynchedEntityData.defineId(FallingTree.class, EntityDataSerializers.COMPOUND_TAG);
    private static final EntityDataAccessor<Direction> DIRECTION = SynchedEntityData.defineId(FallingTree.class, EntityDataSerializers.DIRECTION);

    public record Part(BlockPos offset, BlockState state) {
    }

    /** Something a part of the tree leaves behind, with where that part was. */
    public record Drop(BlockPos offset, ItemStack stack) {
    }

    private List<Part> parts;
    private final List<Drop> drops = new ArrayList<>();

    public FallingTree(EntityType<? extends FallingTree> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
        setNoGravity(true);
    }

    public static FallingTree create(Level level, BlockPos base, Direction direction, Map<BlockPos, BlockState> blocks, List<Drop> drops) {
        FallingTree tree = new FallingTree(ModEntities.FALLING_TREE.get(), level);
        tree.setPos(base.getX() + 0.5, base.getY(), base.getZ() + 0.5);
        tree.entityData.set(BLOCKS, writeBlocks(base, blocks));
        tree.entityData.set(DIRECTION, direction);
        tree.drops.addAll(drops);
        return tree;
    }

    /** Each different block is written once, followed by x, y, z and block number for every part. */
    private static CompoundTag writeBlocks(BlockPos base, Map<BlockPos, BlockState> blocks) {
        List<BlockState> palette = new ArrayList<>();
        int[] cells = new int[blocks.size() * 4];
        int i = 0;
        for (Map.Entry<BlockPos, BlockState> entry : blocks.entrySet()) {
            int index = palette.indexOf(entry.getValue());
            if (index < 0) {
                index = palette.size();
                palette.add(entry.getValue());
            }
            BlockPos offset = entry.getKey().subtract(base);
            cells[i++] = offset.getX();
            cells[i++] = offset.getY();
            cells[i++] = offset.getZ();
            cells[i++] = index;
        }
        ListTag states = new ListTag();
        palette.forEach(state -> states.add(NbtUtils.writeBlockState(state)));
        CompoundTag tag = new CompoundTag();
        tag.put("states", states);
        tag.putIntArray("cells", cells);
        return tag;
    }

    public List<Part> parts() {
        if (parts == null) {
            CompoundTag tag = entityData.get(BLOCKS);
            List<BlockState> palette = new ArrayList<>();
            for (Tag state : tag.getList("states", Tag.TAG_COMPOUND)) {
                palette.add(NbtUtils.readBlockState(level().holderLookup(Registries.BLOCK), (CompoundTag) state));
            }
            int[] cells = tag.getIntArray("cells");
            List<Part> read = new ArrayList<>();
            for (int i = 0; i + 3 < cells.length; i += 4) {
                read.add(new Part(new BlockPos(cells[i], cells[i + 1], cells[i + 2]), palette.get(cells[i + 3])));
            }
            parts = read;
        }
        return parts;
    }

    public Direction fallDirection() {
        return entityData.get(DIRECTION);
    }

    /** How far the tree has tipped, in radians. It starts slowly and speeds up. */
    public float angle(float partialTick) {
        float progress = Math.min((tickCount + partialTick) / FALL_TICKS, 1.0F);
        return (float) (Math.PI / 2) * progress * progress;
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && tickCount >= FALL_TICKS) {
            land();
        }
    }

    private void land() {
        for (Drop drop : drops) {
            Vec3 place = landingPlace(drop.offset());
            ItemEntity item = new ItemEntity(level(), place.x, place.y, place.z, drop.stack(), 0, 0, 0);
            item.setDefaultPickUpDelay();
            level().addFreshEntity(item);
        }
        drops.clear();
        level().playSound(null, blockPosition().relative(fallDirection(), 2), SoundEvents.WOOD_FALL, SoundSource.BLOCKS, 3.0F, 0.5F);
        discard();
    }

    /** Where a part of the tree ends up. What was high up lands far away. */
    private Vec3 landingPlace(BlockPos offset) {
        Direction forward = fallDirection();
        Direction side = forward.getClockWise();
        int ahead = offset.getX() * forward.getStepX() + offset.getZ() * forward.getStepZ();
        int sideways = offset.getX() * side.getStepX() + offset.getZ() * side.getStepZ();
        // What pointed forwards ends up at the bottom, and what pointed back ends up on top.
        double height = getY() + Math.max(0.25, 0.5 - ahead);
        // If there's a wall in the way, it stops in front of the wall.
        for (int away = offset.getY() + 1; away > 0; away--) {
            double x = getX() + forward.getStepX() * away + side.getStepX() * sideways;
            double z = getZ() + forward.getStepZ() * away + side.getStepZ() * sideways;
            BlockPos pos = BlockPos.containing(x, height, z);
            // On a slope, lift it out of the ground.
            for (int up = 0; up <= MAX_LIFT; up++) {
                if (!level().getBlockState(pos.above(up)).isCollisionShapeFullBlock(level(), pos.above(up))) {
                    return new Vec3(x, up == 0 ? height : pos.getY() + up + 0.25, z);
                }
            }
        }
        return position().add(0, 0.5, 0);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 128 * 128;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (BLOCKS.equals(key)) {
            parts = null;
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(BLOCKS, new CompoundTag());
        builder.define(DIRECTION, Direction.NORTH);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.put("Blocks", entityData.get(BLOCKS));
        tag.putInt("Direction", fallDirection().get3DDataValue());
        ListTag items = new ListTag();
        for (Drop drop : drops) {
            CompoundTag item = new CompoundTag();
            item.putLong("Offset", drop.offset().asLong());
            item.put("Item", drop.stack().save(registryAccess()));
            items.add(item);
        }
        tag.put("Drops", items);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        entityData.set(BLOCKS, tag.getCompound("Blocks"));
        entityData.set(DIRECTION, Direction.from3DDataValue(tag.getInt("Direction")));
        drops.clear();
        for (Tag entry : tag.getList("Drops", Tag.TAG_COMPOUND)) {
            CompoundTag item = (CompoundTag) entry;
            ItemStack.parse(registryAccess(), item.getCompound("Item"))
                    .ifPresent(stack -> drops.add(new Drop(BlockPos.of(item.getLong("Offset")), stack)));
        }
    }
}
