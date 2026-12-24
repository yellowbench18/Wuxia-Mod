package com.example.network;

import com.example.WuxiaCultivation;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record CultivationActionPayload(int actionId) implements CustomPayload {
    public static final int ACTION_BREAKTHROUGH = 1;
    public static final int ACTION_PALM_STRIKE = 2;
    public static final int ACTION_SHOW_INFO = 3;
    public static final int ACTION_DIVINE_SENSE = 4;
    public static final int ACTION_QINGGONG_JUMP = 5;

    public static final Id<CultivationActionPayload> ID =
            new Id<>(Identifier.of(WuxiaCultivation.MOD_ID, "cultivation_action"));
    public static final PacketCodec<RegistryByteBuf, CultivationActionPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.VAR_INT, CultivationActionPayload::actionId, CultivationActionPayload::new);

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}

