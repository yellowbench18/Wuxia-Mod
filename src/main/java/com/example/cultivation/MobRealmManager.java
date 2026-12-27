package com.example.cultivation;

import com.example.WuxiaCultivation;
import com.example.config.WuxiaConfig;
import java.util.List;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.WitherEntity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.mob.ElderGuardianEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.WardenEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.random.Random;

public final class MobRealmManager {
    private static final String TAG_PREFIX_REALM = "wuxia_realm:";
    private static final String TAG_PREFIX_STAGE = "wuxia_stage:";
    private static final Identifier REALM_DAMAGE_MOD_ID =
            Identifier.of(WuxiaCultivation.MOD_ID, "mob_realm_damage");

    private MobRealmManager() {}

    public static void ensureAssigned(LivingEntity entity) {
        if (entity.getWorld().isClient || !(entity instanceof HostileEntity || entity instanceof EnderDragonEntity)) {
            return;
        }
        WuxiaConfig cfg = WuxiaConfig.get();
        if (!cfg.enableMobRealms) return;

        if (hasRealmTag(entity)) {
            applyDamageScaling(entity);
            return;
        }

        CultivationRealm baseRealm = baseRealmFor(entity);
        int stage = 5;
        Random rng = entity.getRandom();

        if (rng.nextDouble() < cfg.mobMinorBoostChance) {
            stage = 6 + rng.nextInt(4); // 6..9
        }

        CultivationRealm finalRealm = baseRealm;
        if (rng.nextDouble() < cfg.mobMajorBreakthroughChance) {
            finalRealm = baseRealm.next();
        }

        if (entity instanceof EnderDragonEntity && cfg.capEnderDragonAtNascentSoul) {
            if (finalRealm.ordinal() > CultivationRealm.NASCENT_SOUL.ordinal()) {
                finalRealm = CultivationRealm.NASCENT_SOUL;
            }
        }

        saveTags(entity, finalRealm, stage);
        applyHealthScaling(entity, finalRealm, stage);
        applyDamageScaling(entity);
        applyNameplate(entity, finalRealm, stage);
    }

    public static float damageMultiplier(LivingEntity attacker) {
        CultivationRealm realm = getRealm(attacker);
        int stage = getStage(attacker);
        float realmMult = 1.0f + (realm.ordinal() * 0.45f);
        float stageMult = 1.0f + ((stage - 5) * 0.08f);
        return Math.max(0.5f, realmMult * stageMult);
    }

    private static CultivationRealm baseRealmFor(LivingEntity entity) {
        if (entity instanceof EnderDragonEntity) return CultivationRealm.NASCENT_SOUL;
        if (entity instanceof WitherEntity || entity instanceof WardenEntity) return CultivationRealm.CORE_FORMATION;
        if (entity instanceof ElderGuardianEntity) return CultivationRealm.FOUNDATION_ESTABLISHMENT;
        return switch (RealmCombatScaling.classifyAttacker(entity)) {
            case SPECIAL -> CultivationRealm.FOUNDATION_ESTABLISHMENT;
            case BOSS, APEX_DRAGON -> CultivationRealm.CORE_FORMATION;
            case NORMAL -> CultivationRealm.QI_CONDENSATION;
        };
    }

    private static void applyHealthScaling(LivingEntity entity, CultivationRealm realm, int stage) {
        EntityAttributeInstance maxHp = entity.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
        if (maxHp == null) return;
        double mult = 1.0 + (realm.ordinal() * 0.35) + ((stage - 5) * 0.06);
        maxHp.setBaseValue(maxHp.getBaseValue() * Math.max(0.5, mult));
        entity.setHealth(entity.getMaxHealth());
    }

    private static void applyDamageScaling(LivingEntity entity) {
        EntityAttributeInstance attackDamage = entity.getAttributeInstance(EntityAttributes.GENERIC_ATTACK_DAMAGE);
        if (attackDamage == null) return;

        attackDamage.removeModifier(REALM_DAMAGE_MOD_ID);
        double bonusFactor = damageMultiplier(entity) - 1.0;
        if (bonusFactor != 0.0) {
            attackDamage.addPersistentModifier(new EntityAttributeModifier(
                    REALM_DAMAGE_MOD_ID,
                    bonusFactor,
                    EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
            ));
        }
    }

    private static void applyNameplate(LivingEntity entity, CultivationRealm realm, int stage) {
        Text baseName = entity.getType().getName();
        Text tag = Text.literal(" [" + realm.title + " Lv." + stage + "]").formatted(Formatting.GOLD);
        entity.setCustomName(baseName.copy().append(tag));
        entity.setCustomNameVisible(true);
    }

    private static boolean hasRealmTag(LivingEntity entity) {
        return entity.getCommandTags().stream().anyMatch(t -> t.startsWith(TAG_PREFIX_REALM));
    }

    private static void saveTags(LivingEntity entity, CultivationRealm realm, int stage) {
        entity.getCommandTags().removeIf(t -> t.startsWith(TAG_PREFIX_REALM) || t.startsWith(TAG_PREFIX_STAGE));
        entity.addCommandTag(TAG_PREFIX_REALM + realm.name());
        entity.addCommandTag(TAG_PREFIX_STAGE + stage);
    }

    public static CultivationRealm getRealm(LivingEntity entity) {
        for (String tag : entity.getCommandTags()) {
            if (tag.startsWith(TAG_PREFIX_REALM)) {
                try {
                    return CultivationRealm.valueOf(tag.substring(TAG_PREFIX_REALM.length()));
                } catch (IllegalArgumentException ignored) {}
            }
        }
        return baseRealmFor(entity);
    }

    public static int getStage(LivingEntity entity) {
        List<String> tags = List.copyOf(entity.getCommandTags());
        for (String tag : tags) {
            if (tag.startsWith(TAG_PREFIX_STAGE)) {
                try {
                    return Integer.parseInt(tag.substring(TAG_PREFIX_STAGE.length()));
                } catch (NumberFormatException ignored) {}
            }
        }
        return 5;
    }
}
