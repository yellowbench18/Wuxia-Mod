package com.example.cultivation;

import com.example.WuxiaCultivation;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

public final class CultivationAttributeService {
    private static final Identifier H_ID = Identifier.of(WuxiaCultivation.MOD_ID, "realm_health");
    private static final Identifier A_ID = Identifier.of(WuxiaCultivation.MOD_ID, "realm_attack");
    private static final Identifier S_ID = Identifier.of(WuxiaCultivation.MOD_ID, "realm_speed");
    private static final Identifier ARMOR_ID = Identifier.of(WuxiaCultivation.MOD_ID, "realm_armor");
    private static final Identifier TOUGH_ID = Identifier.of(WuxiaCultivation.MOD_ID, "realm_toughness");
    private static final Identifier KB_ID = Identifier.of(WuxiaCultivation.MOD_ID, "realm_knockback");

    private CultivationAttributeService() {}

    public static void apply(ServerPlayerEntity p, CultivationRealm r) {
        PlayerCultivationState s = CultivationManager.get(p);
        double stageHealthBonus = (s.minorStage - 1) * 1.0; // +0.5 heart per stage above 1
        setMod(p, EntityAttributes.GENERIC_MAX_HEALTH, H_ID, r.bonusHealth + stageHealthBonus);
        setMod(p, EntityAttributes.GENERIC_ATTACK_DAMAGE, A_ID, r.bonusAttack);
        setMod(p, EntityAttributes.GENERIC_MOVEMENT_SPEED, S_ID, r.bonusSpeed);

        int tier = r.ordinal();
        setMod(p, EntityAttributes.GENERIC_ARMOR, ARMOR_ID, tier * 3.0);
        setMod(p, EntityAttributes.GENERIC_ARMOR_TOUGHNESS, TOUGH_ID, tier * 1.5);
        setMod(p, EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, KB_ID, Math.min(0.9, tier * 0.1));
        if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
    }

    public static void tickEffectResistance(ServerPlayerEntity p, CultivationRealm r) {
        if (p.age % 10 != 0) return;
        int tier = r.ordinal();

        if (tier >= 4) {
            p.removeStatusEffect(StatusEffects.POISON);
        }
        if (tier >= 6) {
            p.removeStatusEffect(StatusEffects.WITHER);
        }

        if (tier >= 2) {
            shortenEffect(p, StatusEffects.SLOWNESS, 20);
            shortenEffect(p, StatusEffects.MINING_FATIGUE, 20);
            shortenEffect(p, StatusEffects.NAUSEA, 30);
        }
        if (tier >= 3) {
            shortenEffect(p, StatusEffects.BLINDNESS, 20);
            shortenEffect(p, StatusEffects.HUNGER, 20);
            shortenEffect(p, StatusEffects.WEAKNESS, 20);
        }
    }

    private static void setMod(ServerPlayerEntity p, RegistryEntry<EntityAttribute> a, Identifier id, double v) {
        EntityAttributeInstance inst = p.getAttributeInstance(a);
        if (inst == null) return;
        inst.removeModifier(id);
        if (v != 0.0) {
            inst.addPersistentModifier(new EntityAttributeModifier(id, v, EntityAttributeModifier.Operation.ADD_VALUE));
        }
    }

    private static void shortenEffect(ServerPlayerEntity p, RegistryEntry<StatusEffect> effect, int amount) {
        StatusEffectInstance inst = p.getStatusEffect(effect);
        if (inst == null) return;
        int remaining = inst.getDuration() - amount;
        p.removeStatusEffect(effect);
        if (remaining > 5) {
            p.addStatusEffect(new StatusEffectInstance(
                    effect, remaining, inst.getAmplifier(), inst.isAmbient(), inst.shouldShowParticles(), inst.shouldShowIcon()));
        }
    }
}
