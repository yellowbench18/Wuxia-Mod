package com.example.network;

import com.example.WuxiaCultivation;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record WuxiaConfigPayload(
        int palmCooldownTicks,
        int senseCooldownTicks,
        int senseDurationTicks,
        float baseQiRegenPerSecond,
        float flightQiCostPerTick,
        int ascensionQuestsRequired,
        boolean bypassAscensionQuests,
        boolean grantAscensionNow
) implements CustomPayload {

    public static final Id<WuxiaConfigPayload> ID =
            new Id<>(Identifier.of(WuxiaCultivation.MOD_ID, "wuxia_config"));

    public static final PacketCodec<RegistryByteBuf, WuxiaConfigPayload> CODEC = PacketCodec.of(
            (payload, buf) -> {
                buf.writeVarInt(payload.palmCooldownTicks);
                buf.writeVarInt(payload.senseCooldownTicks);
                buf.writeVarInt(payload.senseDurationTicks);
                buf.writeFloat(payload.baseQiRegenPerSecond);
                buf.writeFloat(payload.flightQiCostPerTick);
                buf.writeVarInt(payload.ascensionQuestsRequired);
                buf.writeBoolean(payload.bypassAscensionQuests);
                buf.writeBoolean(payload.grantAscensionNow);
            },
            buf -> new WuxiaConfigPayload(
                    buf.readVarInt(),
                    buf.readVarInt(),
                    buf.readVarInt(),
                    buf.readFloat(),
                    buf.readFloat(),
                    buf.readVarInt(),
                    buf.readBoolean(),
                    buf.readBoolean()
            )
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
