package dev.finishers;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

/** Server side (or LAN host): passes a finisher on to other players who have the mod. */
public class FinishersMod implements ModInitializer {
    private final Map<UUID, Long> lastSent = new HashMap<>();

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playC2S().register(FinisherPayload.TYPE, FinisherPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(FinisherPayload.TYPE, FinisherPayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(FinisherPayload.TYPE, (payload, context) -> {
            ServerPlayer sender = context.player();
            long now = System.currentTimeMillis();
            if (now - lastSent.getOrDefault(sender.getUUID(), 0L) < 1000) return;
            if (!(sender.distanceToSqr(payload.x(), payload.y(), payload.z()) <= 32 * 32)) return;
            Entity victim = sender.level().getEntity(payload.victimId());
            if (victim != null && victim.isAlive()) return;
            lastSent.put(sender.getUUID(), now);
            FinisherPayload relay = new FinisherPayload(payload.victimId(), sender.getId(),
                    payload.x(), payload.y(), payload.z(), payload.variant(), payload.seed(), payload.weapon());

            for (ServerPlayer other : PlayerLookup.tracking(sender)) {
                if (other != sender && ServerPlayNetworking.canSend(other, FinisherPayload.TYPE)) {
                    ServerPlayNetworking.send(other, relay);
                }
            }
        });
    }
}
