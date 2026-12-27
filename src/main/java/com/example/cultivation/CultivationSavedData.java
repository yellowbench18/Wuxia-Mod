package com.example.cultivation;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.PersistentState;
import net.minecraft.world.PersistentStateManager;
import net.minecraft.world.World;

public class CultivationSavedData extends PersistentState {
    public final Map<UUID, PlayerCultivationState> players = new ConcurrentHashMap<>();

    public static final Type<CultivationSavedData> TYPE = new Type<>(
            CultivationSavedData::new,
            CultivationSavedData::fromNbt,
            null
    );

    public static CultivationSavedData getServerState(MinecraftServer server) {
        ServerWorldGuard guard = resolveOverworldManager(server);
        return guard.manager().getOrCreate(TYPE, "wuxia_cultivation");
    }

    private record ServerWorldGuard(PersistentStateManager manager) {}

    private static ServerWorldGuard resolveOverworldManager(MinecraftServer server) {
        Objects.requireNonNull(server, "MinecraftServer must not be null");
        var overworld = server.getWorld(World.OVERWORLD);
        if (overworld == null) {
            throw new IllegalStateException("Overworld is not loaded; cannot access wuxia_cultivation state");
        }
        return new ServerWorldGuard(overworld.getPersistentStateManager());
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        NbtCompound playersNbt = new NbtCompound();
        players.forEach((uuid, st) -> {
            NbtCompound pTag = new NbtCompound();
            // Keep legacy top-level keys for compatibility
            pTag.putInt("realm", st.realm.ordinal());
            pTag.putFloat("qi", st.qi);
            pTag.putInt("progress", st.progress);
            // Persist full state (minorStage, breakthroughReady, root, purity, body, quests)
            pTag.put("State", st.toNbt());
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

                if (pTag.contains("State")) {
                    st.fromNbt(pTag.getCompound("State"));
                } else {
                    int idx = Math.max(0, Math.min(realms.length - 1, pTag.getInt("realm")));
                    st.realm = realms[idx];
                    st.qi = Math.min(st.realm.maxQi, pTag.getFloat("qi"));
                    st.progress = pTag.getInt("progress");
                }

                st.qi = Math.max(0f, Math.min(st.realm.maxQi, st.qi));
                data.players.put(uuid, st);
            } catch (IllegalArgumentException ignored) {
            }
        }
        return data;
    }
}
