package com.hp.mutantmorecompat.mixin;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.client.gui.Gui;
import net.minecraft.resources.Identifier;
import com.hp.mutantmorecompat.ClientViews;
import net.minecraft.client.renderer.RenderPipelines;

@Mixin(Gui.class)
abstract class GuiMixin {
    @Inject(method="extractHeart(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Gui$HeartType;IIZZZ)V",at=@At("HEAD"),cancellable=true)
    private void mmc$heart(GuiGraphicsExtractor g,Gui.HeartType type,int x,int y,boolean hardcore,boolean flash,boolean half,CallbackInfo ci) {
        if(type==Gui.HeartType.CONTAINER || type==Gui.HeartType.ABSORBING || !ClientViews.hotHearts())return;
        g.blit(RenderPipelines.GUI_TEXTURED,Identifier.fromNamespaceAndPath("mutantmore","textures/gui/heat_hearts.png"),
                x,y,(flash?18:0)+(half?9:0),hardcore?9:0,9,9,36,18);
        ci.cancel();
    }
}
