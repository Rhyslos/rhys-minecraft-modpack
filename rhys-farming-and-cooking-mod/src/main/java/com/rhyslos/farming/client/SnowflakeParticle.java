package com.rhyslos.farming.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.Heightmap;

/** Drifts down and is gone when it reaches the ground, or a roof. */
public class SnowflakeParticle extends TextureSheetParticle {
    private final double ground;
    private final float sway;

    protected SnowflakeParticle(ClientLevel level, double x, double y, double z, double xSpeed, double zSpeed, SpriteSet sprites) {
        super(level, x, y, z);
        pickSprite(sprites);
        // Looking up the ground once is much cheaper than bumping into things on the way.
        ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z));
        hasPhysics = false;
        xd = xSpeed;
        zd = zSpeed;
        yd = -0.05 - random.nextFloat() * 0.03;
        sway = random.nextFloat() * Mth.TWO_PI;
        lifetime = 400;
        quadSize = 0.03F + random.nextFloat() * 0.035F;
        alpha = 0;
    }

    @Override
    public void tick() {
        xo = x;
        yo = y;
        zo = z;
        if (age++ >= lifetime || y <= ground + 0.05) {
            remove();
            return;
        }
        // Fades in, so it doesn't pop up out of nowhere.
        alpha = Math.min(alpha + 0.08F, 0.9F);
        move(xd + Mth.sin(age * 0.07F + sway) * 0.012, yd, zd + Mth.cos(age * 0.06F + sway) * 0.012);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    static ParticleProvider<SimpleParticleType> provider(SpriteSet sprites) {
        return (type, level, x, y, z, xSpeed, ySpeed, zSpeed) -> new SnowflakeParticle(level, x, y, z, xSpeed, zSpeed, sprites);
    }
}
