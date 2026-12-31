package com.rhyslos.blacksmithing.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.particles.SimpleParticleType;

/** A tiny glowing bit of metal that falls and goes from yellow to red. */
public class SparkParticle extends TextureSheetParticle {
    protected SparkParticle(ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, SpriteSet sprites) {
        super(level, x, y, z);
        pickSprite(sprites);
        xd = xSpeed;
        yd = ySpeed;
        zd = zSpeed;
        gravity = 0.9F;
        friction = 0.96F;
        lifetime = 8 + random.nextInt(12);
        quadSize = 0.012F + random.nextFloat() * 0.018F;
        setColor(1, 0.95F, 0.6F);
    }

    @Override
    public void tick() {
        super.tick();
        float old = age / (float) lifetime;
        setColor(1, 0.95F - old * 0.7F, 0.6F - old * 0.55F);
    }

    @Override
    public float getQuadSize(float partialTick) {
        return quadSize * (1 - (age + partialTick) / (lifetime + 1) * 0.6F);
    }

    @Override
    protected int getLightColor(float partialTick) {
        return LightTexture.FULL_BRIGHT;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_OPAQUE;
    }

    static ParticleProvider<SimpleParticleType> provider(SpriteSet sprites) {
        return (type, level, x, y, z, xSpeed, ySpeed, zSpeed) -> new SparkParticle(level, x, y, z, xSpeed, ySpeed, zSpeed, sprites);
    }
}
