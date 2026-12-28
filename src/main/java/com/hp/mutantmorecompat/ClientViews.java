package com.hp.mutantmorecompat;

import java.util.List;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.DyeColor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.client.particle.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.common.NeoForge;
import static com.hp.mutantmorecompat.Content.*;

public final class ClientViews {
    private record Tremor(Shake wave,long start) {}
    private static final java.util.List<Tremor> tremors=new java.util.ArrayList<>();
    static void shake(Shake msg) {
        var level=Minecraft.getInstance().level;
        if(level!=null) tremors.add(new Tremor(msg,level.getGameTime()));
    }
    private static float temperature,previousHeat,displayHeat;
    static void heat(double amount) { temperature=(float)Math.clamp(amount,0,1)*20; }
    private static float rageVisibility;
    public static boolean hotHearts() {return displayHeat>=20 && Configs.heatView.b("show_heat_hearts");}
    private static void overlay(RenderGuiLayerEvent.Post event) {
        if(!event.getName().equals(VanillaGuiLayers.CAMERA_OVERLAYS))return;
        var mc=Minecraft.getInstance();
        if(mc.player==null || mc.options.hideGui)return;
        float partial=event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float strength=(previousHeat+(displayHeat-previousHeat)*partial)/20;
        var rage=mc.player.getEffect(RAGE);
        boolean angry=rage!=null && mc.player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).is(item("hog_helm"))
                && rage.getAmplifier()>=Configs.hogGear.i("helmet_max_rage_level");
        rageVisibility=net.minecraft.util.Mth.lerp(partial*.1f,rageVisibility,angry?1:0);
        var g=event.getGuiGraphics();
        RenderSystem.enableBlend();
        try {
            var cfg=Configs.heatView;
            if(strength>0) {
                g.setColor(1,1,1,strength);
                if(cfg.b("show_pure_orange_heat_overlay"))cover(g,"pure_orange_heat_overlay");
                if(cfg.b("show_static_flame_heat_overlay"))cover(g,"heat_outline_0");
                if(cfg.b("show_animated_flame_heat_overlay"))cover(g,mc.player.tickCount%10>5?"heat_outline_0":"heat_outline_1");
                if(cfg.b("show_orange_edges_heat_overlay"))cover(g,"orange_edges_heat_overlay");
                if(cfg.b("show_ash_heat_overlay"))cover(g,"ash_heat_overlay");
            }
            if(rageVisibility>.001f && Configs.hogGearView.b("helmet_show_fully_enraged_screen_overlay")) {
                g.setColor(1,1,1,rageVisibility);
                cover(g,"rage_overlay");
            }
        } finally {
            g.setColor(1,1,1,1);
            RenderSystem.disableBlend();
        }
    }
    private static void cover(net.minecraft.client.gui.GuiGraphics g,String name) {
        g.blit(id("textures/gui/"+name+".png"),0,0,g.guiWidth(),g.guiHeight(),0,0,1,1,1,1);
    }
    private static void bar(CustomizeGuiOverlayEvent.BossEventProgress e) {
        var boss=e.getBossEvent();
        if(!(boss.getName().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents text)
                || !text.getKey().startsWith("entity.mutantmore.")) return;
        var cfg=Configs.view(text.getKey().substring("entity.mutantmore.".length()));
        if(cfg!=null && !BARS.get() && !Configs.generalView.b("show_health_bars_on") && !cfg.b("show_health_bar")) {
            e.setCanceled(true);
            e.setIncrement(0);
            return;
        }
        var g=e.getGuiGraphics();
        int x=e.getX(), y=e.getY()-1;
        g.blit(id("textures/gui/mutant_boss_bar_background.png"),x,y,0,0,182,11,182,11);
        int pixels=Math.clamp((int)(182*boss.getProgress()),0,182);
        if(pixels>0) g.blit(id("textures/gui/mutant_boss_bar_progress.png"),x,y,0,0,pixels,11,182,11);
        g.drawCenteredString(Minecraft.getInstance().font,boss.getName(),x+91,y-8,0xffffff);
        e.setIncrement(19);
        e.setCanceled(true);
    }
    private static volatile net.minecraft.sounds.Music combatTrack;
    private static int nextMusicCheck;
    private static final net.minecraft.tags.TagKey<net.minecraft.sounds.SoundEvent> PRIORITY=net.minecraft.tags.TagKey.create(
            net.minecraft.core.registries.Registries.SOUND_EVENT,id("overrides_battle_music"));
    private static final net.minecraft.tags.TagKey<net.minecraft.sounds.SoundEvent> KEEP=net.minecraft.tags.TagKey.create(
            net.minecraft.core.registries.Registries.SOUND_EVENT,id("battle_music_cant_override"));
    private static void volume(net.neoforged.neoforge.client.event.sound.SoundEvent.SoundSourceEvent event) {
        var music=event.getSound();
        var track=combatTrack;
        if(track==null || music.getSource()!=net.minecraft.sounds.SoundSource.MUSIC
                || !music.getLocation().equals(track.getEvent().value().getLocation())) return;
        float volume=Minecraft.getInstance().options.getSoundSourceVolume(music.getSource())*Configs.miscView.f("battle_music_volume");
        event.getChannel().setVolume(Math.clamp(volume,0f,1f));
    }
    private static void music(SelectMusicEvent event) {
        var mc=Minecraft.getInstance();
        if(mc.level==null || mc.player==null || Configs.generalView.b("play_battle_music_off") || Configs.miscView.d("battle_music_volume")==0) {combatTrack=null;nextMusicCheck=0;return;}
        if(event.getMusic()==null || event.getMusic().getEvent().is(PRIORITY) || event.getMusic().getEvent().is(KEEP)) return;
        var previous=combatTrack;
        if(mc.player.tickCount>=nextMusicCheck || nextMusicCheck-mc.player.tickCount>20) {
            nextMusicCheck=mc.player.tickCount+20;
            var nearest=mc.level.getEntitiesOfClass(Mutant.class,mc.player.getBoundingBox().inflate(40),
                    m->m.isAlive() && m.inCombat() && Configs.view(m.kind())!=null && Configs.view(m.kind()).b("play_battle_music")).stream().min(java.util.Comparator.comparingDouble(mc.player::distanceToSqr));
            combatTrack=nearest.map(m->switch(m.kind()) {
                case "mutant_shulker","mutant_frozen_zombie" -> "forces_unknown";
                case "mutant_blaze","mutant_husk" -> "aegis";
                default -> "adrenaline_rush";
            }).flatMap(name->net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.getHolder(id("music."+name)))
                    .map(holder->new net.minecraft.sounds.Music(holder,0,0,true)).orElse(null);
        }
        if(combatTrack!=null) event.setMusic(combatTrack);
        else if(previous!=null && event.getPlayingMusic()!=null &&
                event.getPlayingMusic().getLocation().equals(previous.getEvent().value().getLocation())) event.setMusic(null);
    }
    static void register(IEventBus bus) {
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.EntityJoinLevelEvent e)->{
            if(e.getLevel().isClientSide) {
                EntityAudio.attach(e.getEntity());
                if(e.getEntity() instanceof Shot shot && shot.kind.equals("mutation_cloud"))MutationLayer.attach(shot);
            }
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e)->{
            var mc=Minecraft.getInstance();
            MutationLayer.refresh(mc.level);
            EquipmentViews.trackHands(mc);
            EntityAudio.update(mc);
            if(mc.player==null || !mc.player.isAlive()) {
                temperature=rageVisibility=0;
                previousHeat=displayHeat=0;
            } else if(!mc.isPaused()) {
                previousHeat=displayHeat;
                displayHeat=temperature;
                tremors.removeIf(t->mc.level.getGameTime()-t.start>=t.wave.ticks());
            }
            if(mc.screen!=null || mc.player==null || !mc.player.isUsingItem() || !mc.options.keyAttack.isDown()) return;
            var use=mc.player.getUseItem();
            if((use.is(item("mutant_jungle_zombie_arm")) || mc.player.isBlocking() && use.is(item("mutant_shulker_shield")))
                    && mc.player.getTicksUsingItem()%3==1) UseAttack.send();
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.InputEvent.InteractionKeyMappingTriggered e)->{
            var player=Minecraft.getInstance().player;
            if(e.isAttack() && player!=null && !player.isUsingItem() && player.getMainHandItem().is(item("leafblower"))) {
                e.setCanceled(true);
                e.setSwingHand(false);
                UseAttack.send();
            }
        });
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e)->{Mutations.clearDisplay(); MutationLayer.refresh(null);EntityAudio.clear(); tremors.clear();});
        NeoForge.EVENT_BUS.addListener(ClientViews::music);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.sound.PlayStreamingSourceEvent e)->volume(e));
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.sound.PlaySoundSourceEvent e)->volume(e));
        NeoForge.EVENT_BUS.addListener(ClientViews::overlay);
        NeoForge.EVENT_BUS.addListener(ClientViews::bar);
        bus.addListener((EntityRenderersEvent.AddLayers event)->MutationLayer.install(event));
        bus.addListener((RegisterClientReloadListenersEvent event)->event.registerReloadListener(new TitleView()));
        EquipmentViews.register(bus);
        bus.addListener((RegisterMenuScreensEvent event)->{
            event.register(CHECKER.get(),PetScreens.Checker::new);
            event.register(COMPANION.get(),PetScreens.Follower::new);
        });
        NeoForge.EVENT_BUS.addListener((ViewportEvent.ComputeCameraAngles e)->{
            var camera=e.getCamera().getEntity();
            if(camera==null || tremors.isEmpty() || Minecraft.getInstance().isPaused()) return;
            double t=camera.tickCount+e.getPartialTick(), amount=0;
            for(var source:tremors) {
                var wave=source.wave;
                double age=camera.level().getGameTime()-source.start+e.getPartialTick();
                if(age>=0 && age<wave.ticks() && camera.distanceToSqr(wave.center().getCenter())<=(double)wave.range()*wave.range())
                    amount+=wave.strength()*(1-age/wave.ticks());
            }
            double a=25*amount*Configs.miscView.d("screen_shake_amount");
            e.setPitch(e.getPitch()+(float)(Math.cos(t*3+2)*a));
            e.setYaw(e.getYaw()+(float)(Math.cos(t*5+9)*a));
            e.setRoll(e.getRoll()+(float)(Math.cos(t*4)*a));
        });
        bus.addListener((EntityRenderersEvent.RegisterRenderers e)->{
            MOBS.forEach((name,type)->e.registerEntityRenderer(type.get(),ctx->new View(ctx,name)));
            for(String k:List.of("thrown_mutation_potion","mutant_blaze_fireball","rodling_fireball"))
                e.registerEntityRenderer(SHOTS.get(k).get(),ThrownItemRenderer::new);
            for(String k:List.of("area_damage"))
                e.registerEntityRenderer(SHOTS.get(k).get(),NoopRenderer::new);
        });
        Heat.receiver=ClientViews::heat;
        Shake.receiver=ClientViews::shake;
        FollowFx.receiver=ClientParticles::emit;
        bus.addListener((RegisterParticleProvidersEvent e)->FX.forEach((key,entry)->e.registerSpriteSet(entry.get(),
                sprites->ClientParticles.provider(key,sprites))));
        bus.addListener((FMLClientSetupEvent e)->e.enqueueWork(()->{
            for(String name:List.of("incomplete_formula_y","incomplete_compound_z"))
                ItemProperties.register(item(name),ResourceLocation.withDefaultNamespace("brewing_progress"),(s,w,p,i)->Mutations.stage(s));
            for(var pair:java.util.Map.of("mutant_shulker_shield","blocking","hoglance","charging","desert_horn","tooting","adaptive_crossbow","pulling").entrySet())
                ItemProperties.register(item(pair.getKey()),ResourceLocation.withDefaultNamespace(pair.getValue()),
                        (s,w,p,i)->p!=null && p.isUsingItem() && p.getUseItem()==s?1:0);
            ItemProperties.register(item("adaptive_crossbow"),ResourceLocation.withDefaultNamespace("charged"),(s,w,p,i)->Gear.state(s,"Loaded"));
            ItemProperties.register(item("adaptive_crossbow"),ResourceLocation.withDefaultNamespace("pull"),(s,w,p,i)->p==null?0:p.getTicksUsingItem()/(float)Gear.chargeTicks(s,p));
            ItemProperties.register(item("adaptive_crossbow"),ResourceLocation.withDefaultNamespace("ammo_type"),(s,w,p,i)->0);
        }));
    }

    private static final class View extends MobRenderer<Mutant,MutantModels> {
        View(EntityRendererProvider.Context ctx,String key) {
            super(ctx,MutantModels.create(key),switch(key) {
                case "mutant_shulker" -> 2.75f;
                case "mutant_phantom" -> 3;
                case "mutant_hoglin" -> 2.25f;
                case "mutant_husk","mutant_shulker_turret" -> 1.5f;
                case "mutant_shulker_trap","sentry_vine" -> .75f;
                case "rodling","concoction_w" -> .5f;
                default -> 1.25f;
            });
            addLayer(new Markings(this));
            if(key.equals("mutant_wither_skeleton") || key.equals("mutant_husk") || key.endsWith("_zombie"))
                addLayer(new ItemInHandLayer<Mutant,MutantModels>(this,ctx.getItemInHandRenderer()) {
                    private final ItemStack blade=new ItemStack(item("withered_scimitar"));
                    @Override public void render(PoseStack p,MultiBufferSource b,int light,Mutant m,
                            float walk,float stride,float dt,float age,float yaw,float pitch) {
                        if(!key.equals("mutant_wither_skeleton")) {
                            super.render(p,b,light,m,walk,stride,dt,age,yaw,pitch);
                            return;
                        }
                        // 虚拟弯刀只参与空手时的绘制，不写入装备栏。
                        boolean right=m.getMainArm()==HumanoidArm.RIGHT;
                        ItemStack r=right?m.getMainHandItem():m.getOffhandItem();
                        ItemStack l=right?m.getOffhandItem():m.getMainHandItem();
                        renderArmWithItem(m,r.isEmpty()?blade:r,ItemDisplayContext.THIRD_PERSON_RIGHT_HAND,HumanoidArm.RIGHT,p,b,light);
                        renderArmWithItem(m,l.isEmpty()?blade:l,ItemDisplayContext.THIRD_PERSON_LEFT_HAND,HumanoidArm.LEFT,p,b,light);
                    }
                });
        }
        @Override protected int getBlockLightLevel(Mutant m,net.minecraft.core.BlockPos pos) {
            return switch(m.kind()) {
                case "mutant_blaze" -> m.action().equals("stun") && m.duration()-m.elapsed()>=50?1:15;
                case "rodling" -> 15;
                case "concoction_w" -> Math.max(5,super.getBlockLightLevel(m,pos));
                default -> super.getBlockLightLevel(m,pos);
            };
        }
        @Override protected float getFlipDegrees(Mutant m) {
            return switch(m.kind()) {
                case "rodling","concoction_w","mutant_shulker_turret","mutant_shulker_trap" -> super.getFlipDegrees(m);
                default -> 0;
            };
        }
        private final java.util.Map<Mutant,Float> passengerScale=new java.util.WeakHashMap<>();
        @Override protected void scale(Mutant m,PoseStack p,float partial) {
            float scale=switch(m.kind()) {
                case "mutant_wither_skeleton" -> 1.2f;
                case "mutant_husk","mutant_frozen_zombie","mutant_jungle_zombie","mutant_phantom" -> 1.3f;
                case "mutant_shulker" -> 1.25f;
                case "mutant_hoglin" -> 1.1f;
                case "concoction_w" -> {
                    float previous=passengerScale.getOrDefault(m,1f);
                    float current=Math.clamp(previous+(m.isPassenger() || m.flag(Mutant.HEAD)?-.005f:.005f),.75f,1f);
                    passengerScale.put(m,current);
                    yield current;
                }
                default -> 1;
            };
            p.scale(scale,scale,scale);
        }
        @Override public ResourceLocation getTextureLocation(Mutant m) {
            String name=m.kind();
            if(name.equals("mutant_wither_skeleton") && java.time.MonthDay.now().equals(java.time.MonthDay.of(4,1)))
                name+="_april_fools";
            if(name.equals("mutant_blaze") && Configs.view("mutant_blaze").b("armoured_texture")) name+="_armoured";
            if(name.startsWith("mutant_shulker") && !m.skin().isEmpty()) name+="_"+m.skin();
            if(name.equals("rodling")) name=(m.soul()?"soul_rodling":"rodling")+(m.isPet()?"":"_hostile");
            if(name.equals("mutant_husk") && m.skin().equals("red_sand")) name+="_red_sand";
            if(name.equals("mutant_phantom") && m.flag(Mutant.BROKEN)) name+="_broken_wings";
            return id("textures/entities/"+name+".png");
        }
    }
    private static final class Markings extends RenderLayer<Mutant,MutantModels> {
        Markings(View view) {super(view);}
        @Override public void render(PoseStack poses,MultiBufferSource buffers,int light,Mutant mob,
                float walk,float stride,float dt,float age,float yaw,float pitch) {
            if(mob.isInvisible()) return;
            String glow=null;
            switch(mob.kind()) {
                case "mutant_blaze" -> glow=Configs.view("mutant_blaze").b("armoured_texture")?"mutant_blaze_armoured":"mutant_blaze";
                case "mutant_hoglin" -> {
                    if(mob.phase()>0) {
                        int color=(Math.round(255*mob.anger())<<24)|0xffffff;
                        getParentModel().renderToBuffer(poses,buffers.getBuffer(RenderType.entityTranslucentEmissive(id("textures/entities/mutant_hoglin_enraged.png"))),
                                LightTexture.FULL_BRIGHT,OverlayTexture.NO_OVERLAY,color);
                    }
                }
                case "rodling" -> {
                    glow=(mob.soul()?"soul_rodling":"rodling")+(mob.isPet()?"":"_hostile");
                }
                case "mutant_shulker" -> {
                    if(mob.hasCustomName() && "Norman".equals(mob.getCustomName().getString()))
                        glow="mutant_shulker_norman_face";
                }
                case "mutant_shulker_turret" -> {
                    if(mob.cracks()>0) {
                        String damage=mob.cracks()==3?"high":mob.cracks()==2?"medium":"low";
                        renderColoredCutoutModel(getParentModel(),id("textures/entities/mutant_shulker_turret_crackiness_"+damage+".png"),
                                poses,buffers,light,mob,-1);
                    }
                    glow="mutant_shulker_turret_glow";
                }
                case "mutant_wither_skeleton" -> {
                    if(mob.isInLava()) renderColoredCutoutModel(getParentModel(),id("textures/entities/mutant_wither_skeleton_lava_feet.png"),
                            poses,buffers,15728640,mob,-1);
                    glow="mutant_wither_skeleton_fire_"+(mob.tickCount/3%4);
                }
            }
            if(glow!=null) getParentModel().renderToBuffer(poses,buffers.getBuffer((mob.kind().equals("mutant_wither_skeleton") || mob.kind().equals("mutant_shulker_turret"))?RenderType.eyes(id("textures/entities/"+glow+".png")):RenderType.entityTranslucentEmissive(id("textures/entities/"+glow+".png"))),
                    15728640,OverlayTexture.NO_OVERLAY);
            if(mob.kind().equals("rodling")) {
                var dye=DyeColor.byName(mob.skin(),null);
                if(dye!=null) renderColoredCutoutModel(getParentModel(),id("textures/entities/rodling_colour.png"),
                        poses,buffers,light,mob,0xff000000|dye.getTextureDiffuseColor());
            }
        }
    }
}
