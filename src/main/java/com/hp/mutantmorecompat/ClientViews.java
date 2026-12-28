package com.hp.mutantmorecompat;

import java.util.List;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import com.google.common.reflect.TypeToken;
import net.minecraft.client.renderer.entity.state.*;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.DyeColor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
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

        var cfg=Configs.heatView;
        if(strength>0) {
            if(cfg.b("show_pure_orange_heat_overlay"))cover(g,strength,"pure_orange_heat_overlay");
            if(cfg.b("show_static_flame_heat_overlay"))cover(g,strength,"heat_outline_0");
            if(cfg.b("show_animated_flame_heat_overlay"))cover(g,strength,mc.player.tickCount%10>5?"heat_outline_0":"heat_outline_1");
            if(cfg.b("show_orange_edges_heat_overlay"))cover(g,strength,"orange_edges_heat_overlay");
            if(cfg.b("show_ash_heat_overlay"))cover(g,strength,"ash_heat_overlay");
        }
        if(rageVisibility>.001f && Configs.hogGearView.b("helmet_show_fully_enraged_screen_overlay")) {
            cover(g,rageVisibility,"rage_overlay");
        }
    }
    private static void cover(net.minecraft.client.gui.GuiGraphicsExtractor g,float opacity,String name) {
        int tint=Math.round(255*opacity)<<24|0xffffff;
        g.blit(RenderPipelines.GUI_TEXTURED,id("textures/gui/"+name+".png"),0,0,0,0,g.guiWidth(),g.guiHeight(),1,1,1,1,tint);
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
        g.blit(RenderPipelines.GUI_TEXTURED,id("textures/gui/mutant_boss_bar_background.png"),x,y,0,0,182,11,182,11);
        int pixels=Math.clamp((int)(182*boss.getProgress()),0,182);
        if(pixels>0) g.blit(RenderPipelines.GUI_TEXTURED,id("textures/gui/mutant_boss_bar_progress.png"),x,y,0,0,pixels,11,182,11);
        g.centeredText(Minecraft.getInstance().font,boss.getName(),x+91,y-8,0xffffffff);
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
                || !music.getIdentifier().equals(track.sound().value().location())) return;
        float volume=Minecraft.getInstance().options.getSoundSourceVolume(music.getSource())*Configs.miscView.f("battle_music_volume");
        event.getChannel().setVolume(Math.clamp(volume,0f,1f));
    }
    private static void music(SelectMusicEvent event) {
        var mc=Minecraft.getInstance();
        if(mc.level==null || mc.player==null || Configs.generalView.b("play_battle_music_off") || Configs.miscView.d("battle_music_volume")==0) {combatTrack=null;nextMusicCheck=0;return;}
        if(event.getMusic()==null || event.getMusic().sound().is(PRIORITY) || event.getMusic().sound().is(KEEP)) return;
        var previous=combatTrack;
        if(mc.player.tickCount>=nextMusicCheck || nextMusicCheck-mc.player.tickCount>20) {
            nextMusicCheck=mc.player.tickCount+20;
            var nearest=mc.level.getEntitiesOfClass(Mutant.class,mc.player.getBoundingBox().inflate(40),
                    m->m.isAlive() && m.inCombat() && Configs.view(m.kind())!=null && Configs.view(m.kind()).b("play_battle_music")).stream().min(java.util.Comparator.comparingDouble(mc.player::distanceToSqr));
            combatTrack=nearest.map(m->switch(m.kind()) {
                case "mutant_shulker","mutant_frozen_zombie" -> "forces_unknown";
                case "mutant_blaze","mutant_husk" -> "aegis";
                default -> "adrenaline_rush";
            }).flatMap(name->net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.get(id("music."+name)))
                    .map(holder->new net.minecraft.sounds.Music(holder,0,0,true)).orElse(null);
        }
        if(combatTrack!=null) event.setMusic(combatTrack);
        else if(previous!=null && event.getPlayingMusic()!=null &&
                event.getPlayingMusic().getIdentifier().equals(previous.sound().value().location())) event.setMusic(null);
    }
    public static final ContextKey<Integer> ARMS=new ContextKey<>(id("arms"));
    public static final ContextKey<Boolean> DYING=new ContextKey<>(id("dying"));
    private static void extract(LivingEntity entity,LivingEntityRenderState state) {
        state.setRenderData(DYING,entity.deathTime>0 && WorldEvents.mutant(entity)?entity.hurtTime>0:null);
        MutationLayer.extract(entity,state);
        if(!(state instanceof HumanoidRenderState))return;
        int arms=0;
        for(var hand:net.minecraft.world.InteractionHand.values()) {
            int side=(hand==net.minecraft.world.InteractionHand.MAIN_HAND)==
                    (entity.getMainArm()==net.minecraft.world.entity.HumanoidArm.RIGHT)?0:1;
            var stack=entity.getItemInHand(hand);
            if(entity.isUsingItem() && entity.getUsedItemHand()==hand && WorldEvents.holds(stack,"leafblower"))arms|=4<<side;
            if(WorldEvents.holds(stack,"mutant_jungle_zombie_arm"))arms|=1<<side;
        }
        state.setRenderData(ARMS,arms);
    }
    static void register(IEventBus bus) {
        UseAttack.sender=ClientPacketDistributor::sendToServer;
        bus.addListener((RegisterRenderStateModifiersEvent e)->e.registerEntityModifier(
                new TypeToken<LivingEntityRenderer<LivingEntity,LivingEntityRenderState,?>>() {},ClientViews::extract));
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.EntityJoinLevelEvent e)->{
            if(e.getLevel().isClientSide()) {
                EntityAudio.attach(e.getEntity());
                if(e.getEntity() instanceof Shot shot) {
                    if(shot.kind.equals("mutation_cloud"))MutationLayer.attach(shot);
                    EquipmentViews.trackGuard(shot);
                }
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
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e)->{
            Mutations.clearDisplay();
            MutationLayer.refresh(null);
            ClientParticles.clear();
            EntityAudio.clear();
            EquipmentViews.clear();
            tremors.clear();
            combatTrack=null;
            nextMusicCheck=0;
            temperature=previousHeat=displayHeat=rageVisibility=0;
        });
        NeoForge.EVENT_BUS.addListener(ClientViews::music);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.sound.PlayStreamingSourceEvent e)->volume(e));
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.sound.PlaySoundSourceEvent e)->volume(e));
        NeoForge.EVENT_BUS.addListener(ClientViews::overlay);
        NeoForge.EVENT_BUS.addListener(ClientViews::bar);
        bus.addListener((EntityRenderersEvent.AddLayers event)->MutationLayer.install(event));
        bus.addListener((AddClientReloadListenersEvent event)->event.addListener(id("panorama"),new TitleView()));
        EquipmentViews.register(bus);
        bus.addListener((RegisterMenuScreensEvent event)->{
            event.register(CHECKER.get(),PetScreens.Checker::new);
            event.register(COMPANION.get(),PetScreens.Follower::new);
        });
        NeoForge.EVENT_BUS.addListener((ViewportEvent.ComputeCameraAngles e)->{
            var camera=e.getCamera().entity();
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
                e.registerEntityRenderer(SHOTS.get(k).get(),ctx->new ThrownItemRenderer<Shot>(ctx) {
                    @Override protected net.minecraft.world.phys.AABB getBoundingBoxForCulling(Shot entity) {
                        return entity.getBoundingBoxForCulling();
                    }
                });
            for(String k:List.of("area_damage"))
                e.registerEntityRenderer(SHOTS.get(k).get(),ctx->new NoopRenderer<Shot>(ctx) {
                    @Override protected net.minecraft.world.phys.AABB getBoundingBoxForCulling(Shot entity) {
                        return entity.getBoundingBoxForCulling();
                    }
                });
        });
        Heat.receiver=ClientViews::heat;
        Shake.receiver=ClientViews::shake;
        FollowFx.receiver=ClientParticles::emit;
        bus.addListener((RegisterParticleProvidersEvent e)->FX.forEach((key,entry)->e.registerSpriteSet(entry.get(),
                sprites->ClientParticles.provider(key,sprites))));
    }

    static final class State extends ArmedEntityRenderState {
        float[] bones;
        Identifier texture;
        float modelScale,extractedYaw,extractedPitch;
        boolean lockedAim;
        String glow,cracks;
        int rage,dye;
        boolean lava;
    }
    private static final class View extends MobRenderer<Mutant,State,MutantModels> {
        private final String key;
        private final boolean dualBlade;
        private ItemStack blade;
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
            this.key=key;
            // 26.1.2 创建实体渲染器时物品组件尚未绑定，延迟到首次提取渲染状态时再构造虚拟弯刀。
            dualBlade=key.equals("mutant_wither_skeleton");
            addLayer(new Markings(this));
            if(key.equals("mutant_wither_skeleton") || key.equals("mutant_husk") || key.endsWith("_zombie"))
                addLayer(new ItemInHandLayer<>(this));
        }
        @Override public State createRenderState() {return new State();}
        @Override public void extractRenderState(Mutant m,State state,float partial) {
            super.extractRenderState(m,state,partial);
            ArmedEntityRenderState.extractArmedEntityRenderState(m,state,itemModelResolver,partial);
            // 虚拟弯刀只填补空手，不写入装备栏。
            if(dualBlade) {
                if(blade==null) {
                    blade=new ItemStack(item("withered_scimitar"));
                    com.mojang.logging.LogUtils.getLogger().debug("Initialized lazy display scimitar stack for mutant_wither_skeleton renderer");
                }
                if(state.rightHandItemStack.isEmpty()) {
                    state.rightHandItemStack=blade;
                    itemModelResolver.updateForLiving(state.rightHandItemState,blade,ItemDisplayContext.THIRD_PERSON_RIGHT_HAND,m);
                }
                if(state.leftHandItemStack.isEmpty()) {
                    state.leftHandItemStack=blade;
                    itemModelResolver.updateForLiving(state.leftHandItemState,blade,ItemDisplayContext.THIRD_PERSON_LEFT_HAND,m);
                }
            }
            state.texture=texture(m);
            state.modelScale=size(m);
            model.extract(m,state);
            Markings.extract(m,state);
        }
        @Override protected int getBlockLightLevel(Mutant m,net.minecraft.core.BlockPos pos) {
            return switch(m.kind()) {
                case "mutant_blaze" -> m.action().equals("stun") && m.duration()-m.elapsed()>=50?1:15;
                case "rodling" -> 15;
                case "concoction_w" -> Math.max(5,super.getBlockLightLevel(m,pos));
                default -> super.getBlockLightLevel(m,pos);
            };
        }
        @Override protected float getFlipDegrees() {
            return switch(key) {
                case "rodling","concoction_w","mutant_shulker_turret","mutant_shulker_trap" -> super.getFlipDegrees();
                default -> 0;
            };
        }
        private final java.util.Map<Mutant,Float> passengerScale=new java.util.WeakHashMap<>();
        @Override protected void scale(State state,PoseStack p) {p.scale(state.modelScale,state.modelScale,state.modelScale);}
        private float size(Mutant m) {
            return switch(m.kind()) {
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
        }
        @Override public Identifier getTextureLocation(State state) {return state.texture;}
        private Identifier texture(Mutant m) {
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
    private static final class Markings extends RenderLayer<State,MutantModels> {
        Markings(View view) {super(view);}
        static void extract(Mutant mob,State state) {
            state.cracks=state.glow=null;
            state.dye=state.rage=0;
            state.lava=false;
            if(mob.isInvisible())return;
            switch(mob.kind()) {
                case "mutant_blaze" -> state.glow=Configs.view("mutant_blaze").b("armoured_texture")?"mutant_blaze_armoured":"mutant_blaze";
                case "mutant_hoglin" -> {
                    if(mob.phase()>0)state.rage=(Math.round(255*mob.anger())<<24)|0xffffff;
                }
                case "rodling" -> {
                    state.glow=(mob.soul()?"soul_rodling":"rodling")+(mob.isPet()?"":"_hostile");
                    var dye=DyeColor.byName(mob.skin(),null);
                    if(dye!=null)state.dye=0xff000000|dye.getTextureDiffuseColor();
                }
                case "mutant_shulker" -> {
                    if(mob.hasCustomName() && "Norman".equals(mob.getCustomName().getString()))
                        state.glow="mutant_shulker_norman_face";
                }
                case "mutant_shulker_turret" -> {
                    if(mob.cracks()>0)state.cracks=mob.cracks()==3?"high":mob.cracks()==2?"medium":"low";
                    state.glow="mutant_shulker_turret_glow";
                }
                case "mutant_wither_skeleton" -> {
                    state.lava=mob.isInLava();
                    state.glow="mutant_wither_skeleton_fire_"+(mob.tickCount/3%4);
                }
            }
        }
        @Override public void submit(PoseStack poses,SubmitNodeCollector buffers,int light,State state,float yaw,float pitch) {
            if(state.isInvisible)return;
            if(state.rage!=0)buffers.submitModel(getParentModel(),state,poses,
                    RenderTypes.entityTranslucentEmissive(id("textures/entities/mutant_hoglin_enraged.png")),
                    net.minecraft.util.LightCoordsUtil.FULL_BRIGHT,OverlayTexture.NO_OVERLAY,state.rage,null,0,null);
            if(state.cracks!=null)renderColoredCutoutModel(getParentModel(),
                    id("textures/entities/mutant_shulker_turret_crackiness_"+state.cracks+".png"),poses,buffers,light,state,-1,0);
            if(state.lava)renderColoredCutoutModel(getParentModel(),id("textures/entities/mutant_wither_skeleton_lava_feet.png"),
                    poses,buffers,15728640,state,-1,0);
            if(state.glow!=null) {
                var texture=id("textures/entities/"+state.glow+".png");
                boolean eyes=state.glow.startsWith("mutant_wither_skeleton_fire_") || state.glow.equals("mutant_shulker_turret_glow");
                buffers.submitModel(getParentModel(),state,poses,eyes?RenderTypes.eyes(texture):RenderTypes.entityTranslucentEmissive(texture),
                        15728640,OverlayTexture.NO_OVERLAY,-1,null,0,null);
            }
            if(state.dye!=0)renderColoredCutoutModel(getParentModel(),id("textures/entities/rodling_colour.png"),
                    poses,buffers,light,state,state.dye,0);
        }
    }
}
