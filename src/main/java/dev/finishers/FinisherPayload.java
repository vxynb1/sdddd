package dev.finishers;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record FinisherPayload(int victimId, int killerId, double x, double y, double z, int variant, long seed, int weapon)
        implements CustomPacketPayload {

    public static final Type<FinisherPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath("finishers", "play"));

    public static final StreamCodec<RegistryFriendlyByteBuf, FinisherPayload> CODEC = StreamCodec.of(
            (buf, p) -> {
                buf.writeVarInt(p.victimId);
                buf.writeVarInt(p.killerId);
                buf.writeDouble(p.x);
                buf.writeDouble(p.y);
                buf.writeDouble(p.z);
                buf.writeVarInt(p.variant);
                buf.writeLong(p.seed);
                buf.writeVarInt(p.weapon);
            },
            buf -> new FinisherPayload(buf.readVarInt(), buf.readVarInt(), buf.readDouble(), buf.readDouble(),
                    buf.readDouble(), buf.readVarInt(), buf.readLong(), buf.readVarInt()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
