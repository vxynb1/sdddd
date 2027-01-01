package dev.finishers;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * One running finisher. Everything here is client-only and cosmetic:
 * the gore items and blood splats do not exist on the server.
 */
final class Finisher {
    static final int VARIANTS = Anim.STYLES * Anim.INTROS;

    private static final List<Finisher> ACTIVE = new ArrayList<>();
    private static final Map<Integer, Integer> GORE = new HashMap<>(); // entity id -> ticks left
    private static int nextId = -1_000_000;
    private static final int LINGER = 100; // how long the body stays after the animation

    private final Vec3 origin;   // where the victim stood
    private Vec3 pos;            // where the victim is now, as the fight moves
    private final Vec3 forward;  // direction from attacker to victim
    private final Random random;
    private final int variant, victimId, killerId;
    private final ItemStack head;
    private final boolean mine;
    private Actor attacker, victim;
    private final List<Actor> limbs = new ArrayList<>();
    private StuckWeapon stuck;
    private float yaw;
    private Look victimAvatar;
    private int age;
    private int lastTime = -1;

    private Finisher(ClientLevel level, FinisherPayload p, boolean mine, ItemStack weapon) {
        origin = new Vec3(p.x(), p.y(), p.z());
        pos = origin;
        random = new Random(p.seed());
        variant = Math.floorMod(p.variant(), VARIANTS);
        victimId = p.victimId();
        killerId = p.killerId();
        this.mine = mine;

        Entity killerEntity = level.getEntity(killerId);
        Entity victimEntity = level.getEntity(victimId);
        // The victim's own avatar, as last seen alive.
        Look victimLook = Look.REMEMBERED.get(victimId);
        if (victimLook == null && victimEntity instanceof AbstractClientPlayer player) victimLook = Look.of(player);
        head = headFor(victimLook);

        Vec3 dir = killerEntity == null ? Vec3.ZERO : pos.subtract(killerEntity.position()).multiply(1, 0, 1);
        if (dir.lengthSqr() < 0.01 && killerEntity != null) {
            dir = killerEntity.getLookAngle().multiply(1, 0, 1);
        }
        forward = dir.lengthSqr() < 0.0001 ? new Vec3(0, 0, 1) : dir.normalize();
        yaw = (float) Math.toDegrees(Math.atan2(-forward.x, forward.z));

        if (killerEntity instanceof AbstractClientPlayer killer) {
            attacker = spawn(level, Look.of(killer), false);
            attacker.taunt = random.nextInt(4);
            // The weapon that made the kill, even if they have switched since.
            ItemStack held = weapon != null ? weapon : new ItemStack(Item.byId(p.weapon()));
            attacker.setItemSlot(EquipmentSlot.MAINHAND, held.copy());
            Vec3 at = pos.subtract(forward.scale(1.1));
            attacker.place(at.x, at.y, at.z, yaw);
            // Mobs have no player avatar, so the killer's is borrowed.
            victimAvatar = victimLook != null ? victimLook : Look.of(killer);
            victim = spawn(level, victimAvatar, true);
            victim.place(pos.x, pos.y, pos.z, yaw + 180f);
            if (variant >= Anim.STYLES && victim.getMainHandItem().isEmpty()) {
                victim.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
            }
        }
    }

    private Actor spawn(ClientLevel level, Look source, boolean isVictim) {
        Actor actor = new Actor(level, source, isVictim, variant, nextId--);
        level.addEntity(actor);
        Actor.ALL.put(actor.getId(), actor);
        return actor;
    }

    private static void despawn(ClientLevel level, Actor actor) {
        if (actor == null) return;
        Actor.ALL.remove(actor.getId());
        level.removeEntity(actor.getId(), Entity.RemovalReason.DISCARDED);
    }

    static boolean hides(Entity entity) {
        for (Finisher f : ACTIVE) {
            if (f.attacker == null) continue;
            if (entity.getId() == f.victimId && entity instanceof Player p && p.isDeadOrDying()) return true;
            // A killer who walks away becomes visible again.
            if (entity.getId() == f.killerId && f.age <= Anim.length(f.variant) + Anim.TAUNT
                    && entity.position().distanceToSqr(f.origin) < 16) return true;
        }
        return false;
    }

