package dev.finishers;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.core.registries.BuiltInRegistries;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public class FinishersClient implements ClientModInitializer {
    /** How long after your last hit a death still counts as your kill (ticks). */
    private static final int CREDIT_TICKS = 100;

    private record Hit(long tick, ItemStack weapon) {}

    private final Map<Integer, Hit> recentHits = new HashMap<>();
    private final Map<Integer, DamageSource> seenDamage = new HashMap<>();
    private ItemStack lastRanged = ItemStack.EMPTY;
    private final Random random = new Random();
    private int chosen = -1; // a favourite finisher, or -1 to go by the weapon
    private ClientLevel lastLevel;
    private long ticks;
    private boolean includeMobs;

    @Override
    public void onInitializeClient() {
        Blood.register(); // client only, so a server with the mod never requires it of players
        BloodParticle.register();
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (level.isClientSide() && player == Minecraft.getInstance().player
                    && entity instanceof LivingEntity && (includeMobs || entity instanceof Player)) {
                recentHits.put(entity.getId(), new Hit(ticks, player.getMainHandItem().copy()));
            }
            return InteractionResult.PASS;
        });

        ClientTickEvents.END_CLIENT_TICK.register(this::tick);

        ClientPlayNetworking.registerGlobalReceiver(FinisherPayload.TYPE, (payload, context) -> {
            ClientLevel level = context.client().level;
            if (level != null) Finisher.start(level, payload, false, null);
        });

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("finishers", "impact"),
                (graphics, delta) -> ImpactFrames.render(graphics));

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registry) -> dispatcher.register(
                ClientCommandManager.literal("finisher")
                        .then(testCommand())
                        .then(styleCommand())
                        .then(themeCommand())
                        .then(ClientCommandManager.literal("banner").executes(ctx -> {
                            Banner.enabled = !Banner.enabled;
                            ctx.getSource().sendFeedback(Component.literal("Kill banner: " + (Banner.enabled ? "on" : "off")));
                            return 1;
                        }))
                        .then(ClientCommandManager.literal("flash").executes(ctx -> {
                            ImpactFrames.flashes = !ImpactFrames.flashes;
                            ctx.getSource().sendFeedback(Component.literal("Screen flashes: " + (ImpactFrames.flashes ? "on" : "off")));
                            return 1;
                        }))
                        .then(ClientCommandManager.literal("mobs").executes(ctx -> {
                            includeMobs = !includeMobs;
                            ctx.getSource().sendFeedback(Component.literal("Mob finishers: " + (includeMobs ? "on" : "off")));
                            return 1;
                        }))));
    }

    private LiteralArgumentBuilder<FabricClientCommandSource> styleCommand() {
        var command = ClientCommandManager.literal("style");
        for (int i = -1; i < Anim.STYLES; i++) {
            int style = i;
            String name = i < 0 ? "random" : Anim.NAMES[i];
            command.then(ClientCommandManager.literal(name).executes(ctx -> {
                chosen = style;
                ctx.getSource().sendFeedback(Component.literal("Finisher: " + name));
                return 1;
            }));
        }
        return command;
    }

    private LiteralArgumentBuilder<FabricClientCommandSource> themeCommand() {
        var command = ClientCommandManager.literal("theme");
        for (Theme theme : Theme.values()) {
            String name = theme.name().toLowerCase();
            command.then(ClientCommandManager.literal(name).executes(ctx -> {
                Theme.current = theme;
                ctx.getSource().sendFeedback(Component.literal("Effects: " + name));
                return 1;
            }));
        }
        return command;
    }

    private LiteralArgumentBuilder<FabricClientCommandSource> testCommand() {
        var command = ClientCommandManager.literal("test")
                .executes(ctx -> test(ctx.getSource().getPlayer(), -1));
        for (int i = 0; i < Anim.STYLES; i++) {
            int variant = i;
            command.then(ClientCommandManager.literal(Anim.NAMES[i])
                    .executes(ctx -> test(ctx.getSource().getPlayer(), variant)));
        }
        return command;
    }

    /** Plays a finisher in front of you, with a copy of you in both roles. -1 picks by held item. */
    private int test(Player me, int variant) {
        ItemStack weapon = me.getMainHandItem().copy();
        // With an empty hand, hand out a weapon that suits the style so there is something to see.
        if (weapon.isEmpty()) {
            weapon = new ItemStack(switch (variant) {
                case Anim.BEHEAD -> Items.DIAMOND_AXE;
                case Anim.IMPALE -> Items.TRIDENT;
                case Anim.SMASH -> Items.MACE;
                case Anim.ARCHER -> Items.BOW;
                default -> Items.DIAMOND_SWORD;
            });
        }
        float yaw = me.getYRot() * ((float) Math.PI / 180f);
        Vec3 at = me.position().add(-Math.sin(yaw) * 3.5, 0, Math.cos(yaw) * 3.5);
        // Use the nearest other player's avatar if there is one, otherwise yours.
        Player model = me;
        double nearest = 32 * 32;
        for (Player other : me.level().players()) {
            if (other != me && !(other instanceof Actor) && other.distanceToSqr(me) < nearest) {
                model = other;
                nearest = other.distanceToSqr(me);
            }
        }
        Finisher.start((ClientLevel) me.level(), new FinisherPayload(model.getId(), me.getId(), at.x, at.y, at.z,
                Anim.withIntro(variant < 0 ? variantFor(weapon) : variant, 1 + random.nextInt(2)), random.nextLong(), Item.getId(weapon.getItem())),
                true, weapon);
        return 1;
    }

    private int variantFor(ItemStack weapon) {
        if (chosen >= 0) return chosen;
        String name = BuiltInRegistries.ITEM.getKey(weapon.getItem()).getPath();
        if (name.endsWith("_sword")) return pick(Anim.BLADE, Anim.BEHEAD, Anim.TORNADO, Anim.BEG, Anim.AIR, Anim.CIRCLE,
                Anim.SWING, Anim.STORM, Anim.BLINK);
        if (name.endsWith("_axe")) return pick(Anim.BEHEAD, Anim.SMASH, Anim.BEG, Anim.CIRCLE);
        if (name.equals("mace")) return Anim.SMASH;
        if (name.equals("trident") || name.endsWith("_spear")) return Anim.IMPALE;
        if (isRanged(weapon)) return Anim.ARCHER;
        return pick(Anim.TORNADO, Anim.AIR, Anim.SWING, Anim.STORM);
    }

    private int pick(int... options) {
        return options[random.nextInt(options.length)];
    }

    private static boolean isRanged(ItemStack stack) {
        return stack.is(Items.BOW) || stack.is(Items.CROSSBOW);
    }

    /** Catches kills the attack event misses, such as arrows and thrown tridents. */
    private void watchDamage(Minecraft client) {
        ItemStack held = client.player.getMainHandItem();
        if (isRanged(held) || held.is(Items.TRIDENT)) lastRanged = held.copy();

        for (Player other : client.level.players()) {
            if (other == client.player || other instanceof Actor) continue;
            DamageSource source = other.getLastDamageSource();
            if (source == null || source == seenDamage.put(other.getId(), source)) continue;
            if (source.getEntity() != client.player) continue;
            boolean projectile = source.getDirectEntity() != client.player && !lastRanged.isEmpty();
            recentHits.put(other.getId(), new Hit(ticks, projectile ? lastRanged : held.copy()));
        }
    }

    private void tick(Minecraft client) {
        if (client.level != lastLevel) {
            lastLevel = client.level;
            recentHits.clear();
            seenDamage.clear();
            lastRanged = ItemStack.EMPTY;
            Finisher.clear();
            ImpactFrames.clear();
            Banner.clear();
        }
        if (client.level == null || client.isPaused()) return;
        ticks++;

        // Remember every living player's avatar for when they die.
        if (ticks % 4 == 0) {
            for (AbstractClientPlayer other : client.level.players()) {
                if (!(other instanceof Actor) && !other.isDeadOrDying()) {
                    Look.REMEMBERED.put(other.getId(), Look.of(other));
                }
            }
        }
        watchDamage(client);

        recentHits.entrySet().removeIf(hit -> {
            if (ticks - hit.getValue().tick() > CREDIT_TICKS) return true;
            Entity entity = client.level.getEntity(hit.getKey());
            if (entity == null) return true;
            if (!(entity instanceof LivingEntity victim) || !victim.isDeadOrDying()) return false;

            ItemStack weapon = hit.getValue().weapon();
            int style = variantFor(weapon);
            Look fallen = Look.REMEMBERED.get(victim.getId());
            Banner.kill(fallen != null ? fallen.profile().name() : victim.getName().getString(), Anim.NAMES[style]);
            Vec3 scene = Finisher.stage(client.level, client.player, victim.position());
            FinisherPayload payload = new FinisherPayload(victim.getId(), client.player.getId(), scene.x,
                    scene.y, scene.z, Anim.withIntro(style, random.nextInt(Anim.INTROS)), random.nextLong(),
                    Item.getId(weapon.getItem()));
            Finisher.start(client.level, payload, true, weapon);
            if (ClientPlayNetworking.canSend(FinisherPayload.TYPE)) ClientPlayNetworking.send(payload);
            return true;
        });

        Finisher.tickAll(client.level);
        ImpactFrames.tick();
        Banner.tick();
    }
}
