package com.hp.mutantmorecompat;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.CubeMap;
import net.minecraft.client.renderer.PanoramaRenderer;
import net.minecraft.server.packs.resources.*;
import net.minecraft.util.profiling.ProfilerFiller;

public final class TitleView extends SimplePreparableReloadListener<Boolean> {
    private static final String BASE="textures/gui/title/panorama";
    private static PanoramaRenderer renderer;
    @Override protected Boolean prepare(ResourceManager resources,ProfilerFiller profiler) {
        int width=0;
        for(int i=0;i<6;i++) {
            try(var stream=resources.open(Content.id(BASE+"_"+i+".png"));var face=NativeImage.read(stream)) {
                if(face.getWidth()!=face.getHeight() || i>0 && face.getWidth()!=width)return false;
                width=face.getWidth();
            } catch(java.io.IOException | RuntimeException ex) {
                return false;
            }
        }
        return width>0;
    }
    @Override protected void apply(Boolean ready,ResourceManager resources,ProfilerFiller profiler) {
        renderer=ready?new PanoramaRenderer(new CubeMap(Content.id(BASE))):null;
    }
    public static boolean draw(GuiGraphics g,float fade,float dt) {
        if(renderer==null || !Configs.miscView.b("custom_panorama"))return false;
        try {
            renderer.render(g,g.guiWidth(),g.guiHeight(),fade,dt);
            return true;
        } catch(RuntimeException ex) {
            renderer=null;
            com.mojang.logging.LogUtils.getLogger().warn("Unable to render the custom panorama",ex);
            return false;
        }
    }
}
