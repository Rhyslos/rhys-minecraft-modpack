package com.rhyslos.blacksmithing.smelting;

import com.rhyslos.blacksmithing.BlacksmithingConfig;
import com.rhyslos.blacksmithing.metal.Hot;
import com.rhyslos.blacksmithing.metal.Metal;
import com.rhyslos.blacksmithing.registry.ModBlocks;
import com.rhyslos.blacksmithing.registry.ModComponents;
import com.rhyslos.blacksmithing.smelting.SmelterBlockEntity.Status;
import com.rhyslos.blacksmithing.smithing.TongsItem;
import com.rhyslos.rhylib.block.ShownBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Metal lying in the fire. Up to four ingots, or one piece that needs more hits. */
public class HearthBlockEntity extends ShownBlockEntity {
    public static final int MOST = 4;
    /** Too hot for bare hands. */
    private static final float BURNS = 0.3F;
    /** Metal that's hotter than this doesn't need to go back yet. */
    private static final float STILL_HOT = 0.6F;
    private static final int COOLS_IN = 600;
    /** So holding the button a little too long doesn't put the next ones in. */
    private static final int PAUSE = 10;

    /** One thing in the fire. */
    public static final class Piece {
        public final ItemStack stack;
        private float heat;

        private Piece(ItemStack stack, float heat) {
            this.stack = stack;
            this.heat = heat;
        }

        /** From 0 to 1. At 1 it glistens, and then it's ready. */
        public float heat() {
            return heat;
        }

        public boolean isReady() {
            return heat >= 1;
        }

        private boolean isUnfinished() {
            return stack.has(ModComponents.WORK);
        }
    }

    private final List<Piece> pieces = new ArrayList<>();
    private long lastTaken;

