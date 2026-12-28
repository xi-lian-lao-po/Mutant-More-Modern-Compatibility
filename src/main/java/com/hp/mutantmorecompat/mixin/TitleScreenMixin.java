package com.hp.mutantmorecompat.mixin;

import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.Shadow;
import net.minecraft.client.gui.screens.TitleScreen;
import com.hp.mutantmorecompat.TitleView;

@Mixin(TitleScreen.class)
abstract class TitleScreenMixin {
    @Shadow private float panoramaFade;
    @Inject(method="renderPanorama",at=@At("HEAD"),cancellable=true)
    private void mmc$panorama(GuiGraphics gui,float delta,CallbackInfo ci) {
        if(TitleView.draw(gui,panoramaFade,delta))ci.cancel();
    }
}