    private static ItemStack headFor(Look look) {
        ItemStack stack = new ItemStack(Items.PLAYER_HEAD);
        if (look != null) stack.set(DataComponents.PROFILE, ResolvableProfile.createResolved(look.profile()));
        return stack;
    }

    /** {@code weapon} is null for finishers received from other players. */
    static void start(ClientLevel level, FinisherPayload payload, boolean mine, ItemStack weapon) {
        ACTIVE.add(new Finisher(level, payload, mine, weapon));
    }

    /** Moves the scene out in front of a killer who is too close to see it in first person. */
    static Vec3 stage(ClientLevel level, Player killer, Vec3 victim) {
        Vec3 away = victim.subtract(killer.position()).multiply(1, 0, 1);
        if (away.length() >= 3.3) return victim;
        if (away.lengthSqr() < 0.01) away = killer.getLookAngle().multiply(1, 0, 1);
        if (away.lengthSqr() < 0.0001) return victim;
        Vec3 moved = away.normalize().scale(3.3).add(killer.getX(), victim.y, killer.getZ());
        return level.getBlockState(BlockPos.containing(moved.x, moved.y + 1, moved.z)).isAir() ? moved : victim;
    }

    static void clear() {
        ACTIVE.clear();
        GORE.clear();
        Look.REMEMBERED.clear();
        Actor.ALL.clear();
    }

    static void tickAll(ClientLevel level) {
        ACTIVE.removeIf(f -> f.tick(level));
        GORE.entrySet().removeIf(e -> {
            e.setValue(e.getValue() - 1);
            if (e.getValue() > 0) return false;
            level.removeEntity(e.getKey(), Entity.RemovalReason.DISCARDED);
            return true;
        });
    }

    private boolean tick(ClientLevel level) {
        int time = (int) Anim.warp(variant, age);
        int t = time - Anim.introLength(variant); // negative during the opening fight
        // Blood, dust and sounds follow the victim across the ground.
        pos = origin.add(forward.scale(Anim.travel(variant, Anim.warp(variant, age)) * 0.9375 / 16));
        // Animation time stands still during a hit pause, so each event runs once.
        if (time != lastTime) {
            lastTime = time;
            if (t < 0) fight(level, time);
            else switch (variant % Anim.STYLES) {
                case Anim.BLADE -> blade(level, t);
                case Anim.BEHEAD -> behead(level, t);
                case Anim.IMPALE -> impale(level, t);
                case Anim.TORNADO -> tornado(level, t);
                case Anim.SMASH -> smash(level, t);
                case Anim.BEG -> beg(level, t);
                case Anim.AIR -> air(level, t);
                case Anim.CIRCLE -> circleDuel(level, t);
                case Anim.SWING -> swing(level, t);
                case Anim.STORM -> storm(level, t);
                case Anim.BLINK -> blink(level, t);
                default -> archer(level, t);
            }
        }
        // Buried weapons: the last stab of these finishers stays in the body.
        boolean stabbed = variant % Anim.STYLES == Anim.IMPALE && t >= 12
                || variant % Anim.STYLES == Anim.BLADE && t >= 70;
        if (stabbed && victim != null) {
            if (stuck == null && attacker != null && !attacker.getMainHandItem().isEmpty()) {
                stuck = new StuckWeapon(level, attacker.getMainHandItem(), nextId--);
                attacker.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            }
            if (stuck != null) stuck.follow(origin, yaw + 180f, victim.pose(age));
        }
        if (attacker != null && age < Anim.length(variant) + Anim.TAUNT) attacker.follow();
        if (victim != null) victim.follow();
        age++;
        if (age == Anim.length(variant) + Anim.TAUNT) despawn(level, attacker);
        if (age < Anim.length(variant) + LINGER) return false;
        despawn(level, victim);
        limbs.forEach(limb -> despawn(level, limb));
        if (stuck != null) stuck.remove(level);
        return true;
    }

    /** Effects for the opening where the victim fights back. */
    private void fight(ClientLevel level, int t) {
        if (variant / Anim.STYLES == 1) {
            if (t == 10) trail(level, 0.7, 1.4);
            if (t == 20) clash(level);
            if (t == 33) shove(level);
        } else {
            if (t == 8 || t == 18) trail(level, 0.7, 1.3);
            if (t == 26) shove(level);
        }
    }

