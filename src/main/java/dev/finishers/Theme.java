package dev.finishers;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;

/** What flies out on each hit. This is your own setting: it changes what you see. */
enum Theme {
    BLOOD(null, null),
    SOUL(ParticleTypes.SOUL_FIRE_FLAME, ParticleTypes.SOUL),
    FIRE(ParticleTypes.FLAME, ParticleTypes.LAVA),
    FROST(ParticleTypes.SNOWFLAKE, ParticleTypes.END_ROD),
    VOID(ParticleTypes.REVERSE_PORTAL, ParticleTypes.PORTAL),
    PARTY(ParticleTypes.FIREWORK, ParticleTypes.HAPPY_VILLAGER);

    static Theme current = BLOOD;
    final SimpleParticleType spark, cloud;

    Theme(SimpleParticleType spark, SimpleParticleType cloud) {
        this.spark = spark;
        this.cloud = cloud;
    }
}
