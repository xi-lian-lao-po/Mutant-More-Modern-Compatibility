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
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.context.ContextKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

final class MutationLayer<S extends LivingEntityRenderState,M extends EntityModel<? super S>> extends RenderLayer<S,M> {
    private static final Set<Shot> clouds=Collections.newSetFromMap(new WeakHashMap<>());
    private static final Map<LivingEntity,Shot> targets=new IdentityHashMap<>();
    private MutationLayer(LivingEntityRenderer<?,S,M> owner) {super(owner);}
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
            if(renderer instanceof LivingEntityRenderer<?,?,?> living && seen.add(renderer))add(living);
        }
        for(var skin:event.getSkins()) {
            var renderer=event.getPlayerRenderer(skin);
            if(renderer!=null && seen.add(renderer))add(renderer);
        }
    }
    private static <S extends LivingEntityRenderState,M extends EntityModel<? super S>> void add(LivingEntityRenderer<?,S,M> renderer) {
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
    private static final ContextKey<Integer> MUTATION=new ContextKey<>(Content.id("mutation_overlay"));
    static void extract(LivingEntity entity,LivingEntityRenderState state) {
        Shot source=cloud(entity);
        float progress=source==null?-1:WorldEvents.progress(entity);
        state.setRenderData(MUTATION,progress<0?null:(Math.round(255*(1-progress/1.25f))<<24)|tint(source));
    }
    @Override public void submit(PoseStack p,SubmitNodeCollector buffers,int light,S state,float yaw,float pitch) {
        var color=state.getRenderData(MUTATION);
        if(color!=null)buffers.submitModel(getParentModel(),state,p,
                RenderTypes.entityTranslucent(Content.id("textures/entities/mutating_overlay.png")),
                light,OverlayTexture.NO_OVERLAY,color,null,0,null);
    }
    record Rays(float f,float t,float partial,float width,float height,int color) {}
    static Rays extractRays(Shot s,float partial) {
        if((s.variant()&8)!=0 || s.cloudProgress()==0)return null;
        var e=s.locked();
        return e==null?null:new Rays(s.cloudProgress(),s.tickCount+partial,partial,e.getBbWidth(),e.getBbHeight(),tint(s));
    }
    static void rays(Rays rays,PoseStack poses,SubmitNodeCollector buffers) {
        if(rays==null)return;
        buffers.submitCustomGeometry(poses,RenderTypes.dragonRays(),(base,v)->{
            var p=new PoseStack();
            p.last().set(base);
            float f=rays.f,t=rays.t,partial=rays.partial;
            var rand=RandomSource.create(432L);
            p.translate(0,rays.height/2,0);
            int color=rays.color;
            for(int i=0;i<f*30-5;i++) {
                p.pushPose();
                p.mulPose(Axis.XP.rotationDegrees(rand.nextFloat()*360));
                p.mulPose(Axis.YP.rotationDegrees(rand.nextFloat()*360));
                p.mulPose(Axis.ZP.rotationDegrees(rand.nextFloat()*360));
                p.mulPose(Axis.YP.rotationDegrees(rand.nextFloat()*360+(f+partial)*1.8f));
                var pose=p.last();
                float length=Math.max(rays.width,rays.height)*f*2.5f+Mth.sin((t+rand.nextInt(200))/3);
                // 两次叠加同一束三角光锥，中心全白，外缘透明。
                for(int pass=0;pass<2;pass++) {
                    v.addVertex(pose,0,0,0).setColor(-1);
                    v.addVertex(pose,-length/8,length*(1+Mth.sin((t-10)/5)*.1f),0).setColor(color);
                    v.addVertex(pose,length/8,length*(1+Mth.sin(t/5)*.1f),0).setColor(color);
                }
                p.popPose();
            }
        });
    }
}