    public HearthBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.HEARTH_ENTITY.get(), pos, state);
    }

    public List<Piece> pieces() {
        return pieces;
    }

    private SmelterBlockEntity forge() {
        return level.getBlockEntity(worldPosition.below()) instanceof SmelterBlockEntity forge ? forge : null;
    }

    public static void tick(Level level, BlockPos pos, BlockState state, HearthBlockEntity hearth) {
        if (level instanceof ServerLevel server && !hearth.pieces.isEmpty()) {
            hearth.work(server);
        }
    }

    public void work(ServerLevel level) {
        SmelterBlockEntity forge = forge();
        boolean changed = false;
        for (Piece piece : pieces) {
            if (!piece.isReady() && forge != null && forge.burnFor(level, Metal.of(piece.stack).heat) == Status.WORKING) {
                piece.heat = Math.min(piece.heat + forge.fireSpeed() / ticksToHeat(piece.stack, forge.kind()), 1);
                changed = true;
                if (piece.isReady()) {
                    level.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.5F, 1.7F);
                }
            } else if (piece.heat > 0 && (forge == null || !forge.isBurning())) {
                piece.heat = Math.max(piece.heat - 1F / COOLS_IN, 0);
                changed = true;
            }
        }
        if (changed) {
            setChanged();
            if (level.getGameTime() % 4 == 0 || pieces.stream().anyMatch(Piece::isReady)) {
                changed();
            }
        }
    }

    /** Better metal takes longer, and a better fire is faster. */
    static float ticksToHeat(ItemStack stack, SmelterBlock.Kind kind) {
        return (float) Math.max(Metal.of(stack).heatSeconds * 20 * kind.heating * BlacksmithingConfig.HEATING_TIME.get(), 1);
    }

    private static boolean fits(ItemStack stack) {
        return Metal.ofIngot(stack) != null || stack.has(ModComponents.WORK);
    }

    private boolean hasRoomFor(ItemStack stack) {
        return pieces.isEmpty() || !stack.has(ModComponents.WORK) && pieces.size() < MOST && pieces.stream().noneMatch(Piece::isUnfinished);
    }

    /** Right-clicking it. Ready metal always comes out first. */
    public void use(Player player, ItemStack held) {
        boolean tongs = TongsItem.isHeldBy(player);
        boolean ready = pieces.stream().anyMatch(Piece::isReady);
        boolean wantsIn = fits(held) && Hot.warmth(held, level) < STILL_HOT;
        if (wantsIn && !ready) {
            if (hasRoomFor(held)) {
                put(player, held);
            } else {
                tell(player, "message.rhys_blacksmithing.hearth_full");
            }
        } else if (!pieces.isEmpty()) {
            if (!tongs && pieces.stream().anyMatch(piece -> piece.heat > BURNS)) {
                tell(player, "message.rhys_blacksmithing.needs_tongs");
            } else {
                take(player);
            }
        } else {
            // With tongs in the hand it's probably the piece they carry.
            ItemStack unfinished = player.getInventory().items.stream().filter(stack -> stack.has(ModComponents.WORK) && Hot.warmth(stack, level) < STILL_HOT).findFirst().orElse(ItemStack.EMPTY);
            if (tongs && !unfinished.isEmpty()) {
                put(player, unfinished);
            } else if (level.getGameTime() - lastTaken > PAUSE) {
                tell(player, "message.rhys_blacksmithing.hearth_empty");
            }
        }
    }

    private void put(Player player, ItemStack from) {
        if (level.getGameTime() - lastTaken <= PAUSE || !(level instanceof ServerLevel server)) {
            return;
        }
        SmelterBlockEntity forge = forge();
        Status status = forge == null ? Status.NO_FUEL : forge.burnFor(server, Metal.of(from).heat);
        if (status != Status.WORKING) {
            tell(player, "status.rhys_blacksmithing." + status.name().toLowerCase(Locale.ROOT));
        }
        if (status == Status.TOO_COLD) {
            return;
        }
        float heat = Hot.warmth(from, level);
        ItemStack stack = from.split(1);
        stack.remove(ModComponents.HOT);
        pieces.add(new Piece(stack, heat));
        level.playSound(null, worldPosition, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 0.7F, 0.8F);
        changed();
    }

    private void take(Player player) {
        SmelterBlock.Kind kind = forge() == null ? SmelterBlock.Kind.BRICK_FORGE : forge().kind();
        boolean ready = pieces.stream().allMatch(Piece::isReady);
        for (Piece piece : pieces) {
            ItemStack stack = warm(piece, kind);
            if (!player.getInventory().add(stack)) {
                player.drop(stack, false);
            }
        }
        pieces.clear();
        lastTaken = level.getGameTime();
        level.playSound(null, worldPosition, SoundEvents.CHAIN_BREAK, SoundSource.BLOCKS, 0.7F, 1.2F);
        if (!ready) {
            tell(player, "message.rhys_blacksmithing.taken_early");
        }
        changed();
    }

    /** Metal that's taken out early is only as hot as it got. */
    private ItemStack warm(Piece piece, SmelterBlock.Kind kind) {
        return piece.heat > 0.05F ? Hot.heat(piece.stack, level, piece.heat * kind.keepsHeat) : piece.stack;
    }

    void dropEverything() {
        pieces.forEach(piece -> Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY(), worldPosition.getZ() + 0.5, warm(piece, SmelterBlock.Kind.BRICK_FORGE)));
        pieces.clear();
    }

    private static void tell(Player player, String message) {
        player.displayClientMessage(Component.translatable(message), true);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ListTag list = new ListTag();
        for (Piece piece : pieces) {
            CompoundTag one = new CompoundTag();
            one.put("Item", piece.stack.saveOptional(registries));
            one.putFloat("Heat", piece.heat);
            list.add(one);
        }
        tag.put("Pieces", list);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        pieces.clear();
        for (Tag one : tag.getList("Pieces", Tag.TAG_COMPOUND)) {
            ItemStack stack = ItemStack.parseOptional(registries, ((CompoundTag) one).getCompound("Item"));
            if (!stack.isEmpty()) {
                pieces.add(new Piece(stack, ((CompoundTag) one).getFloat("Heat")));
            }
        }
    }
}
