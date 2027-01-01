package dev.finishers;

import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;
import org.joml.Quaternionf;

/** Falling drops that leave flat splats where they land, plus a growing pool. */
final class BloodParticle extends SingleQuadParticle {
    private enum Kind { DROP, SPLAT, POOL, SLASH, SHOCK, MIST }

    private final Kind kind;
    private final float spin;

    private BloodParticle(Kind kind, ClientLevel level, double x, double y, double z,
                          double vx, double vy, double vz, SpriteSet sprites, RandomSource random) {
        super(level, x, y, z, sprites.get(random));
        this.kind = kind;
        this.spin = random.nextFloat() * 6.28f;
        this.xd = vx;
        this.yd = vy;
        this.zd = vz;
        this.gravity = kind == Kind.DROP ? 1.4f : 0f;
        this.hasPhysics = kind == Kind.DROP;
        this.lifetime = kind == Kind.DROP ? 80 : 400 + random.nextInt(100);
        this.quadSize = switch (kind) {
            case DROP -> 0.04f + random.nextFloat() * 0.05f;
            case SPLAT -> 0.12f + random.nextFloat() * 0.18f;
            case POOL -> 0.9f + random.nextFloat() * 0.3f;
            case SLASH -> 0.9f + random.nextFloat() * 0.4f;
            case SHOCK -> 2.6f;
            case MIST -> 0.6f + random.nextFloat() * 0.4f;
        };
        if (kind == Kind.SHOCK || kind == Kind.MIST) this.lifetime = kind == Kind.SHOCK ? 9 : 12;
        if (kind == Kind.SLASH) {
            this.lifetime = 5;
            this.roll = this.oRoll = spin;
        }
    }

    static void register() {
        add(Blood.DROP, Kind.DROP);
        add(Blood.SPLAT, Kind.SPLAT);
        add(Blood.POOL, Kind.POOL);
        add(Blood.SLASH, Kind.SLASH);
        add(Blood.SHOCK, Kind.SHOCK);
        add(Blood.MIST, Kind.MIST);
    }

    private static void add(SimpleParticleType type, Kind kind) {
        ParticleFactoryRegistry.getInstance().register(type, sprites -> new ParticleProvider<SimpleParticleType>() {
            @Override
            public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z,
                                           double vx, double vy, double vz, RandomSource random) {
                return new BloodParticle(kind, level, x, y, z, vx, vy, vz, sprites, random);
            }
        });
    }

    @Override
    public void tick() {
        super.tick();
        if (kind == Kind.DROP && onGround) {
            level.addParticle(Blood.SPLAT, x, y + 0.004 + random.nextFloat() * 0.012, z, 0, 0, 0);
            remove();
        }
    }

    @Override
    public float getQuadSize(float partialTick) {
        if (kind == Kind.SHOCK) return quadSize * Math.min(1f, (age + partialTick) / lifetime);
        if (kind == Kind.MIST) return quadSize * (0.5f + (age + partialTick) / lifetime);
        if (kind != Kind.POOL) return quadSize;
        return quadSize * Math.min(1f, 0.15f + (age + partialTick) / 50f);
    }

    @Override
    public FacingCameraMode getFacingCameraMode() {
        if (kind == Kind.DROP || kind == Kind.SLASH || kind == Kind.MIST) return super.getFacingCameraMode();
        return (Quaternionf rotation, Camera camera, float partialTick) ->
                rotation.rotationY(spin).rotateX((float) (-Math.PI / 2));
    }

    @Override
    protected Layer getLayer() {
        return Layer.OPAQUE;
    }
}
