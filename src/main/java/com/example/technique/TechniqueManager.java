package com.example.technique;

import com.example.cultivation.CultivationManager;
import com.example.cultivation.PlayerCultivationState;
import com.example.technique.combat.palm.DefaultPalmTechnique;
import com.example.technique.combat.palm.EarthPalmTechnique;
import com.example.technique.combat.palm.FlamePalmTechnique;
import com.example.technique.combat.palm.LightningPalmTechnique;
import com.example.technique.combat.palm.WaterPalmTechnique;
import com.example.technique.combat.palm.WoodPalmTechnique;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public final class TechniqueManager {
    private static final Map<TechniqueElement, TechniqueStrategy> STRATEGIES = new EnumMap<>(TechniqueElement.class);

    static {
        register(new FlamePalmTechnique());
        register(new LightningPalmTechnique());
        register(new WaterPalmTechnique());
        register(new WoodPalmTechnique());
        register(new EarthPalmTechnique());
        for (TechniqueElement element : TechniqueElement.values()) {
            STRATEGIES.putIfAbsent(element, new DefaultPalmTechnique(element));
        }
    }

    private TechniqueManager() {}

    private static void register(TechniqueStrategy strategy) {
        STRATEGIES.put(strategy.element(), strategy);
    }

    public static TechniqueState get(ServerPlayerEntity player) {
        return CultivationManager.get(player).techniqueState;
    }

    public static void tick(ServerPlayerEntity player) {
        get(player).tickCooldowns();
    }

    public static void castElementalSpell(ServerPlayerEntity player, TechniqueElement element, boolean allowTerrainDestruction) {
        PlayerCultivationState cult = CultivationManager.get(player);
        TechniqueState tech = get(player);
        tech.selectedElement = element;

        int cd = tech.getCooldown(element);
        if (cd > 0) {
            player.sendMessage(Text.literal(element.title + " technique cooling down (" + (cd / 20 + 1) + "s).")
                    .formatted(Formatting.GRAY), true);
            return;
        }

        TechniqueStrategy strategy = STRATEGIES.getOrDefault(element, new DefaultPalmTechnique(element));
        float qiCost = strategy.qiCost(cult);
        if (cult.qi < qiCost) {
            player.sendMessage(Text.literal("Not enough Qi for " + element.title + " spell (" + (int) qiCost + " needed).")
                    .formatted(Formatting.RED), true);
            return;
        }

        ProficiencyTier tier = tech.getTier(element);
        strategy.cast(player, player.getServerWorld(), cult, tech, tier, allowTerrainDestruction);
    }
}
