package com.example.network;
import com.example.WuxiaCultivation;
import net.minecraft.network.RegistryByteBuf; import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs; import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
public record CultivationSyncPayload(int realmOrdinal, float qi, float maxQi, int progress, int requiredProgress) implements CustomPayload {
    public static final Id<CultivationSyncPayload> ID = new Id<>(Identifier.of(WuxiaCultivation.MOD_ID, "cultivation_sync"));
    public static final PacketCodec<RegistryByteBuf, CultivationSyncPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.VAR_INT, CultivationSyncPayload::realmOrdinal, PacketCodecs.FLOAT, CultivationSyncPayload::qi,
            PacketCodecs.FLOAT, CultivationSyncPayload::maxQi, PacketCodecs.VAR_INT, CultivationSyncPayload::progress,
            PacketCodecs.VAR_INT, CultivationSyncPayload::requiredProgress, CultivationSyncPayload::new);
    @Override public Id<? extends CustomPayload> getId() { return ID; }
}
