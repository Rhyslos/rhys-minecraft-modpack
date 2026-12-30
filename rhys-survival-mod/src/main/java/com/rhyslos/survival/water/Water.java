package com.rhyslos.survival.water;

import com.mojang.serialization.Codec;
import com.rhyslos.survival.ModTags;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Locale;
import java.util.Optional;

/** What's in a pot or waterskin, or in the ground. The kinds you can drink go from best to worst. */
public enum Water implements StringRepresentable {
    NONE(0xFFFFFF),
    /** Rivers, rain, melted snow and anything boiled. */
    SAFE(0x3F76E4),
    /** Lakes and ponds. It might make you sick. */
    STILL(0x4A7BB0),
    /** Always makes you sick. */
    SWAMPY(0x6A7A3A),
    /** Makes you thirstier. */
    SEA(0x2B55A8),
    /** Not melted yet. */
    SNOW(0xFFFFFF),
    /** What's left of boiled sea water. */
    SALT(0xFFFFFF);

    public static final Codec<Water> CODEC = StringRepresentable.fromEnum(Water::values);
    public static final StreamCodec<ByteBuf, Water> STREAM_CODEC = ByteBufCodecs.idMapper(
            ByIdMap.continuous(Water::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO), Water::ordinal);

    public final int color;

    Water(int color) {
        this.color = color;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public boolean isLiquid() {
        return this == SAFE || this == STILL || this == SWAMPY || this == SEA;
    }

    /** Bad water ruins good water. */
    public Water mixedWith(Water other) {
        return ordinal() > other.ordinal() ? this : other;
    }

    /** What a fire turns it into. */
    public Water boiled() {
        return switch (this) {
            case STILL, SWAMPY, SNOW -> SAFE;
            case SEA -> SALT;
            default -> this;
        };
    }

    /** Minecraft's rivers don't really flow, so it's the biome that decides. */
    public static Water in(Holder<Biome> biome) {
        if (biome.is(ModTags.SWAMPY_WATER)) {
            return SWAMPY;
        }
        if (biome.is(ModTags.SEA_WATER)) {
            return SEA;
        }
        return biome.is(ModTags.RUNNING_WATER) ? SAFE : STILL;
    }

    /** The water a player is looking at, if nothing is in the way. */
    public static Optional<BlockPos> lookedAt(Player player) {
        if (player.isUnderWater()) {
            return Optional.empty();
        }
        Level level = player.level();
        Vec3 from = player.getEyePosition();
        Vec3 to = from.add(player.getViewVector(1).scale(player.blockInteractionRange()));
        BlockHitResult hit = level.clip(new ClipContext(from, to, ClipContext.Block.OUTLINE, ClipContext.Fluid.ANY, player));
        BlockPos pos = hit.getBlockPos();
        // A fence or a door standing in water is still a fence or a door.
        boolean water = hit.getType() == HitResult.Type.BLOCK && level.getFluidState(pos).is(FluidTags.WATER)
                && level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
        return water ? Optional.of(pos) : Optional.empty();
    }

    /** Looking up with rain falling on your face. */
    public static boolean canCatchRain(Player player) {
        return player.getXRot() < -60 && player.level().isRainingAt(BlockPos.containing(player.getEyePosition()).above());
    }
}
