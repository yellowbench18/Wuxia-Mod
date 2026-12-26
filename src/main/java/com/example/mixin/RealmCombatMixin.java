package com.example.mixin;

import com.example.cultivation.RealmCombatScaling;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class RealmCombatMixin {

    @Inject(method = "damage", at = @At("HEAD"), cancellable = true)
    private void wuxia$blockImmuneRealmDamage(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self instanceof ServerPlayerEntity player && !player.getWorld().isClient) {
            if (!RealmCombatScaling.canDamagePlayer(player, source)) {
                cir.setReturnValue(false);
            }
        }
    }

    @ModifyVariable(method = "damage", at = @At("HEAD"), argsOnly = true)
    private float wuxia$scaleRealmDamage(float amount, DamageSource source) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self.getWorld().isClient) return amount;

        float modified = amount;

        if (source.getAttacker() instanceof ServerPlayerEntity attacker) {
            modified = RealmCombatScaling.modifyOutgoingDamage(attacker, self, source, modified);
        }

        if (self instanceof ServerPlayerEntity victim) {
            modified = RealmCombatScaling.modifyIncomingDamage(victim, source, modified);
        }

        return modified;
    }
}
