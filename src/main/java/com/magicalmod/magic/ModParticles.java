package com.magicalmod.magic;

import java.util.EnumMap;
import java.util.Map;

import com.magicalmod.MagicalMod;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.particles.SimpleParticleType;

/**
 * Кастомные частицы магии (не ванильные): по одному типу на заклинание плюс тип для босса.
 * Рендер с собственным шейдером находится на клиенте в {@code ModParticlesClient}.
 */
public final class ModParticles {
    private ModParticles() {}

    private static final Map<Spell, SimpleParticleType> BY_SPELL = new EnumMap<>(Spell.class);

    /** Фиолетовая магия босса. */
    public static final SimpleParticleType BOSS = FabricParticleTypes.simple(true);

    static {
        for (Spell spell : Spell.values()) {
            BY_SPELL.put(spell, FabricParticleTypes.simple(true));
        }
    }

    public static SimpleParticleType forSpell(Spell spell) {
        return BY_SPELL.get(spell);
    }

    public static void register() {
        Registry.register(BuiltInRegistries.PARTICLE_TYPE,
                MagicalMod.id("boss_magic"), BOSS);
        for (Spell spell : Spell.values()) {
            Registry.register(BuiltInRegistries.PARTICLE_TYPE,
                    MagicalMod.id("magic_" + spell.id()), BY_SPELL.get(spell));
        }
    }
}
