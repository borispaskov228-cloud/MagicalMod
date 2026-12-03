package com.magicalmod.client;

import com.magicalmod.MagicalMod;
import com.magicalmod.magic.ModParticles;
import com.magicalmod.magic.Spell;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.fabricmc.fabric.api.client.particle.v1.FabricSpriteProvider;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.particles.SimpleParticleType;

/** Клиентская часть кастомных частиц и их шейдера. */
public final class ModParticlesClient {
    private ModParticlesClient() {}

    /** Собственный конвейер с шейдерами magicalmod:core/magic. */
    public static final RenderPipeline MAGIC_PIPELINE = RenderPipeline.builder()
            .withLocation(MagicalMod.id("pipeline/magic"))
            .withVertexShader(MagicalMod.id("core/magic"))
            .withFragmentShader(MagicalMod.id("core/magic"))
            .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
            .withUniform("Projection", UniformType.UNIFORM_BUFFER)
            .withUniform("Fog", UniformType.UNIFORM_BUFFER)
            .withSampler("Sampler0")
            .withSampler("Sampler2")
            .withVertexFormat(DefaultVertexFormat.PARTICLE, VertexFormat.Mode.QUADS)
            .withBlend(BlendFunction.ADDITIVE)
            .withCull(false)
            .withDepthWrite(false)
            .build();

    /** Свой слой частиц: тот же атлас, но другой pipeline (аддитивное свечение). */
    public static final SingleQuadParticle.Layer MAGIC_LAYER =
            new SingleQuadParticle.Layer(false, TextureAtlas.LOCATION_PARTICLES, MAGIC_PIPELINE);

    public static void register() {
        for (Spell spell : Spell.values()) {
            ParticleFactoryRegistry.getInstance().register(ModParticles.forSpell(spell),
                    sprites -> factory(sprites, spell.color(), 0.26F, 34));
        }
        ParticleFactoryRegistry.getInstance().register(ModParticles.BOSS,
                sprites -> factory(sprites, 0xB388FF, 0.32F, 46));
    }

    private static ParticleProvider<SimpleParticleType> factory(
            FabricSpriteProvider sprites, int color, float size, int lifetime) {
        float r = (float) ((color >> 16) & 0xFF) / 255.0F;
        float g = (float) ((color >> 8) & 0xFF) / 255.0F;
        float b = (float) (color & 0xFF) / 255.0F;
        return (type, level, x, y, z, vx, vy, vz, random) ->
                new MagicParticle(level, x, y, z, vx, vy, vz, sprite(sprites),
                        random, r, g, b, size, lifetime);
    }

    /** Не падаем, если спрайт по какой-то причине не загрузился. */
    private static net.minecraft.client.renderer.texture.TextureAtlasSprite sprite(
            FabricSpriteProvider sprites) {
        try {
            return sprites.first();
        } catch (RuntimeException e) {
            return sprites.getAtlas().missingSprite();
        }
    }
}
