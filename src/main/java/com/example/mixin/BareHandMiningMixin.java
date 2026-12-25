package com.example.mixin;

import com.example.cultivation.BareHandMining;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerEntity.class)
public abstract class BareHandMiningMixin {

    @Inject(method = "getBlockBreakingSpeed", at = @At("RETURN"), cancellable = true)
    private void wuxia$scaleBareHandSpeed(BlockState state, CallbackInfoReturnable<Float> cir) {
        PlayerEntity self = (PlayerEntity) (Object) this;
        float scaled = BareHandMining.modifyBreakingSpeed(self, state, cir.getReturnValue());
        if (scaled != cir.getReturnValue()) {
            cir.setReturnValue(scaled);
        }
    }

    @Inject(method = "canHarvest", at = @At("RETURN"), cancellable = true)
    private void wuxia$allowBareHandOreHarvest(BlockState state, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValue()) return;
        PlayerEntity self = (PlayerEntity) (Object) this;
        if (BareHandMining.canHarvestBareHand(self, state)) {
            cir.setReturnValue(true);
        }
    }
}
