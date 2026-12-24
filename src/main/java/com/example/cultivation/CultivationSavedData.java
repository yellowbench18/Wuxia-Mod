package com.example.cultivation;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.PersistentState;
import net.minecraft.world.PersistentStateManager;
import net.minecraft.world.World;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class CultivationSavedData extends PersistentState {
    public final Map<UUID, PlayerCultivationState> players = new ConcurrentHashMap<>();

    public static final Type<CultivationSavedData> TYPE = new Type<>(
            CultivationSavedData::new,
            CultivationSavedData::fromNbt,
            null
    );

    public static CultivationSavedData getServerState(MinecraftServer server) {
        PersistentStateManager manager = server.getWorld(World.OVERWORLD).getPersistentStateManager();
        CultivationSavedData state = manager.getOrCreate(TYPE, "wuxia_cultivation");
        state.markDirty();
        return state;
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        NbtCompound playersNbt = new NbtCompound();
        players.forEach((uuid, st) -> {
            NbtCompound pTag = new NbtCompound();
            pTag.putInt("realm", st.realm.ordinal());
            pTag.putFloat("qi", st.qi);
            pTag.putInt("progress", st.progress);
            playersNbt.put(uuid.toString(), pTag);
        });
        nbt.put("players", playersNbt);
        return nbt;
    }

    public static CultivationSavedData fromNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        CultivationSavedData data = new CultivationSavedData();
        NbtCompound playersNbt = nbt.getCompound("players");
        CultivationRealm[] realms = CultivationRealm.values();
        for (String key : playersNbt.getKeys()) {
            try {
                UUID uuid = UUID.fromString(key);
                NbtCompound pTag = playersNbt.getCompound(key);
                PlayerCultivationState st = new PlayerCultivationState();
                int idx = Math.max(0, Math.min(realms.length - 1, pTag.getInt("realm")));
                st.realm = realms[idx];
                st.qi = Math.min(st.realm.maxQi, pTag.getFloat("qi"));
                st.progress = pTag.getInt("progress");
                data.players.put(uuid, st);
            } catch (IllegalArgumentException ignored) {}
        }
        return data;
    }
}
