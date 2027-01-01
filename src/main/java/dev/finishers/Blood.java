package dev.finishers;

import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;

public final class Blood {
    public static final SimpleParticleType DROP = FabricParticleTypes.simple(true);
    public static final SimpleParticleType SPLAT = FabricParticleTypes.simple(true);
    public static final SimpleParticleType POOL = FabricParticleTypes.simple(true);

    public static final SimpleParticleType SLASH = FabricParticleTypes.simple(true);

    public static final SimpleParticleType SHOCK = FabricParticleTypes.simple(true);
    public static final SimpleParticleType MIST = FabricParticleTypes.simple(true);

    static void register() {
        add("shock", SHOCK);
        add("mist", MIST);
        add("slash", SLASH);
        add("blood_drop", DROP);
        add("blood_splat", SPLAT);
        add("blood_pool", POOL);
    }

    private static void add(String name, SimpleParticleType type) {
        Registry.register(BuiltInRegistries.PARTICLE_TYPE, Identifier.fromNamespaceAndPath("finishers", name), type);
    }
}
