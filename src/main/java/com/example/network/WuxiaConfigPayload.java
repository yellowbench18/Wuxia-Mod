package com.example.network;

import com.example.WuxiaCultivation;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record WuxiaConfigPayload(
        int palmCooldownTicks,
        int senseCooldownTicks,
        int senseDurationTicks
) implements CustomPayload {

    public static final Id<WuxiaConfigPayload> ID =
            new Id<>(Identifier.of(WuxiaCultivation.MOD_ID, "wuxia_config"));

    public static final PacketCodec<RegistryByteBuf, WuxiaConfigPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.VAR_INT, WuxiaConfigPayload::palmCooldownTicks,
            PacketCodecs.VAR_INT, WuxiaConfigPayload::senseCooldownTicks,
            PacketCodecs.VAR_INT, WuxiaConfigPayload::senseDurationTicks,
            WuxiaConfigPayload::new
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