    private void clash(ClientLevel level) {
        Vec3 at = pos.subtract(forward.scale(0.55)).add(0, 1.4, 0);
        for (int i = 0; i < 40; i++) {
            level.addParticle(i % 2 == 0 ? ParticleTypes.CRIT : ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z,
                    random.nextGaussian() * 0.6, random.nextGaussian() * 0.6, random.nextGaussian() * 0.6);
        }
        trail(level, 0.55, 1.4);
        sound(level, SoundEvents.ANVIL_LAND, 0.5f, 1.9f);
    }

    private void shove(ClientLevel level) {
        level.addParticle(ParticleTypes.EXPLOSION, pos.x, pos.y + 1, pos.z, 0, 0, 0);
        dust(level, 0.4, 16);
        sound(level, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1f, 0.7f);
        if (victim != null) victim.hurtTime = victim.hurtDuration = 8;
    }

    /** White crescent showing the path of a swing. */
    private void trail(ClientLevel level, double back, double height) {
        Vec3 at = pos.subtract(forward.scale(back));
        level.addParticle(Blood.SLASH, at.x, at.y + height, at.z, 0, 0, 0);
        sound(level, SoundEvents.PLAYER_ATTACK_SWEEP, 1f, 1.1f + random.nextFloat() * 0.3f);
    }

    private void blade(ClientLevel level, int t) {
        if (t == 10) { slash(level, 1.2); hit(level, 1.2, 0, 80, 0.25); }
        if (t > 15 && t <= 22) slash(level, 1.0);
        if (t == 22) hit(level, 1.1, 0, 90, 0.3);
        if (t == 32 || t == 48) dust(level, -1.0, 14);
        if (t == 40) { hit(level, 1.4, 0, 110, 0.3); slash(level, 1.8); }
        if (t == 48) pool(level, 0.9);
        if (t == 70) { bigHit(level, 0.35, 0.7); pool(level, 1.4); }
    }

    private void behead(ClientLevel level, int t) {
        if (t >= 13 && t < 18) slash(level, 1.5);
        if (t == 18) { slash(level, 1.6); bigHit(level, 1.5, 0); gore(level, head, 0.75); }
        if (t > 18 && t < 58 && t % 7 < 3) spray(level, t < 44 ? 1.45 : 0.9, 0, 12, 0.06, 0.4);
        if (t == 60) { hit(level, 0.3, -1.2, 50, 0.15); dust(level, -1.0, 18); pool(level, -1.4); }
    }

    private void impale(ClientLevel level, int t) {
        if (t == 12) hit(level, 1.1, 0, 110, 0.25);
        if (t > 14 && t < 44 && t % 3 == 0) spray(level, t < 28 ? 1.1 : 2.1, 0, 7, 0.08, 0.05);
        if (t == 46) {
            bigHit(level, 0.4, 0.9);
            crater(level, 0.9);
            pool(level, 1.2);
        }
    }

    private void tornado(ClientLevel level, int t) {
        if (t == 10) hit(level, 1.1, 0, 45, 0.2);
        if (t == 19) hit(level, 1.5, 0, 55, 0.25);
        if (t > 22 && t <= 28) slash(level, 1.0);
        if (t == 28) hit(level, 1.2, 0, 100, 0.35);
        if (t == 42) { hit(level, 1.6, 0.4, 60, 0.2); dust(level, 0.4, 16); }
        if (t > 42 && t < 50) slash(level, 2.3);
        if (t == 50) { bigHit(level, 2.0, 0.6); }
        if (t == 55) { crater(level, 0.9); spray(level, 0.3, 0.9, 120, 0.3, 0.3); pool(level, 1.3); }
    }

    private void smash(ClientLevel level, int t) {
        if (t == 8) dust(level, -1.4, 24);
        if (t > 20 && t < 34 && t % 2 == 0) slash(level, 2.8);
        if (t == 36) {
            spray(level, 1.4, 0.2, 200, 0.3, 0.6); // head bursts
            mist(level, 1.5, 0.2, 14);
            bigHit(level, 0.6, 0.4);
            crater(level, 0.4);
            spray(level, 0.4, 0.4, 250, 0.45, 0.35);
            pool(level, 0.9);
        }
    }

