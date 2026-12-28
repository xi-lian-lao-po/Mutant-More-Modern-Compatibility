package com.hp.mutantmorecompat;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.RotationSegment;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

final class EquipmentViews {
    private static final Map<ItemStack,Player> holders=new java.util.IdentityHashMap<>();
    static void trackHands(Minecraft mc) {
        holders.clear();
        if(mc.level==null)return;
        for(Player player:mc.level.players()) {
            if(!player.getMainHandItem().isEmpty())holders.put(player.getMainHandItem(),player);
            if(!player.getOffhandItem().isEmpty())holders.put(player.getOffhandItem(),player);
        }
    }
    private static final String HEAT = "heatstorm_generator", COLD = "snowstorm_generator", SKULL = "custom_skull";
    private static final String ARM = "mutant_jungle_zombie_arm", SHIELD = "mutant_shulker_shield", FAN = "leafblower";
    private static final String BOMB = "wither_bomb", SLASH = "wither_slash", BARRIER = "mutant_blaze_shields";
    private static final String SHELL = "mutant_shulker_bullet", SPARK = "custom_shulker_bullet", ROCK = "sand_boulder";
    private static final String SHARD = "thrown_icicle", SNOW = "giant_snowball", SPIKE = "icicle_spike", ICE = "ice_cube";
    private static final String BONE = "mutant_wither_skeleton_body_part", RESPAWN = "zombie_resurrection";
    private static final String ROD = "mutant_blaze_rod_projectile", CLOUD = "mutation_cloud";
    private static final List<String> PROJECTILES = List.of(CLOUD, BOMB, SLASH, SHELL, SPARK, ROCK, SHARD, SNOW, SPIKE, ICE, BARRIER, BONE, RESPAWN, ROD);
    private static final ResourceLocation MASK_TEXTURE = skin("armour/mutant_wither_skeleton_armour");
    private static final ResourceLocation SECOND_SLASH = skin("entities/wither_slash_1");

