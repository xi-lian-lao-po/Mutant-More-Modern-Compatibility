package com.hp.mutantmorecompat.mixin;

import com.hp.mutantmorecompat.WorldEvents;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
    @Inject(method="getVoicePitch()F",at=@At("RETURN"),cancellable=true)
    private void mmc$pitch(CallbackInfoReturnable<Float> cir) {
        float progress=WorldEvents.progress((LivingEntity)(Object)this);
        if(progress>=0) cir.setReturnValue(cir.getReturnValue()/(1+progress));
    }

    @Inject(method="getSoundVolume()F",at=@At("RETURN"),cancellable=true)
    private void mmc$volume(CallbackInfoReturnable<Float> cir) {
        if(WorldEvents.progress((LivingEntity)(Object)this)>=0) cir.setReturnValue(cir.getReturnValue() * 2.0F);
    }
}