    private void archer(ClientLevel level, int t) {
        if (t == 10) { hit(level, 0.9, 0, 30, 0.15); dust(level, 0.2, 12); }
        if (t == 30) sound(level, SoundEvents.PLAYER_ATTACK_STRONG, 1f, 1.6f);
        if (t == 38 || t == 54) {
            arrowTrail(level);
            if (victim != null) victim.setArrowCount(t == 38 ? 2 : 6);
            if (t == 38) hit(level, 1.2, 0.9, 70, 0.3);
            else { bigHit(level, 1.3, 1.1); pool(level, 1.8); }
        }
    }

    /** One weapon impact. {@code back} is how far behind where the victim stood. */
    private void hit(ClientLevel level, double height, double back, int drops, double speed) {
        spray(level, height, back, drops, speed, 0.2);
        mist(level, height, back, 4);
        sound(level, SoundEvents.PLAYER_ATTACK_CRIT, 1f, 0.6f + random.nextFloat() * 0.2f);
        sound(level, SoundEvents.SLIME_BLOCK_BREAK, 0.9f, 0.55f);
        if (victim != null) victim.hurtTime = victim.hurtDuration = 8; // red flash
    }

    private void mist(ClientLevel level, double height, double back, int count) {
        Vec3 at = pos.add(forward.scale(back)).add(0, height, 0);
        for (int i = 0; i < count; i++) {
            level.addParticle(Theme.current == Theme.BLOOD ? Blood.MIST : Theme.current.cloud, at.x + random.nextGaussian() * 0.2, at.y + random.nextGaussian() * 0.2,
                    at.z + random.nextGaussian() * 0.2, random.nextGaussian() * 0.02, 0.01, random.nextGaussian() * 0.02);
        }
    }

    // The victim is kicked well back in this one, so effects sit about 1.7 blocks further on.
    private void swing(ClientLevel level, int t) {
        if (t == 14) { hit(level, 0.4, 0, 20, 0.1); dust(level, 0, 20); }
        if (t > 18 && t < 64 && t % 5 == 0) {
            dust(level, -1.1, 10);
            sound(level, SoundEvents.PLAYER_ATTACK_SWEEP, 1f, 0.5f + (t - 18) / 50f);
        }
        if (t == 64) sound(level, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1f, 0.5f);
        // They land about 4 blocks beyond where they stood.
        if (t == 80) { bigHit(level, 0.4, 3.8); crater(level, 3.8); pool(level, 4.2); }
        if (t == 88) { hit(level, 0.3, 4.0, 60, 0.2); dust(level, 3.8, 24); }
    }

    private void storm(ClientLevel level, int t) {
        if (t > 8 && t < 44 && t % 2 == 0) { // energy spiralling up
            for (int i = 0; i < 4; i++) {
                double a = t * 0.35 + i * Math.PI / 2;
                level.addParticle(ParticleTypes.ELECTRIC_SPARK, pos.x + Math.cos(a), pos.y + (t - 8) * 0.06,
                        pos.z + Math.sin(a), 0, 0.15, 0);
            }
        }
        if (t == 12 || t == 28) sound(level, SoundEvents.PLAYER_ATTACK_STRONG, 1f, t == 12 ? 0.4f : 0.8f);
        if (t == 46) {
            lightning(level);
            bigHit(level, 2.0, 0);
            crater(level, 0);
            sound(level, SoundEvents.LIGHTNING_BOLT_THUNDER, 1f, 1f);
        }
        if (t == 55) { dust(level, -0.5, 30); pool(level, -0.8); }
        if (t > 55 && t < 80 && t % 4 == 0) {
            level.addParticle(ParticleTypes.LARGE_SMOKE, pos.x - forward.x * -0.7, pos.y + 0.3,
                    pos.z - forward.z * -0.7, 0, 0.04, 0);
        }
    }

    /** A jagged bolt drawn with particles, from high above down to the victim. */
    private void lightning(ClientLevel level) {
        for (int strand = 0; strand < 3; strand++) {
            double x = pos.x, z = pos.z;
            for (double y = 2.0; y < 12; y += 0.12) {
                if (random.nextInt(6) == 0) {
                    x += random.nextGaussian() * 0.25;
                    z += random.nextGaussian() * 0.25;
                }
                level.addParticle(ParticleTypes.END_ROD, x, pos.y + y, z, 0, 0, 0);
            }
        }
    }

