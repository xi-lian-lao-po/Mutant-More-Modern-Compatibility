package com.hp.mutantmorecompat.mixin;

import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.client.gui.Gui;
import net.minecraft.resources.ResourceLocation;
import com.hp.mutantmorecompat.ClientViews;
import com.mojang.blaze3d.systems.RenderSystem;

@Mixin(Gui.class)
abstract class GuiMixin {
    @Inject(method="renderHeart",at=@At("HEAD"),cancellable=true)
    private void mmc$heart(GuiGraphics g,Gui.HeartType type,int x,int y,boolean hardcore,boolean flash,boolean half,CallbackInfo ci) {
        if(type==Gui.HeartType.CONTAINER || type==Gui.HeartType.ABSORBING || !ClientViews.hotHearts())return;
        RenderSystem.enableBlend();
        g.blit(ResourceLocation.fromNamespaceAndPath("mutantmore","textures/gui/heat_hearts.png"),
                x,y,(flash?18:0)+(half?9:0),hardcore?9:0,9,9,36,18);
        RenderSystem.disableBlend();
        ci.cancel();
    }
}
