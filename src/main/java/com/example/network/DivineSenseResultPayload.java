package com.example.network;

import com.example.WuxiaCultivation;
import java.util.List;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

public record DivineSenseResultPayload(
        int durationTicks,
        boolean fullbright,
        List<Entry> entries
) implements CustomPayload {

    public record Entry(BlockPos pos, int colorRgb, String label) {
        public static final PacketCodec<RegistryByteBuf, Entry> CODEC = PacketCodec.tuple(
                BlockPos.PACKET_CODEC, Entry::pos,
                PacketCodecs.VAR_INT, Entry::colorRgb,
                PacketCodecs.STRING, Entry::label,
                Entry::new
        );
    }

    public static final Id<DivineSenseResultPayload> ID =
            new Id<>(Identifier.of(WuxiaCultivation.MOD_ID, "divine_sense_result"));

    public static final PacketCodec<RegistryByteBuf, DivineSenseResultPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.VAR_INT, DivineSenseResultPayload::durationTicks,
            PacketCodecs.BOOL, DivineSenseResultPayload::fullbright,
            Entry.CODEC.collect(PacketCodecs.toList()), DivineSenseResultPayload::entries,
            DivineSenseResultPayload::new
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