    private void blink(ClientLevel level, int t) {
        if (t >= 10 && t <= 42 && (t - 10) % 8 == 0) {
            trail(level, random.nextDouble() - 0.5, 0.8 + random.nextDouble());
            sound(level, SoundEvents.ENDERMAN_TELEPORT, 0.4f, 1.8f);
        }
        if (t >= 12 && t <= 36 && (t - 12) % 8 == 0) hit(level, 0.7 + random.nextDouble() * 0.8, 0, 60, 0.25);
        if (t == 54) { trail(level, 0.2, 1.5); bigHit(level, 1.5, 0); gore(level, head, 0.7); }
        if (t > 54 && t < 72 && t % 6 < 3) spray(level, t < 64 ? 1.3 : 0.8, 0, 10, 0.06, 0.4);
        if (t == 74) { dust(level, -0.9, 16); pool(level, -1.0); }
    }

    private void beg(ClientLevel level, int t) {
        if (t == 12) { hit(level, 1.0, 0, 30, 0.15); shove(level); }
        if (t == 20) dust(level, 1.0, 24);
        if (t == 28 || t == 36 || t == 44) dust(level, 1.4 + (t - 28) * 0.02, 6);
        if (t == 62 || t == 78 || t == 94) sound(level, SoundEvents.PLAYER_HURT, 0.5f, 1.4f);
        if (t >= 101 && t < 104) slash(level, 1.2);
        if (t == 104) { bigHit(level, 0.9, 1.7); gore(level, head, 0.6, 1.7); }
        if (t > 104 && t < 124 && t % 5 < 2) spray(level, 0.9, 1.7, 12, 0.05, 0.35);
        if (t == 132) { dust(level, 1.2, 14); pool(level, 1.2); }
    }

    private void circleDuel(ClientLevel level, int t) {
        if (t > 4 && t < 60 && t % 9 == 0) sound(level, SoundEvents.PLAYER_ATTACK_WEAK, 0.4f, 0.5f);
        if (t == 69) { dust(level, -1.1, 20); sound(level, SoundEvents.PLAYER_ATTACK_STRONG, 1f, 1.5f); }
        if (t == 72) { trail(level, 0.1, 1.2); hit(level, 1.2, 0.2, 100, 0.3); sever(level, 1); }
        if (t == 90) { trail(level, 0.1, 1.2); hit(level, 1.2, 0.3, 100, 0.3); sever(level, 2); }
        if (t > 72 && t < 104 && t % 4 == 0) spray(level, t < 96 ? 1.3 : 0.9, 0.3, 10, 0.12, 0.2);
        if (t == 108) { trail(level, 0.2, 1.1); bigHit(level, 1.0, 0.45); gore(level, head, 0.65, 0.45); }
        if (t == 128) { dust(level, -0.4, 14); pool(level, 0.1); }
    }

    private void sever(ClientLevel level, int limb) {
        if (victim == null) return;
        Actor arm = spawn(level, victimAvatar, true);
        arm.limb = limb;
        Vec3 at = pos.add(forward.scale(0.25));
        arm.place(at.x, at.y, at.z, yaw + 180f);
        limbs.add(arm);
    }

    private void air(ClientLevel level, int t) {
        if (t == 10) { hit(level, 1.2, 0, 60, 0.2); trail(level, 0.4, 1.4); dust(level, 0, 20); }
        if (t == 26) dust(level, -0.6, 20);
        if (t == 30) { hit(level, 3.2, 0.4, 100, 0.3); trail(level, 0.2, 3.2); }
        if (t >= 38 && t < 44) slash(level, 3.6);
        if (t == 48) hit(level, 2.6, 0.5, 80, 0.3);
        if (t == 55) { bigHit(level, 0.4, 0.9); crater(level, 0.9); pool(level, 1.2); }
    }

    private void bigHit(ClientLevel level, double height, double back) {
        hit(level, height, back, 240, 0.4);
        Vec3 ground = pos.add(forward.scale(back));
        level.addParticle(Blood.SHOCK, ground.x, ground.y + 0.06, ground.z, 0, 0, 0);
        mist(level, height, back, 10);
        if (mine) ImpactFrames.hit();
        sound(level, SoundEvents.ANVIL_LAND, 0.4f, 0.5f);
    }

