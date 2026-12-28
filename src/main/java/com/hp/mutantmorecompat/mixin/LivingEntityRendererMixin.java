package com.hp.mutantmorecompat.mixin;

import com.hp.mutantmorecompat.ClientViews;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.*;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;

@Mixin(LivingEntityRenderer.class)
abstract class LivingEntityRendererMixin {
    @Inject(method="getOverlayCoords(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)I",at=@At("HEAD"),cancellable=true)
    private static void mmc$overlay(LivingEntityRenderState state,float flash,CallbackInfoReturnable<Integer> ci) {
        Boolean hurt=state.getRenderData(ClientViews.DYING);
        if(hurt!=null)
            ci.setReturnValue(OverlayTexture.pack(OverlayTexture.u(flash),OverlayTexture.v(hurt)));
    }
}
