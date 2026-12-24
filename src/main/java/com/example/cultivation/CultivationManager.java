package com.example.cultivation;
import com.example.WuxiaCultivation;
import com.example.network.CultivationSyncPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.attribute.*;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.*;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

public final class CultivationManager {
    private static final Identifier H_ID = Identifier.of(WuxiaCultivation.MOD_ID, "realm_health");
    private static final Identifier A_ID = Identifier.of(WuxiaCultivation.MOD_ID, "realm_attack");
    private static final Identifier S_ID = Identifier.of(WuxiaCultivation.MOD_ID, "realm_speed");
    private CultivationManager() {}

    private static CultivationSavedData data(ServerPlayerEntity p) {
        return CultivationSavedData.getServerState(p.getServer());
    }

    public static PlayerCultivationState get(ServerPlayerEntity p) {
        return data(p).players.computeIfAbsent(p.getUuid(), k -> new PlayerCultivationState());
    }

    public static void markDirty(ServerPlayerEntity p) {
        data(p).markDirty();
    }

    public static void sync(ServerPlayerEntity p) {
        PlayerCultivationState s = get(p);
        ServerPlayNetworking.send(p, new CultivationSyncPayload(
                s.realm.ordinal(), s.qi, s.realm.maxQi, s.progress, s.realm.requiredProgress));
    }

    public static void sendRealmInfo(ServerPlayerEntity p, boolean headerBreakthrough) {
        PlayerCultivationState s = get(p);
        CultivationRealm r = s.realm;
        if (headerBreakthrough) {
            p.sendMessage(Text.literal("=== Breakthrough! Entered " + r.title + " ===").formatted(Formatting.GOLD, Formatting.BOLD), false);
        } else {
            p.sendMessage(Text.literal("=== Cultivation Status: " + r.title + " ===").formatted(Formatting.AQUA, Formatting.BOLD), false);
        }
        p.sendMessage(Text.literal("• Perks: ").formatted(Formatting.GRAY)
                .append(Text.literal(r.abilitySummary).formatted(Formatting.WHITE)), false);
        p.sendMessage(Text.literal("• Qi Palm Strike [R]: ").formatted(Formatting.GRAY)
                .append(Text.literal(String.format("%.1f Dmg | %.0f Qi Cost", r.palmDamage(), r.palmCost())).formatted(Formatting.YELLOW)), false);
        p.sendMessage(Text.literal("• Controls: ").formatted(Formatting.GRAY)
                .append(Text.literal("[Sneak] Meditate | [V] Breakthrough | [G] or /wuxia View Abilities").formatted(Formatting.GREEN)), false);
    }

    public static void tickMeditation(ServerPlayerEntity p) {
        PlayerCultivationState s = get(p);
        if (s.palmCooldownTicks > 0) s.palmCooldownTicks--;

        if (p.isSneaking() && p.isAlive()) {
            float prevQi = s.qi;
            int prevProg = s.progress;

            s.qi = Math.min(s.realm.maxQi, s.qi + 1.25f + s.realm.ordinal() * 0.6f);
            if (s.progress < s.realm.requiredProgress) {
                s.progress = Math.min(s.realm.requiredProgress, s.progress + 2);
            }

            boolean justReachedPeak = (prevProg < s.realm.requiredProgress && s.progress >= s.realm.requiredProgress);
            if (justReachedPeak || (p.age % 5 == 0 && (s.qi != prevQi || s.progress != prevProg))) {
                markDirty(p);
                sync(p);
                if (justReachedPeak && s.realm.next() != s.realm) {
                    p.sendMessage(Text.literal("Cultivation peak reached! Press [V] to attempt Breakthrough.").formatted(Formatting.GOLD), true);
                }
            }
        }
    }

    public static void attemptBreakthrough(ServerPlayerEntity p) {
        PlayerCultivationState s = get(p);
        if (s.realm.next() == s.realm) {
            p.sendMessage(Text.literal("Already at peak realm.").formatted(Formatting.YELLOW), true);
            return;
        }
        if (s.progress < s.realm.requiredProgress) {
            p.sendMessage(Text.literal("Incomplete: " + s.progress + "/" + s.realm.requiredProgress).formatted(Formatting.RED), true);
            return;
        }
        s.realm = s.realm.next();
        s.progress = 0;
        s.qi = s.realm.maxQi;
        markDirty(p);
        applyRealmAttributes(p, s.realm);
        sync(p);
        sendRealmInfo(p, true);
    }

    public static void performQiPalmStrike(ServerPlayerEntity p) {
        PlayerCultivationState s = get(p);
        float cost = s.realm.palmCost();
        if (s.palmCooldownTicks > 0) {
            p.sendMessage(Text.literal("Qi Palm Strike cooling down.").formatted(Formatting.GRAY), true);
            return;
        }
        if (s.qi < cost) {
            p.sendMessage(Text.literal("Not enough Qi (" + (int) cost + " needed).").formatted(Formatting.RED), true);
            return;
        }
        s.qi -= cost;
        s.palmCooldownTicks = 20;
        markDirty(p);
        sync(p);

        var look = p.getRotationVec(1.0f);
        var box = p.getBoundingBox().stretch(look.multiply(5.0)).expand(1.2);
        float dmg = s.realm.palmDamage();
        var src = p.getDamageSources().playerAttack(p);
        for (var t : p.getWorld().getOtherEntities(p, box, e -> e.isAlive() && e.isAttackable())) {
            t.damage(src, dmg);
            t.addVelocity(look.x * 1.4, 0.35, look.z * 1.4);
            t.velocityModified = true;
        }
        p.getWorld().playSound(null, p.getBlockPos(), SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.PLAYERS, 1.0f, 0.8f);
        p.sendMessage(Text.literal("Qi Palm Strike! (" + (int) dmg + " dmg)").formatted(Formatting.AQUA), true);
    }

    public static void applyRealmAttributes(ServerPlayerEntity p, CultivationRealm r) {
        setMod(p, EntityAttributes.GENERIC_MAX_HEALTH, H_ID, r.bonusHealth);
        setMod(p, EntityAttributes.GENERIC_ATTACK_DAMAGE, A_ID, r.bonusAttack);
        setMod(p, EntityAttributes.GENERIC_MOVEMENT_SPEED, S_ID, r.bonusSpeed);
        if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
    }

    private static void setMod(ServerPlayerEntity p, RegistryEntry<EntityAttribute> a, Identifier id, double v) {
        EntityAttributeInstance inst = p.getAttributeInstance(a);
        if (inst == null) return;
        inst.removeModifier(id);
        if (v != 0.0) {
            inst.addPersistentModifier(new EntityAttributeModifier(id, v, EntityAttributeModifier.Operation.ADD_VALUE));
        }
    }
}