    /** Ground debris kicked up by a landing. */
    private void dust(ClientLevel level, double along, int count) {
        Vec3 at = pos.add(forward.scale(along));
        BlockState ground = level.getBlockState(BlockPos.containing(at.x, at.y - 0.5, at.z));
        if (ground.isAir()) return;
        var particle = new BlockParticleOption(ParticleTypes.BLOCK, ground);
        for (int i = 0; i < count; i++) {
            double a = i * Math.PI * 2 / count;
            level.addParticle(particle, at.x + Math.cos(a) * 0.6, at.y + 0.15, at.z + Math.sin(a) * 0.6,
                    Math.cos(a), 0.4, Math.sin(a));
        }
    }

    private void crater(ClientLevel level, double along) {
        dust(level, along, 48);
        Vec3 at = pos.add(forward.scale(along));
        level.addParticle(ParticleTypes.EXPLOSION, at.x, at.y + 0.3, at.z, 0, 0, 0);
    }

    private void arrowTrail(ClientLevel level) {
        Vec3 from = pos.subtract(forward.scale(2.2)).add(0, 1.3, 0);
        for (int i = 0; i < 30; i++) {
            Vec3 at = from.add(forward.scale(i * 0.1));
            level.addParticle(ParticleTypes.CRIT, at.x, at.y, at.z, 0, 0, 0);
        }
        sound(level, SoundEvents.PLAYER_ATTACK_SWEEP, 1f, 1.8f);
    }

    private void spray(ClientLevel level, double height, double back, int count, double spread, double up) {
        Vec3 at = pos.add(forward.scale(back)).add(0, height, 0);
        if (Theme.current != Theme.BLOOD) {
            for (int i = 0; i < count / 3 + 1; i++) {
                level.addParticle(Theme.current.spark, at.x, at.y, at.z, random.nextGaussian() * spread * 0.6,
                        random.nextGaussian() * spread * 0.6 + 0.04, random.nextGaussian() * spread * 0.6);
            }
            return;
        }
        for (int i = 0; i < count; i++) {
            double push = random.nextDouble() * spread * 0.8; // mostly away from the attacker
            level.addParticle(Blood.DROP, at.x, at.y, at.z,
                    forward.x * push + random.nextGaussian() * spread * 0.5,
                    up * (0.3 + random.nextDouble()),
                    forward.z * push + random.nextGaussian() * spread * 0.5);
        }
    }

    private void pool(ClientLevel level, double back) {
        Vec3 at = pos.add(forward.scale(back));
        BlockPos below = BlockPos.containing(at.x, at.y - 0.1, at.z);
        if (Theme.current == Theme.BLOOD && !level.getBlockState(below).isAir()) {
            level.addParticle(Blood.POOL, at.x, at.y + 0.018 + random.nextDouble() * 0.004, at.z, 0, 0, 0);
        }
    }

    private void slash(ClientLevel level, double height) {
        level.addParticle(Blood.SLASH, pos.x - forward.x * 0.5, pos.y + height, pos.z - forward.z * 0.5, 0, 0, 0);
        level.addParticle(ParticleTypes.SWEEP_ATTACK, pos.x - forward.x * 0.4, pos.y + height,
                pos.z - forward.z * 0.4, 0, 0, 0);
        sound(level, SoundEvents.PLAYER_ATTACK_SWEEP, 1f, 0.8f + random.nextFloat() * 0.3f);
    }

    private void gore(ClientLevel level, ItemStack stack, double power) {
        gore(level, stack, power, 0);
    }

    private void gore(ClientLevel level, ItemStack stack, double power, double back) {
        ItemEntity item = new ItemEntity(level, pos.x + forward.x * back, pos.y + 1.4, pos.z + forward.z * back, stack.copy(),
                random.nextGaussian() * power * 0.4, power * (0.5 + random.nextDouble() * 0.5),
                random.nextGaussian() * power * 0.4);
        item.setId(nextId--);
        level.addEntity(item);
        GORE.put(item.getId(), 160);
    }

    private void sound(ClientLevel level, SoundEvent event, float volume, float pitch) {
        level.playLocalSound(pos.x, pos.y + 1, pos.z, event, SoundSource.PLAYERS, volume, pitch, false);
    }
}
