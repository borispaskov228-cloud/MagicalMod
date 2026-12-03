package com.magicalmod.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.RandomSource;

/**
 * Частица магии: рисуется через собственный шейдер {@link ModParticlesClient#MAGIC_PIPELINE}
 * вместо ванильных типов частиц. Движение и затухание задаются модом.
 */
public final class MagicParticle extends SingleQuadParticle {
    private final float startAlpha;
    private final float swirl;
    private final float phase;

    protected MagicParticle(ClientLevel level, double x, double y, double z,
                            double vx, double vy, double vz,
                            TextureAtlasSprite sprite, RandomSource random,
                            float r, float g, float b, float size, int maxAge) {
        super(level, x, y, z, vx, vy, vz, sprite);
        this.setLifetime(maxAge);
        this.quadSize = size;
        this.gravity = 0.0F;
        this.friction = 0.93F;
        this.hasPhysics = false;
        this.startAlpha = 0.92F;
        this.swirl = 0.008F + random.nextFloat() * 0.012F;
        this.phase = random.nextFloat() * 6.2831855F;
        this.alpha = this.startAlpha;
        setColor(r, g, b);
    }

    @Override
    public ParticleRenderType getGroup() {
        return ParticleRenderType.SINGLE_QUADS;
    }

    @Override
    protected Layer getLayer() {
        return ModParticlesClient.MAGIC_LAYER;
    }

    @Override
    public void tick() {
        super.tick();
        // Мягкая спираль вокруг точки вылета — своя анимация, не ванильная.
        this.xd += Math.cos(this.phase + this.age * 0.22D) * this.swirl;
        this.zd += Math.sin(this.phase + this.age * 0.22D) * this.swirl;
        this.yd += 0.004D;
        float t = (float) this.age / (float) Math.max(1, this.getLifetime());
        this.alpha = this.startAlpha * (1.0F - t * t);
        this.quadSize *= 0.985F + 0.03F * (1.0F - t);
    }
}
