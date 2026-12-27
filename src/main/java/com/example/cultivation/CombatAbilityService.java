package com.example.cultivation;

import com.example.config.WuxiaConfig;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.Vec3d;

public final class CombatAbilityService {
    private CombatAbilityService() {}

    public static void performQiPalmStrike(ServerPlayerEntity p) {
        PlayerCultivationState s = CultivationManager.get(p);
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
        s.palmCooldownTicks = WuxiaConfig.get().palmCooldownTicks;
        CultivationManager.markDirty(p);
        CultivationManager.sync(p);

        var look = p.getRotationVec(1.0f);
        var box = p.getBoundingBox().stretch(look.multiply(5.0)).expand(1.2);
        float dmg = s.realm.palmDamage() * s.innateBody.combatPowerMultiplier * (1.0f + (s.minorStage - 1) * 0.03f);
        var src = p.getDamageSources().playerAttack(p);
        for (var t : p.getWorld().getOtherEntities(p, box, e -> e.isAlive() && e.isAttackable())) {
            t.damage(src, dmg);
            t.addVelocity(look.x * 1.4, 0.35, look.z * 1.4);
            t.velocityModified = true;
        }
        p.getWorld().playSound(null, p.getBlockPos(), SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.PLAYERS, 1.0f, 0.8f);
        p.sendMessage(Text.literal("Qi Palm Strike! (" + (int) dmg + " dmg)").formatted(Formatting.AQUA), true);
    }

    public static void attemptQinggongJump(ServerPlayerEntity player) {
        PlayerCultivationState s = CultivationManager.get(player);
        if (player.isOnGround() || player.getAbilities().flying) {
            s.airJumpUsed = false;
            return;
        }
        if (s.realm.ordinal() < CultivationRealm.QI_CONDENSATION.ordinal()) {
            return;
        }
        if (s.airJumpUsed) {
            return;
        }
        float cost = 15f;
        if (s.qi < cost) {
            player.sendMessage(Text.literal("Not enough Qi for Qinggong jump.").formatted(Formatting.RED), true);
            return;
        }

        s.qi -= cost;
        s.airJumpUsed = true;
        player.fallDistance = 0f;

        Vec3d vel = player.getVelocity();
        player.setVelocity(vel.x, 0.72, vel.z);
        player.velocityModified = true;

        player.getWorld().playSound(
                null, player.getBlockPos(), SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.PLAYERS, 0.7f, 1.4f);
        CultivationManager.markDirty(player);
        CultivationManager.sync(player);
    }
}
