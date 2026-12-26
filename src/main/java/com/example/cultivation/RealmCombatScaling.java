package com.example.cultivation;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.boss.WitherEntity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.ElderGuardianEntity;
import net.minecraft.entity.mob.IllagerEntity;
import net.minecraft.entity.mob.PatrolEntity;
import net.minecraft.entity.mob.WardenEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;

public final class RealmCombatScaling {
    private RealmCombatScaling() {}

    public enum ThreatTier {
        NORMAL(0),
        SPECIAL(1),
        BOSS(2),
        APEX_DRAGON(3);

        public final int level;
        ThreatTier(int level) { this.level = level; }
    }

    public static ThreatTier classifyAttacker(Entity attacker) {
        if (attacker instanceof EnderDragonEntity) return ThreatTier.APEX_DRAGON;
        if (attacker instanceof WitherEntity
                || attacker instanceof WardenEntity
                || attacker instanceof ElderGuardianEntity) {
            return ThreatTier.BOSS;
        }
        if (attacker instanceof IllagerEntity || attacker instanceof PatrolEntity) {
            return ThreatTier.SPECIAL;
        }
        return ThreatTier.NORMAL;
    }

    public static int subTierIndex(PlayerCultivationState state) {
        int stage = MinorStageHelper.clampStage(state.minorStage);
        return (stage - 1) / 3; // 0 (1-3), 1 (4-6), 2 (7-9)
    }

    public static boolean canDamagePlayer(ServerPlayerEntity player, DamageSource source) {
        PlayerCultivationState state = CultivationManager.get(player);
        CultivationRealm realm = state.realm;
        Entity attacker = source.getAttacker();

        // Non-entity / environmental damage stays allowed (handled by multiplier)
        if (attacker == null) return true;

        // Ascension: only another Ascension cultivator can harm
        if (realm == CultivationRealm.ASCENSION) {
            if (attacker instanceof ServerPlayerEntity other) {
                return CultivationManager.get(other).realm == CultivationRealm.ASCENSION;
            }
            return false;
        }

        ThreatTier tier = classifyAttacker(attacker);
        return switch (realm) {
            case MORTAL, QI_CONDENSATION -> true; // All mobs can harm
            case FOUNDATION_ESTABLISHMENT -> tier.level >= ThreatTier.SPECIAL.level;
            case CORE_FORMATION -> tier.level >= ThreatTier.BOSS.level;
            case NASCENT_SOUL -> tier.level >= ThreatTier.BOSS.level; // Dragon + Wither/Warden/Guardian
            case SOUL_TRANSFORMATION -> tier == ThreatTier.APEX_DRAGON;
            case ASCENSION -> false;
        };
    }

    public static float modifyIncomingDamage(ServerPlayerEntity player, DamageSource source, float amount) {
        PlayerCultivationState state = CultivationManager.get(player);
        int sub = subTierIndex(state);
        Entity attacker = source.getAttacker();

        if (attacker instanceof EnderDragonEntity) {
            return switch (state.realm) {
                case NASCENT_SOUL -> amount; // Full/unreduced Ender Dragon damage
                case SOUL_TRANSFORMATION -> amount * switch (sub) {
                    case 0 -> 0.20f;
                    case 1 -> 0.175f;
                    default -> 0.15f;
                };
                case ASCENSION -> amount * 0.05f;
                default -> amount * (1.0f - state.realm.ordinal() * 0.10f);
            };
        }

        float factor = switch (state.realm) {
            case MORTAL -> 1.0f;
            case QI_CONDENSATION -> switch (sub) {
                case 0 -> 0.90f;
                case 1 -> 0.80f;
                default -> 0.70f;
            };
            case FOUNDATION_ESTABLISHMENT -> switch (sub) {
                case 0 -> 0.85f;
                case 1 -> 0.70f;
                default -> 0.55f;
            };
            case CORE_FORMATION -> switch (sub) {
                case 0 -> 0.80f;
                case 1 -> 0.65f;
                default -> 0.50f;
            };
            case NASCENT_SOUL -> switch (sub) {
                case 0 -> 0.40f;
                case 1 -> 0.30f;
                default -> 0.20f;
            };
            case SOUL_TRANSFORMATION -> switch (sub) {
                case 0 -> 0.20f;
                case 1 -> 0.175f;
                default -> 0.15f;
            };
            case ASCENSION -> 0.05f;
        };

        return amount * factor;
    }

    public static float bareHandFloorDamage(CultivationRealm realm, int subTier) {
        return switch (realm) {
            case MORTAL -> 1.0f;
            case QI_CONDENSATION -> switch (subTier) {
                case 0 -> 3.0f;
                case 1 -> 4.5f;
                default -> 6.5f;
            };
            case FOUNDATION_ESTABLISHMENT -> switch (subTier) {
                case 0 -> 10.0f;
                case 1 -> 14.0f;
                default -> 18.0f;
            };
            case CORE_FORMATION -> switch (subTier) {
                case 0 -> 26.0f;
                case 1 -> 35.0f;
                default -> 45.0f;
            };
            case NASCENT_SOUL -> switch (subTier) {
                case 0 -> 60.0f;
                case 1 -> 78.0f;
                default -> 95.0f;
            };
            case SOUL_TRANSFORMATION -> switch (subTier) {
                case 0 -> 125.0f;
                case 1 -> 160.0f;
                default -> 200.0f;
            };
            case ASCENSION -> 350.0f;
        };
    }

    public static float modifyOutgoingDamage(ServerPlayerEntity attacker, LivingEntity target, DamageSource source, float amount) {
        PlayerCultivationState state = CultivationManager.get(attacker);
        int sub = subTierIndex(state);

        float mult = switch (state.realm) {
            case MORTAL -> 1.0f;
            case QI_CONDENSATION -> 1.5f + sub * 0.5f;
            case FOUNDATION_ESTABLISHMENT -> 3.5f + sub * 1.0f;
            case CORE_FORMATION -> 7.5f + sub * 2.0f;
            case NASCENT_SOUL -> 15.0f + sub * 3.5f;
            case SOUL_TRANSFORMATION -> 28.0f + sub * 6.0f;
            case ASCENSION -> 50.0f;
        };

        float scaled = amount * mult * state.innateBody.combatPowerMultiplier;

        // Bare-hand floor so fists match the intended realm DPS curve
        if (attacker.getMainHandStack().isEmpty()) {
            float floor = bareHandFloorDamage(state.realm, sub) * state.innateBody.combatPowerMultiplier;
            scaled = Math.max(scaled, floor);
        }

        return scaled;
    }

    public static boolean isPlayer(Entity entity) {
        return entity instanceof PlayerEntity;
    }
}
