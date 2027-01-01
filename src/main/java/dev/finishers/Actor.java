package dev.finishers;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** A client-only copy of a player that performs one side of a finisher. */
public final class Actor extends RemotePlayer {
    /** Entity id to actor, read by the model mixin. */
    public static final Map<Integer, Actor> ALL = new HashMap<>();

    private final PlayerSkin skin;
    public final boolean victim;
    public final int variant;
    public Vec3 home;     // where it was spawned
    public float facing;
    int taunt;           // which celebration the attacker does
    public int limb; // 0 whole body, 1 only the right arm, 2 only the left arm

    Actor(ClientLevel level, Look look, boolean victim, int variant, int id) {
        super(level, new GameProfile(UUID.randomUUID(), look.profile().name()));
        this.skin = look.skin();
        this.victim = victim;
        this.variant = variant;
        setId(id);
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            setItemSlot(slot, look.gear().get(slot).copy());
        }
    }

    void place(double x, double y, double z, float yaw) {
        home = new Vec3(x, y, z);
        facing = yaw;
        snapTo(x, y, z, yaw, 0f);
        yRotO = yaw;
        yBodyRot = yBodyRotO = yaw;
        yHeadRot = yHeadRotO = yaw;
    }

    /** Moves the entity itself, hitbox and shadow included, to where the animation has got to. */
    void follow() {
        float[] p = pose(tickCount);
        Vector3f move = new Vector3f(p[4], Math.max(0f, p[2]), -p[3])
                .mul(0.9375f / 16f)
                .rotateY((float) Math.toRadians(180f - facing));
        setPos(home.x + move.x, home.y + move.y, home.z + move.z);
    }

    /** Current pose. {@code age} includes the partial tick. */
    public float[] pose(float age) {
        float[] pose = Anim.sample(victim, variant, Anim.warp(variant, age));
        if (!victim && age > Anim.length(variant)) Anim.taunt(pose, taunt, age - Anim.length(variant));
        return pose;
    }

    public boolean headGone(float age) {
        if (!victim) return false;
        float t = Anim.warp(variant, age) - Anim.introLength(variant);
        return switch (variant % Anim.STYLES) {
            case Anim.BEHEAD -> t >= 18;
            case Anim.SMASH -> t >= 36;
            case Anim.BEG -> t >= 104;
            case Anim.CIRCLE -> t >= 108;
            case Anim.BLINK -> t >= 54;
            default -> false;
        };
    }

    /** True while the actor is aiming a bow. */
    public boolean aiming(float age) {
        float t = Anim.warp(variant, age);
        return !victim && variant % Anim.STYLES == Anim.ARCHER && (t >= 18 && t < 42 || t >= 48 && t < 62);
    }

    public boolean armGone(float age) {
        if (!victim) return false;
        float t = Anim.warp(variant, age) - Anim.introLength(variant);
        return variant % Anim.STYLES == Anim.IMPALE && t >= 46 || variant % Anim.STYLES == Anim.CIRCLE && t >= 90;
    }

    public boolean rightArmGone(float age) {
        return victim && variant % Anim.STYLES == Anim.CIRCLE && Anim.warp(variant, age) >= 72;
    }

    @Override
    public boolean shouldShowName() {
        return false;
    }

    @Override
    public PlayerSkin getSkin() {
        return skin;
    }

    @Override
    public boolean isModelPartShown(PlayerModelPart part) {
        return part != PlayerModelPart.CAPE;
    }

    @Override
    public boolean isPickable() {
        return false; // attacking a fake entity would get you kicked
    }

    @Override
    public boolean isPushable() {
        return false;
    }
}