    static void register(IEventBus bus) {
        bus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            for (String id : List.of(HEAT,COLD,SKULL))
                event.registerBlockEntityRenderer(Content.DEVICES.get(id).get(), ctx -> new Machine(id));
            for (String id : PROJECTILES)
                event.registerEntityRenderer(Content.SHOTS.get(id).get(), ctx -> new Missile(ctx,id));
        });
        bus.addListener((RegisterClientExtensionsEvent event) -> {
            for (String id : List.of("hog_helm","mutant_wither_skeleton_chestplate","mutant_wither_skeleton_leggings","mutant_wither_skeleton_boots")) {
                event.registerItem(new IClientItemExtensions() {
                    private HumanoidModel<?> gear;
                    @Override public HumanoidModel<?> getHumanoidArmorModel(LivingEntity wearer, ItemStack stack,
                                                                          EquipmentSlot slot, HumanoidModel<?> original) {
                        if (gear == null) gear = armor(id,slot);
                        return gear;
                    }
                }, Content.item(id));
            }
            for (String id : List.of(HEAT,COLD,SKULL,SHIELD,ARM,FAN,BOMB)) {
                event.registerItem(new IClientItemExtensions() {
                    private Held renderer;
                    private HumanoidModel<?> helmet;
                    @Override public HumanoidModel<?> getHumanoidArmorModel(LivingEntity wearer,ItemStack stack,EquipmentSlot slot,HumanoidModel<?> original) {
                        if(!id.equals(SKULL))return original;
                        if(helmet==null)helmet=armor(SKULL,slot);
                        return helmet;
                    }
                    @Override public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                        if (renderer == null) renderer = new Held(Minecraft.getInstance(), id);
                        return renderer;
                    }
                }, Content.item(id.equals(SKULL) ? Devices.SKULL : id));
            }
        });
    }

    private static ResourceLocation skin(String path) {
        return Content.id("textures/" + path + ".png");
    }

    private static ResourceLocation texture(String key) {
        return switch (key) {
            case HEAT, COLD -> skin("block/" + key + "_off");
            case CLOUD -> skin("entities/mutating_overlay");
            case SKULL, BOMB, BONE -> skin("entities/mutant_wither_skeleton");
            case SLASH -> skin("entities/wither_slash_0");
            case SHIELD, ARM, FAN -> skin("item/" + key);
            case ROD -> skin("entities/rodling_hostile");
            case SPARK -> ResourceLocation.withDefaultNamespace("textures/entity/shulker/spark.png");
            case SHELL -> skin("entities/mutant_shulker_bullet");
            case ROCK, RESPAWN -> skin("entities/mutant_husk");
            case SHARD, SPIKE, SNOW, ICE -> skin("entities/mutant_frozen_zombie");
            case BARRIER -> skin("entities/mutant_blaze_armoured");
            default -> throw new IllegalArgumentException("Missing equipment texture: " + key);
        };
    }

    private static HumanoidModel<LivingEntity> armor(String key,EquipmentSlot slot) {
        boolean hog=key.equals("hog_helm");
        VisualRig r=new VisualRig(hog?"HogHelm":"MutantWitherSkeletonArmour");
        HumanoidModel<LivingEntity> armor=new HumanoidModel<>(r.root);
        if(!hog) {
            r.part("armorHead").visible=slot==EquipmentSlot.HEAD;
            for(String p:List.of("armorBody","armorLeggingsTop","armorLeftArm","armorRightArm"))r.part(p).visible=slot==EquipmentSlot.CHEST;
            for(String side:List.of("Left","Right")) {
                r.part("armor"+side+"Leg").visible=slot==EquipmentSlot.LEGS;
                r.part("armor"+side+"Boot").visible=slot==EquipmentSlot.FEET;
            }
        }
        return armor;
    }
    private static ResourceLocation boneTexture() {
        return skin("entities/mutant_wither_skeleton"+(java.time.MonthDay.now().equals(java.time.MonthDay.of(4,1))?"_april_fools":""));
    }
    private static VisualRig model(String id) {
        return switch(id) {
            case SPARK,ICE,CLOUD -> null;
            case SKULL -> new VisualRig("CustomSkull");
            case ROD -> new VisualRig("Rodling");
            default -> {
                StringBuilder key=new StringBuilder();
                for(String token:id.split("_"))key.append(Character.toUpperCase(token.charAt(0))).append(token.substring(1));
                yield new VisualRig(key.toString());
            }
        };
    }
    private static void skull(VisualRig rig,PoseStack poses,Direction face,float angle) {
        poses.scale(-1,-1,1);
        poses.translate(-1,-1.501,0);
        ModelPart head=rig.part("head"),jaw=rig.part("jaw");
        if(face==null) {
            poses.translate(.5,0,.5);
            head.y-=.6f;head.xRot-=10*Mth.DEG_TO_RAD;jaw.xRot+=10*Mth.DEG_TO_RAD;
        } else {
            poses.translate(.5+face.getStepX()*.25,-.25,.5-face.getStepZ()*.25);
            head.z-=.05f;jaw.y-=.4f;jaw.z-=.3f;jaw.xRot+=27.5f*Mth.DEG_TO_RAD;jaw.zScale-=.1f;
        }
        poses.mulPose(Axis.YP.rotationDegrees(angle));
    }
    private static final class Machine implements BlockEntityRenderer<Devices.Tile> {
        private final String name;
        private final VisualRig rig;
        Machine(String key) {name=key;rig=model(key);}
        @Override public AABB getRenderBoundingBox(Devices.Tile tile) {return new AABB(tile.getBlockPos()).inflate(.25,.9,.25);}
        @Override public void render(Devices.Tile tile,float partial,PoseStack poses,MultiBufferSource buffers,int light,int overlay) {
            var state=tile.getBlockState();
            if(tile.getLevel()==null)return;
            poses.pushPose();
            boolean on=state.hasProperty(BlockStateProperties.POWERED) && state.getValue(BlockStateProperties.POWERED);
            float age=on?tile.getLevel().getGameTime()%72000+partial:0;
            rig.reset(age);
            ResourceLocation texture;
            if(name.equals(SKULL)) {
                Direction face=state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)?state.getValue(BlockStateProperties.HORIZONTAL_FACING):null;
                float angle=face!=null?RotationSegment.convertToDegrees(RotationSegment.convertToSegment(face.getOpposite())):
                        state.hasProperty(BlockStateProperties.ROTATION_16)?RotationSegment.convertToDegrees(state.getValue(BlockStateProperties.ROTATION_16)):0;
                skull(rig,poses,face,angle);
                texture=boneTexture();
            } else {
                poses.translate(.5,.5,.5);
                poses.scale(.9995f,-.9995f,-.9995f);
                poses.translate(0,-1,0);
                if(on) {
                    if(name.equals(HEAT))rig.play("IDLE",age);
                    else rig.wave("Idle",1,1);
                }
                texture=skin("block/"+name+(on?"_on":"_off"));
            }
            rig.root.render(poses,buffers.getBuffer(RenderType.entityCutoutNoCull(texture)),light,overlay);
            poses.popPose();
        }
    }

    private static final class Held extends BlockEntityWithoutLevelRenderer {
        private final String name;
        private final VisualRig rig;
        private HumanoidModel<?> worn;
        private final Map<DyeColor,ResourceLocation> colors=new HashMap<>();
        private final Map<Player,Map<ItemDisplayContext,Motion>> motions=new java.util.WeakHashMap<>();
        private static final class Motion {
            int switched=-100,released=-100;
            boolean using;
            int mode;
            Motion(int mode) {this.mode=mode;}
        }
        Held(Minecraft mc,String key) {
            super(mc.getBlockEntityRenderDispatcher(),mc.getEntityModels());
            name=key;rig=model(key);
            if(name.equals(SHIELD))for(DyeColor c:DyeColor.values())colors.put(c,skin("item/mutant_shulker_shield_"+c.getName()));
        }
        @Override public void renderByItem(ItemStack stack,ItemDisplayContext mode,PoseStack poses,MultiBufferSource buffers,int light,int overlay) {
            var mc=Minecraft.getInstance();
            Player player=holders.getOrDefault(stack,mc.player);
            boolean carried=mode.firstPerson() || mode==ItemDisplayContext.THIRD_PERSON_LEFT_HAND || mode==ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
            boolean using=carried && player!=null && player.getUseItem()==stack;
            float partial=mc.getTimer().getGameTimeDeltaPartialTick(false);
            int now=player==null?0:player.tickCount;
            float age=now+partial;
            int clear=Gear.state(stack,"Clear");
            Motion motion=carried && player!=null?motions.computeIfAbsent(player,k->new java.util.EnumMap<>(ItemDisplayContext.class))
                    .computeIfAbsent(mode,k->new Motion(clear)):new Motion(clear);
            if(clear!=motion.mode) {motion.mode=clear;motion.switched=now;}
            if(carried) {
                if(motion.using && !using)motion.released=now;
                motion.using=using;
            }
            ResourceLocation tex=texture(name);
            rig.reset(age);
            poses.pushPose();
            if(!name.equals(SKULL))poses.scale(1,-1,-1);
            if(name.equals(SHIELD) || name.equals(BOMB)) {
                if(mode.firstPerson())poses.translate(mode==ItemDisplayContext.FIRST_PERSON_LEFT_HAND?1:0,-1.25,-1);
                else poses.translate(.5,-2,-.5);
            }
            switch(name) {
                case HEAT,COLD -> {
                    poses.translate(0,-1.6,-1);
                    if(mode!=ItemDisplayContext.GUI)poses.translate(.5,-.4,.5);
                }
                case SKULL -> {
                    if(mode==ItemDisplayContext.HEAD) {
                        poses.translate(.5,.9,.5);
                        poses.scale(-1.6f,-1.6f,1.6f);
                        if(worn==null)worn=armor(SKULL,EquipmentSlot.HEAD);
                        worn.head.render(poses,buffers.getBuffer(RenderType.entityCutoutNoCull(MASK_TEXTURE)),light,overlay);
                        poses.popPose();
                        return;
                    }
                    skull(rig,poses,null,0);tex=boneTexture();
                }
                case SHIELD -> {
                    tex=colors.getOrDefault(Gear.shieldColor(stack),tex);
                    int left=using?UseAttack.shieldTicks(player):0;
                    if(left>0)rig.play("SHOOT",24-left+partial);
                }
                case BOMB -> {
                    tex=boneTexture();rig.play("GROUND",0);
                    rig.bone("everything").uniformScale(1.25f);
                }
                case FAN -> {
                    if(age-motion.switched<7)rig.play(clear==1?"SWITCH_SUCK":"SWITCH_BLOW",age-motion.switched);
                    else rig.wave((clear==1?"Suck":"Blow")+(using?"":"Idle"),1,1);
                }
                case ARM -> {
                    if(mode==ItemDisplayContext.GUI || mode==ItemDisplayContext.GROUND)rig.wave("Inventory",1,1);
                    else if(using && player.getTicksUsingItem()<8)rig.play("GRAB",player.getTicksUsingItem()+partial);
                    else if(using)rig.wave(player.getPersistentData().getLong("StrangleUntil")>player.level().getGameTime()?
                            "Strangle":"Grabbing",1,1);
                    else if(carried && age-motion.released<8)rig.play("RELEASE",age-motion.released);
                    else rig.wave(carried?"Standby":"Idle",1,1);
                }
            }
            rig.root.render(poses,ItemRenderer.getFoilBufferDirect(buffers,RenderType.entityCutoutNoCull(tex),false,stack.hasFoil()),light,overlay);
            poses.popPose();
        }
    }

    private static final class Missile extends EntityRenderer<Shot> {
        private final String key;
        private final VisualRig rig;
        private final net.minecraft.client.model.ShulkerBulletModel<Shot> spark;
        private final Map<String,ResourceLocation> skins=new HashMap<>();
        Missile(EntityRendererProvider.Context context,String key) {
            super(context);
            this.key=key;rig=model(key);
            spark=key.equals(SPARK)?new net.minecraft.client.model.ShulkerBulletModel<>(context.bakeLayer(net.minecraft.client.model.geom.ModelLayers.SHULKER_BULLET)):null;
            shadowRadius=key.equals(BONE)?.25f:key.equals(BOMB)?.75f:key.equals(ICE)?.5f:0;
            if(key.equals(BONE))shadowStrength=.5f;
        }
        @Override protected int getBlockLightLevel(Shot s,net.minecraft.core.BlockPos pos) {
            return switch(key) {
                case ROD,BARRIER,SPARK,CLOUD -> 15;
                default -> super.getBlockLightLevel(s,pos);
            };
        }
        @Override public ResourceLocation getTextureLocation(Shot s) {
            return switch(key) {
                case BOMB,BONE -> boneTexture();
                case ROD -> skin(s.fragment()?"entities/rodling":"entities/rodling_hostile");
                case ROCK -> s.variant()==1?skin("entities/mutant_husk_red_sand"):texture(key);
                case BARRIER -> Configs.blazeView.b("armoured_texture")?texture(key):skin("entities/mutant_blaze");
                case SLASH -> s.tickCount/5%2==1?SECOND_SLASH:texture(key);
                case RESPAWN -> skins.computeIfAbsent(s.summoned(),id->{
                    var location=ResourceLocation.tryParse(id);
                    var type=location==null?null:net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.get(location);
                    var mob=type==null?null:type.create(s.level());
                    if(mob instanceof LivingEntity)return Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(mob).getTextureLocation(mob);
                    return ResourceLocation.withDefaultNamespace("textures/entity/zombie/zombie.png");
                });
                default -> texture(key);
            };
        }
        @Override public net.minecraft.world.phys.Vec3 getRenderOffset(Shot s,float partial) {
            if(key.equals(SHELL) && s.variant()>0) {
                var rand=s.getRandom();
                double strength=s.variant()>1?.04:.02;
                return new net.minecraft.world.phys.Vec3(rand.nextGaussian()*strength,rand.nextGaussian()*strength,rand.nextGaussian()*strength);
            }
            return super.getRenderOffset(s,partial);
        }
        @Override public void render(Shot s,float yaw,float partial,PoseStack p,MultiBufferSource buffers,int light) {
            float age=s.frame(partial);
            if(s.isInvisible() || age<0 && (key.equals(SPIKE) || key.equals(RESPAWN)))return;
            float heading=Mth.rotLerp(partial,s.yRotO,s.getYRot()),pitch=Mth.lerp(partial,s.xRotO,s.getXRot());
            p.pushPose();
            switch(key) {
                case CLOUD -> MutationLayer.rays(s,p,buffers,partial);
                case ICE -> ice(s,p,buffers,light);
                case SPARK -> spark(s,p,buffers,age,heading,pitch);
                default -> draw(s,p,buffers,light,age,partial,heading,pitch);
            }
            p.popPose();
            super.render(s,yaw,partial,p,buffers,light);
        }
        private void ice(Shot s,PoseStack p,MultiBufferSource buffers,int light) {
            var e=s.getOwner()==null?s:s.getOwner();
            float w=e.getBbWidth()+.6f,h=e.getBbHeight()+.4f;
            var ice=net.minecraft.world.level.block.Blocks.FROSTED_ICE.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.FrostedIceBlock.AGE,Math.min(3,s.variant()));
            p.translate(-w/2,-.2f,-w/2);p.scale(w,h,w);
            var blocks=Minecraft.getInstance().getBlockRenderer();
            blocks.renderSingleBlock(ice,p,buffers,light,OverlayTexture.NO_OVERLAY);
            p.translate(1,1,1);p.scale(-1,-1,-1);
            blocks.renderSingleBlock(ice,p,buffers,light,OverlayTexture.NO_OVERLAY);
        }
        private void spark(Shot s,PoseStack p,MultiBufferSource buffers,float age,float yaw,float pitch) {
            var tex=texture(SPARK);
            p.translate(0,.15,0);
            p.mulPose(Axis.YP.rotationDegrees(Mth.sin(age*.1f)*180));
            p.mulPose(Axis.XP.rotationDegrees(Mth.cos(age*.1f)*180));
            p.mulPose(Axis.ZP.rotationDegrees(Mth.sin(age*.15f)*360));
            p.scale(-.5f,-.5f,.5f);
            spark.setupAnim(s,0,0,0,yaw,pitch);
            spark.renderToBuffer(p,buffers.getBuffer(spark.renderType(tex)),LightTexture.FULL_BRIGHT,OverlayTexture.NO_OVERLAY);
            p.scale(1.5f,1.5f,1.5f);
            spark.renderToBuffer(p,buffers.getBuffer(RenderType.entityTranslucent(tex)),LightTexture.FULL_BRIGHT,OverlayTexture.NO_OVERLAY,0x26ffffff);
        }
        private void draw(Shot s,PoseStack p,MultiBufferSource buffers,int light,float age,float partial,float yaw,float pitch) {
            rig.reset(age);
            int color=-1;
            boolean glow=false;
            switch(key) {
                case ROCK,SNOW -> {
                    boolean rock=key.equals(ROCK);
                    if(rock)p.scale(1.25f,1.25f,1.25f);
                    p.mulPose(Axis.YP.rotationDegrees(yaw-90));
                    p.translate(0,rock?-.15:-.25,0);
                    float t=age*Mth.DEG_TO_RAD/20;
                    if(rock)rig.part("sandBlock").setRotation(t*600*(float)s.getDeltaMovement().horizontalDistance(),Mth.HALF_PI,0);
                    else rig.part("snowBlock").setRotation(0,Mth.HALF_PI+t*100,t*400);
                }
                case SHARD -> {
                    p.mulPose(Axis.YP.rotationDegrees(yaw+180));
                    p.mulPose(Axis.XP.rotationDegrees(pitch));
                    p.translate(0,-.8,1);
                }
                case SLASH -> {
                    float size=s.variant()==1?3:1;
                    p.scale(-size,-size,size);p.translate(0,-1.5,0);
                    rig.part("everything").setRotation(-pitch*Mth.DEG_TO_RAD,(yaw-180)*Mth.DEG_TO_RAD,0);
                }
                default -> {
                    float scale=1;
                    switch(key) {
                        case BARRIER -> {
                            var owner=s.getOwner();
                            if(owner!=null)scale=owner.getBbWidth()+.4f;
                            var mc=Minecraft.getInstance();
                            if(owner==mc.player && mc.options.getCameraType().isFirstPerson()) {
                                int alpha=Math.round(255*Configs.blazeGearView.f("shields_first_person_opacity"));
                                color=(alpha<<24)|0xffffff;
                            }
                            rig.play("IDLE",age);
                            for(int i=0;i<4;i++)rig.part(i==0?"shield":"shield"+(i+1)).visible=i<s.progress();
                            light=LightTexture.FULL_BRIGHT;
                        }
                        case ROD -> {
                            int flags=s.variant();
                            boolean plain=(flags&1)==0;
                            MutantModels.rod(rig,(flags&2)!=0,(flags&4)!=0,2,plain);
                            p.mulPose(Axis.YP.rotationDegrees(s.getId()*500));
                            if(plain)scale=1.5f;
                            else if(s.fragment() && s.onGround())MutantModels.sit(rig,age);
                            else rig.play("PROJECTILE",0);
                            glow=true;
                        }
                        case BONE -> {
                            scale=1.2f;
                            var stack=s.getItem();
                            for(String n:List.of("limb","rib","head","pelvis","shoulderPad")) {
                                String item=n.equals("head")?"skull":n.equals("shoulderPad")?"shoulder_pad":n;
                                rig.part(n).visible=stack.is(Content.item("mutant_wither_skeleton_"+item));
                            }
                            rig.part("sword").visible=false;
                        }
                        case BOMB -> {
                            if(s.progress()>0)rig.play("ACTIVATE",s.progress()+partial);
                            else if(s.isNoGravity() && age<10)rig.play("DEPLOY",age);
                            else rig.play("GROUND",0);
                            if(!s.isNoGravity()) {
                                rig.part("ball").xRot-=age*25*Mth.DEG_TO_RAD;
                                rig.part("ball").yRot+=age*10*Mth.DEG_TO_RAD;
                                rig.bone("everything").uniformScale(.75f);
                            }
                        }
                        case SHELL -> {rig.play("IDLE",age);glow=true;}
                        case SPIKE -> rig.play("ICICLE_SPIKE",age);
                        case RESPAWN -> rig.play("ZOMBIE_RESURRECTION",age);
                    }
                    p.scale(-scale,-scale,scale);p.translate(0,key.equals(SPIKE)?-1.8:-1.501,0);
                    if(key.equals(RESPAWN)) {
                        p.mulPose(Axis.YP.rotationDegrees(yaw));
                        if(s.summoned().equals("minecraft:husk")) {p.translate(0,-.1,0);p.scale(1.0625f,1.0625f,1.0625f);}
                    }
                }
            }
            var tex=getTextureLocation(s);
            RenderType layer=color!=-1 || key.equals(SHELL) || key.equals(SHARD)?RenderType.entityTranslucent(tex):RenderType.entityCutoutNoCull(tex);
            rig.root.render(p,buffers.getBuffer(layer),light,OverlayTexture.NO_OVERLAY,color);
            if(glow)rig.root.render(p,buffers.getBuffer(RenderType.entityTranslucentEmissive(tex)),LightTexture.FULL_BRIGHT,OverlayTexture.NO_OVERLAY);
        }
    }
}
