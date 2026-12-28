package com.hp.mutantmorecompat.mixin;

import com.hp.mutantmorecompat.WorldEvents;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.*;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;

@Mixin(LivingEntityRenderer.class)
abstract class LivingEntityRendererMixin {
    @Inject(method="getOverlayCoords",at=@At("HEAD"),cancellable=true)
    private static void mmc$overlay(LivingEntity entity,float flash,CallbackInfoReturnable<Integer> ci) {
        if(entity.deathTime>0 && WorldEvents.mutant(entity))
            ci.setReturnValue(OverlayTexture.pack(OverlayTexture.u(flash),OverlayTexture.v(entity.hurtTime>0)));
    }
}
