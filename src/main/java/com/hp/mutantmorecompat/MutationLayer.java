package com.hp.mutantmorecompat;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.*;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

final class MutationLayer<T extends LivingEntity,M extends EntityModel<T>> extends RenderLayer<T,M> {
    private static final Set<Shot> clouds=Collections.newSetFromMap(new WeakHashMap<>());
    private static final Map<LivingEntity,Shot> targets=new IdentityHashMap<>();
    private MutationLayer(LivingEntityRenderer<T,M> owner) {super(owner);}
    static void attach(Shot cloud) {clouds.add(cloud);}
    static void refresh(net.minecraft.client.multiplayer.ClientLevel level) {
        targets.clear();
        clouds.removeIf(s->s.isRemoved() || s.level()!=level);
        if(level==null)return;
        var mc=net.minecraft.client.Minecraft.getInstance();
        for(Shot cloud:clouds) {
            if(!(cloud.locked() instanceof LivingEntity victim))continue;
            if((cloud.variant()&8)==0)targets.put(victim,cloud);
            if(mc.player!=null && !mc.isPaused())ClientParticles.cloud(level,mc.player,cloud,victim);
        }
    }
    static Shot cloud(LivingEntity e) {return targets.get(e);}
    static void install(EntityRenderersEvent.AddLayers event) {
        Set<Object> seen=Collections.newSetFromMap(new IdentityHashMap<>());
        for(var type:event.getEntityTypes()) {
            Object renderer=event.getRenderer(type);
            if(renderer instanceof LivingEntityRenderer<?,?> living && seen.add(renderer))add(living);
        }
    }
    private static <T extends LivingEntity,M extends EntityModel<T>> void add(LivingEntityRenderer<T,M> renderer) {
        renderer.addLayer(new MutationLayer<>(renderer));
    }
    static int tint(Shot s) {
        if(s==null)return 0xff91fc;
        int end=switch(s.variant()&3) {
            case 1 -> 0x5c2776;
            case 2 -> 0x4851cf;
            case 3 -> 0xff4141;
            default -> 0xff91fc;
        };
        float progress=Math.min(1,s.cloudProgress()*2),gain=(s.variant()&4)==0?.5f:1;
        int rgb=0;
        for(int i=0;i<24;i+=8)rgb|=Math.round(gain*Mth.lerp(progress,(float)(0xff91fc>>i&255),end>>i&255))<<i;
        return rgb;
    }
    @Override public void render(PoseStack p,MultiBufferSource buffers,int light,T e,float walk,float stride,float dt,float age,float yaw,float pitch) {
        Shot s=cloud(e);
        if(s==null)return;
        float progress=WorldEvents.progress(e);
        if(progress<0)return;
        int color=(Math.round(255*(1-progress/1.25f))<<24)|tint(s);
        getParentModel().renderToBuffer(p,buffers.getBuffer(RenderType.entityTranslucent(Content.id("textures/entities/mutating_overlay.png"))),
                light,OverlayTexture.NO_OVERLAY,color);
    }
    static void rays(Shot s,PoseStack p,MultiBufferSource buffers,float partial) {
        if((s.variant()&8)!=0 || s.cloudProgress()==0)return;
        var e=s.locked();
        if(e==null)return;
        float f=s.cloudProgress(),t=s.tickCount+partial;
        var rand=RandomSource.create(432L);
        var v=buffers.getBuffer(RenderType.dragonRays());
        p.translate(0,e.getBbHeight()/2,0);
        int color=tint(s);
        for(int i=0;i<f*30-5;i++) {
            p.pushPose();
            p.mulPose(Axis.XP.rotationDegrees(rand.nextFloat()*360));
            p.mulPose(Axis.YP.rotationDegrees(rand.nextFloat()*360));
            p.mulPose(Axis.ZP.rotationDegrees(rand.nextFloat()*360));
            p.mulPose(Axis.YP.rotationDegrees(rand.nextFloat()*360+(f+partial)*1.8f));
            var pose=p.last();
            float length=Math.max(e.getBbWidth(),e.getBbHeight())*f*2.5f+Mth.sin((t+rand.nextInt(200))/3);
            // 两次叠加同一束三角光锥，中心全白，外缘透明。
            for(int pass=0;pass<2;pass++) {
                v.addVertex(pose,0,0,0).setColor(-1);
                v.addVertex(pose,-length/8,length*(1+Mth.sin((t-10)/5)*.1f),0).setColor(color);
                v.addVertex(pose,length/8,length*(1+Mth.sin(t/5)*.1f),0).setColor(color);
            }
            p.popPose();
        }
    }
}
