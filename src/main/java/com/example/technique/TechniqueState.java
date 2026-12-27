package com.example.technique;

import java.util.EnumMap;
import java.util.Map;
import net.minecraft.nbt.NbtCompound;

public class TechniqueState {
    private final Map<TechniqueElement, Integer> xpByElement = new EnumMap<>(TechniqueElement.class);
    private final Map<TechniqueElement, Integer> cooldowns = new EnumMap<>(TechniqueElement.class);
    public TechniqueElement selectedElement = TechniqueElement.SWORD;

    public int getXp(TechniqueElement element) {
        return Math.max(0, xpByElement.getOrDefault(element, 0));
    }

    public ProficiencyTier getTier(TechniqueElement element) {
        return ProficiencyTier.fromXp(getXp(element));
    }

    public int getCooldown(TechniqueElement element) {
        return Math.max(0, cooldowns.getOrDefault(element, 0));
    }

    public void setCooldown(TechniqueElement element, int ticks) {
        if (ticks <= 0) {
            cooldowns.remove(element);
        } else {
            cooldowns.put(element, ticks);
        }
    }

    public void tickCooldowns() {
        cooldowns.replaceAll((el, ticks) -> Math.max(0, ticks - 1));
        cooldowns.entrySet().removeIf(e -> e.getValue() <= 0);
    }

    public boolean awardXp(TechniqueElement element, int amount) {
        if (amount <= 0) return false;
        ProficiencyTier before = getTier(element);
        int updated = getXp(element) + amount;
        xpByElement.put(element, updated);
        ProficiencyTier after = getTier(element);
        return after != before;
    }

    public NbtCompound toNbt() {
        NbtCompound tag = new NbtCompound();
        tag.putString("selected", selectedElement.name());

        NbtCompound xpTag = new NbtCompound();
        for (TechniqueElement el : TechniqueElement.values()) {
            int xp = getXp(el);
            if (xp > 0) {
                xpTag.putInt(el.name(), xp);
            }
        }
        tag.put("xp", xpTag);

        NbtCompound cooldownTag = new NbtCompound();
        for (TechniqueElement el : TechniqueElement.values()) {
            int cd = getCooldown(el);
            if (cd > 0) {
                cooldownTag.putInt(el.name(), cd);
            }
        }
        tag.put("cooldowns", cooldownTag);

        return tag;
    }

    public void fromNbt(NbtCompound tag) {
        if (tag == null) return;
        selectedElement = TechniqueElement.fromName(tag.getString("selected"));

        xpByElement.clear();
        if (tag.contains("xp")) {
            NbtCompound xpTag = tag.getCompound("xp");
            for (String key : xpTag.getKeys()) {
                TechniqueElement el = TechniqueElement.fromName(key);
                xpByElement.put(el, Math.max(0, xpTag.getInt(key)));
            }
        }

        cooldowns.clear();
        if (tag.contains("cooldowns")) {
            NbtCompound cooldownTag = tag.getCompound("cooldowns");
            for (String key : cooldownTag.getKeys()) {
                TechniqueElement el = TechniqueElement.fromName(key);
                int cd = Math.max(0, cooldownTag.getInt(key));
                if (cd > 0) {
                    cooldowns.put(el, cd);
                }
            }
        }
    }
}
