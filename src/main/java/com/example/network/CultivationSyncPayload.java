package com.example.network;

import com.example.WuxiaCultivation;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record CultivationSyncPayload(
        int realmOrdinal,
        float qi,
        float maxQi,
        int progress,
        int requiredProgress,
        int minorStage,
        boolean breakthroughReady,
        boolean crippledMeridians,
        int combatTrialKills,
        int ascensionQuestsCompleted,
        String spiritualRoot,
        int rootPurity,
        String innateBody,
        boolean activeBiomeBlessing,
        boolean requireMonsterCoresForProgress,
        int ascensionQuestsRequired,
        boolean bypassAscensionQuests,
        double forcedBreakthroughBaseChance
) implements CustomPayload {

    public static final Id<CultivationSyncPayload> ID =
            new Id<>(Identifier.of(WuxiaCultivation.MOD_ID, "cultivation_sync"));

    public static final PacketCodec<RegistryByteBuf, CultivationSyncPayload> CODEC =
            PacketCodec.of(CultivationSyncPayload::write, CultivationSyncPayload::new);

    private CultivationSyncPayload(RegistryByteBuf buf) {
        this(
                buf.readVarInt(),
                buf.readFloat(),
                buf.readFloat(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readString(),
                buf.readVarInt(),
                buf.readString(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readVarInt(),
                buf.readBoolean(),
                buf.readDouble()
        );
    }

    private void write(RegistryByteBuf buf) {
        buf.writeVarInt(realmOrdinal);
        buf.writeFloat(qi);
        buf.writeFloat(maxQi);
        buf.writeVarInt(progress);
        buf.writeVarInt(requiredProgress);
        buf.writeVarInt(minorStage);
        buf.writeBoolean(breakthroughReady);
        buf.writeBoolean(crippledMeridians);
        buf.writeVarInt(combatTrialKills);
        buf.writeVarInt(ascensionQuestsCompleted);
        buf.writeString(spiritualRoot != null ? spiritualRoot : "");
        buf.writeVarInt(rootPurity);
        buf.writeString(innateBody != null ? innateBody : "");
        buf.writeBoolean(activeBiomeBlessing);
        buf.writeBoolean(requireMonsterCoresForProgress);
        buf.writeVarInt(ascensionQuestsRequired);
        buf.writeBoolean(bypassAscensionQuests);
        buf.writeDouble(forcedBreakthroughBaseChance);
    }

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
