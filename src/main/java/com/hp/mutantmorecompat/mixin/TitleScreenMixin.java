package com.hp.mutantmorecompat.mixin;

import com.hp.mutantmorecompat.TitleView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.renderer.CubeMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(GuiRenderer.class)
abstract class TitleScreenMixin {
    // 沿用原版全景的旋转、淡入和遮罩，只在标题画面更换立方体贴图。
    @Redirect(method="render(Lcom/mojang/blaze3d/buffers/GpuBufferSlice;)V",
            at=@At(value="INVOKE",target="Lnet/minecraft/client/renderer/CubeMap;render(FF)V"))
    private void mmc$panorama(CubeMap vanilla,float pitch,float spin) {
        if(!(Minecraft.getInstance().screen instanceof TitleScreen) || !TitleView.draw(pitch,spin))
            vanilla.render(pitch,spin);
    }
}
