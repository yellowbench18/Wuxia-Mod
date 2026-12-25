package com.example.network;

import com.example.WuxiaCultivation;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record CultivationActionPayload(
        int actionId,
        int filterMode, // 0 = all ores, 1 = valuables, 2 = chests/containers, 3 = item/block query
        String filterQuery
) implements CustomPayload {
    public static final int ACTION_BREAKTHROUGH = 1;
    public static final int ACTION_PALM_STRIKE = 2;
    public static final int ACTION_SHOW_INFO = 3;
    public static final int ACTION_DIVINE_SENSE = 4;
    public static final int ACTION_QINGGONG_JUMP = 5;
    public static final int ACTION_CAST_TECHNIQUE = 6;
    public static final int ACTION_CYCLE_ELEMENT = 7;

    public static final int FILTER_ALL_ORES = 0;
    public static final int FILTER_VALUABLES = 1;
    public static final int FILTER_CONTAINERS = 2;
    public static final int FILTER_QUERY = 3;

    public CultivationActionPayload(int actionId) {
        this(actionId, FILTER_ALL_ORES, "");
    }

    public static final Id<CultivationActionPayload> ID =
            new Id<>(Identifier.of(WuxiaCultivation.MOD_ID, "cultivation_action"));

    public static final PacketCodec<RegistryByteBuf, CultivationActionPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.VAR_INT, CultivationActionPayload::actionId,
            PacketCodecs.VAR_INT, CultivationActionPayload::filterMode,
            PacketCodecs.STRING, CultivationActionPayload::filterQuery,
            CultivationActionPayload::new
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
