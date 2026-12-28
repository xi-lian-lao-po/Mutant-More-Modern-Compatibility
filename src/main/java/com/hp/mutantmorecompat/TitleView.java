package com.hp.mutantmorecompat;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.CubeMap;
import net.minecraft.client.renderer.texture.CubeMapTexture;
import net.minecraft.server.packs.resources.*;
import net.minecraft.util.profiling.ProfilerFiller;

public final class TitleView extends SimplePreparableReloadListener<Boolean> {
    private static final String BASE="textures/gui/title/panorama";
    private static CubeMap renderer;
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
        failed=false;
        var manager=Minecraft.getInstance().getTextureManager();
        var key=Content.id(BASE);
        if(renderer!=null) {
            renderer.close();
            renderer=null;
            manager.release(key);
        }
        if(!ready)return;
        try {
            var texture=new CubeMapTexture(key) {
                @Override public net.minecraft.client.renderer.texture.TextureContents loadContents(ResourceManager source) throws java.io.IOException {
                    try {return super.loadContents(source);}
                    catch(java.io.IOException | RuntimeException e) {
                        // 资源包切换时，旧纹理可能先于本监听器重新加载。
                        return new CubeMapTexture(net.minecraft.resources.Identifier.withDefaultNamespace(
                                "textures/gui/title/background/panorama")).loadContents(source);
                    }
                }
            };
            texture.apply(texture.loadContents(resources));
            manager.register(key,texture);
            renderer=new CubeMap(key);
        } catch(java.io.IOException | RuntimeException ex) {
            com.mojang.logging.LogUtils.getLogger().warn("Unable to load the custom panorama",ex);
        }
    }
    private static boolean failed;
    public static boolean draw(float pitch,float spin) {
        if(renderer==null || failed || !Configs.miscView.b("custom_panorama"))return false;
        try {
            renderer.render(pitch,spin);
            return true;
        } catch(RuntimeException ex) {
            failed=true;
            com.mojang.logging.LogUtils.getLogger().warn("Unable to render the custom panorama",ex);
            return false;
        }
    }
}
