package com.hp.mutantmorecompat;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.HashMap;
import java.util.List;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.object.projectile.ShulkerBulletModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.*;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperty;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.client.renderer.item.properties.select.SelectItemModelProperty;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.*;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.RotationSegment;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

final class EquipmentViews {
    private static final Map<ItemStack,Player> holders=new java.util.IdentityHashMap<>();
    private static final java.util.Set<Shot> barriers=java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());
    private static final java.util.Set<LivingEntity> protectedOwners=java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
    static void trackGuard(Shot shot) {
        if(shot.kind.equals(BARRIER))barriers.add(shot);
    }
    static void trackHands(Minecraft mc) {
        barriers.removeIf(shot->shot.isRemoved() || shot.level()!=mc.level);
        protectedOwners.clear();
        for(var shot:barriers)if(shot.progress()>0 && shot.getOwner() instanceof LivingEntity owner)protectedOwners.add(owner);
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
    private static final Identifier MASK_TEXTURE = skin("armour/mutant_wither_skeleton_armour");
    private static final Identifier SECOND_SLASH = skin("entities/wither_slash_1");

    static void register(IEventBus bus) {
        bus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            for (String id : List.of(HEAT,COLD,SKULL))
                event.registerBlockEntityRenderer(Content.DEVICES.get(id).get(), ctx -> new Machine(id));
            for (String id : PROJECTILES)
                event.registerEntityRenderer(Content.SHOTS.get(id).get(), ctx -> new Missile(ctx,id));
        });
        bus.addListener((RegisterClientExtensionsEvent event) -> {
            for(String id:List.of("hog_helm",Devices.SKULL,"mutant_wither_skeleton_chestplate",
                    "mutant_wither_skeleton_leggings","mutant_wither_skeleton_boots")) {
                event.registerItem(new IClientItemExtensions() {
                    private HumanoidModel<?> gear;
                    @Override public Model getHumanoidArmorModel(ItemStack stack,EquipmentClientInfo.LayerType type,Model original) {
                        if(gear==null)gear=armor(id,switch(id) {
                            case "mutant_wither_skeleton_chestplate" -> EquipmentSlot.CHEST;
                            case "mutant_wither_skeleton_leggings" -> EquipmentSlot.LEGS;
                            case "mutant_wither_skeleton_boots" -> EquipmentSlot.FEET;
                            default -> EquipmentSlot.HEAD;
                        });
                        return gear;
                    }
                    @Override public Identifier getArmorTexture(ItemStack stack,EquipmentClientInfo.LayerType type,
                                                                 EquipmentClientInfo.Layer layer,Identifier fallback) {
                        return id.equals("hog_helm")?skin("armour/hog_helm"):MASK_TEXTURE;
                    }
                },Content.item(id));
            }
        });
        bus.addListener((RegisterSpecialModelRendererEvent event)->event.register(Content.id("held"),Definition.CODEC));
        bus.addListener((RegisterConditionalItemModelPropertyEvent event)->{
            event.register(Content.id("loaded"),Loaded.CODEC);
            event.register(Content.id("guard_active"),GuardActive.CODEC);
        });
        bus.addListener((ModelEvent.ModifyBakingResult event)->{
            // 带时间参数的图标只缓存当前帧，避免逐帧占用新的图集槽位。
            var models=event.getBakingResult().itemStackModels();
            for(String id:List.of(ARM,FAN))models.computeIfPresent(Content.id(id),(key,base)->
                    (state,stack,resolver,context,level,owner,seed)->{
                        base.update(state,stack,resolver,context,level,owner,seed);
                        state.setAnimated();
                    });
        });
        bus.addListener((RegisterSelectItemModelPropertyEvent event)->event.register(Content.id("ammo_type"),Ammo.TYPE));
        bus.addListener((RegisterRangeSelectItemModelPropertyEvent event)->{
            event.register(Content.id("pull"),Progress.PULL);
            event.register(Content.id("brewing_progress"),Progress.BREW);
        });
    }

    private record GuardActive() implements ConditionalItemModelProperty {
        static final MapCodec<GuardActive> CODEC=MapCodec.unit(new GuardActive());
        @Override public MapCodec<GuardActive> type() {return CODEC;}
        @Override public boolean get(ItemStack stack,ClientLevel level,LivingEntity owner,int seed,ItemDisplayContext context) {
            return owner!=null && protectedOwners.contains(owner);
        }
    }
    private record Loaded() implements ConditionalItemModelProperty {
        static final MapCodec<Loaded> CODEC=MapCodec.unit(new Loaded());
        @Override public MapCodec<Loaded> type() {return CODEC;}
        @Override public boolean get(ItemStack stack,ClientLevel level,LivingEntity owner,int seed,ItemDisplayContext context) {
            return Gear.state(stack,"Loaded")!=0 || !stack.getOrDefault(DataComponents.CHARGED_PROJECTILES,ChargedProjectiles.EMPTY).isEmpty();
        }
    }
    private record Ammo() implements SelectItemModelProperty<String> {
        static final Type<Ammo,String> TYPE=Type.create(MapCodec.unit(new Ammo()),Codec.STRING);
        @Override public Codec<String> valueCodec() {return Codec.STRING;}
        @Override public Type<Ammo,String> type() {return TYPE;}
        @Override public String get(ItemStack stack,ClientLevel level,LivingEntity owner,int seed,ItemDisplayContext context) {
            var ammo=stack.getOrDefault(DataComponents.CHARGED_PROJECTILES,ChargedProjectiles.EMPTY);
            if(Gear.state(stack,"Loaded")!=0 || ammo.contains(Content.item("icicle_ammo_charge")))return "icicle_ammo_charge";
            return ammo.contains(net.minecraft.world.item.Items.FIREWORK_ROCKET)?"rocket":"arrow";
        }
    }
    private record Progress(boolean brew) implements RangeSelectItemModelProperty {
        static final MapCodec<Progress> BREW=MapCodec.unit(new Progress(true)),PULL=MapCodec.unit(new Progress(false));
        @Override public MapCodec<Progress> type() {return brew?BREW:PULL;}
        @Override public float get(ItemStack stack,ClientLevel level,ItemOwner owner,int seed) {
            if(brew)return Mutations.stage(stack);
            return owner instanceof LivingEntity user?user.getTicksUsingItem()/(float)Gear.chargeTicks(stack,user):0;
        }
    }
    private record Definition(String item,ItemDisplayContext context,boolean active) implements SpecialModelRenderer.Unbaked<Frame> {
        static final MapCodec<Definition> CODEC=RecordCodecBuilder.mapCodec(instance->instance.group(
                Codec.STRING.fieldOf("item").forGetter(Definition::item),
                ItemDisplayContext.CODEC.fieldOf("context").forGetter(Definition::context),
                Codec.BOOL.fieldOf("active").forGetter(Definition::active)).apply(instance,Definition::new));
        @Override public MapCodec<Definition> type() {return CODEC;}
        @Override public SpecialModelRenderer<Frame> bake(SpecialModelRenderer.BakingContext baking) {
            return new Held(item.equals(Devices.SKULL)?SKULL:item,context,active);
        }
    }
    private static final class RigModel extends Model<float[]> {
        final VisualRig rig;
        RigModel(VisualRig rig) {super(rig.root,RenderTypes::entityCutout);this.rig=rig;}
        @Override public void setupAnim(float[] pose) {rig.restore(pose);}
    }
    static void clear() {
        holders.clear();
        barriers.clear();
        protectedOwners.clear();
        Held.armMotions.clear();
        Held.fanMotions.clear();
    }

    private static Identifier skin(String path) {
        return Content.id("textures/" + path + ".png");
    }

    private static Identifier texture(String key) {
        return switch (key) {
            case HEAT, COLD -> skin("block/" + key + "_off");
            case CLOUD -> skin("entities/mutating_overlay");
            case SKULL, BOMB, BONE -> skin("entities/mutant_wither_skeleton");
            case SLASH -> skin("entities/wither_slash_0");
            case SHIELD, ARM, FAN -> skin("item/" + key);
            case ROD -> skin("entities/rodling_hostile");
            case SPARK -> Identifier.withDefaultNamespace("textures/entity/shulker/spark.png");
            case SHELL -> skin("entities/mutant_shulker_bullet");
            case ROCK, RESPAWN -> skin("entities/mutant_husk");
            case SHARD, SPIKE, SNOW, ICE -> skin("entities/mutant_frozen_zombie");
            case BARRIER -> skin("entities/mutant_blaze_armoured");
            default -> throw new IllegalArgumentException("Missing equipment texture: " + key);
        };
    }

    private static HumanoidModel<HumanoidRenderState> armor(String key,EquipmentSlot slot) {
        boolean hog=key.equals("hog_helm");
        VisualRig r=new VisualRig(hog?"HogHelm":"MutantWitherSkeletonArmour");
        HumanoidModel<HumanoidRenderState> armor=new HumanoidModel<>(r.root);
        // 只绘制装备子件，屏蔽人形模型用于姿态计算的基础皮肤。
        for(var part:List.of(armor.head,armor.hat,armor.body,armor.leftArm,armor.rightArm,armor.leftLeg,armor.rightLeg))
            part.skipDraw=true;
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
    private static Identifier boneTexture() {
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
    private static final class TileState extends BlockEntityRenderState {
        net.minecraft.world.level.block.state.BlockState block;
        float age;
    }
    private static final class Machine implements BlockEntityRenderer<Devices.Tile,TileState> {
        private final RigModel mesh;
        private final String name;
        private final VisualRig rig;
        Machine(String key) {name=key;rig=model(key);mesh=new RigModel(rig);}
        @Override public AABB getRenderBoundingBox(Devices.Tile tile) {return new AABB(tile.getBlockPos()).inflate(.25,.9,.25);}
        @Override public TileState createRenderState() {return new TileState();}
        @Override public void extractRenderState(Devices.Tile tile,TileState out,float partial,Vec3 camera,
                                                  ModelFeatureRenderer.CrumblingOverlay breaking) {
            BlockEntityRenderer.super.extractRenderState(tile,out,partial,camera,breaking);
            out.block=tile.getLevel()==null?null:tile.getBlockState();
            out.age=out.block==null?0:tile.getLevel().getGameTime()%72000+partial;
        }
        @Override public void submit(TileState out,PoseStack poses,SubmitNodeCollector buffers,CameraRenderState camera) {
            var state=out.block;
            if(state==null)return;
            poses.pushPose();
            boolean on=state.hasProperty(BlockStateProperties.POWERED) && state.getValue(BlockStateProperties.POWERED);
            float age=on?out.age:0;
            rig.reset(age);
            Identifier texture;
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
            buffers.submitModel(mesh,rig.capture(null),poses,RenderTypes.entityCutout(texture),out.lightCoords,
                    OverlayTexture.NO_OVERLAY,-1,null,0,out.breakProgress);
            poses.popPose();
        }
    }

    private record Frame(float age,int clear,boolean using,int ticks,int left,boolean strangle,
                         float sinceSwitch,float sinceRelease,DyeColor dye) {}
    private static final class Held implements SpecialModelRenderer<Frame> {
        private final RigModel mesh;
        private final ItemDisplayContext mode;
        private final boolean active;
        private final String name;
        private final VisualRig rig;
        private HumanoidModel<?> worn;
        private final Map<DyeColor,Identifier> colors=new HashMap<>();
        private static final Map<Player,Map<ItemDisplayContext,Motion>> armMotions=new java.util.WeakHashMap<>();
        private static final Map<Player,Map<ItemDisplayContext,Motion>> fanMotions=new java.util.WeakHashMap<>();
        private static final class Motion {
            int switched=-100,released=-100;
            boolean using;
            int mode;
            Motion(int mode) {this.mode=mode;}
        }
        Held(String key,ItemDisplayContext mode,boolean active) {
            this.mode=mode;this.active=active;
            name=key;rig=model(key);
            mesh=new RigModel(rig);
            if(name.equals(SHIELD))for(DyeColor c:DyeColor.values())colors.put(c,skin("item/mutant_shulker_shield_"+c.getName()));
        }
        @Override public void getExtents(java.util.function.Consumer<org.joml.Vector3fc> out) {
            var poses=new PoseStack();
            rig.reset(0);
            transform(poses);
            if(name.equals(SKULL))skull(rig,poses,null,0);
            if(name.equals(BOMB))rig.bone("everything").uniformScale(1.25f);
            rig.root.getExtentsForGui(poses,out);
        }
        private boolean carried() {
            return mode.firstPerson() || mode==ItemDisplayContext.THIRD_PERSON_LEFT_HAND || mode==ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
        }
        @Override public Frame extractArgument(ItemStack stack) {
            var mc=Minecraft.getInstance();
            Player player=holders.getOrDefault(stack,mc.player);
            boolean carried=carried();
            boolean using=carried && player!=null && player.getUseItem()==stack;
            float partial=mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
            int now=player==null?0:player.tickCount;
            float age=now+partial;
            int clear=Gear.state(stack,"Clear");
            var motions=name.equals(ARM)?armMotions:fanMotions;
            Motion motion=carried && player!=null && (name.equals(ARM) || name.equals(FAN))?motions.computeIfAbsent(player,k->new java.util.EnumMap<>(ItemDisplayContext.class))
                    .computeIfAbsent(mode,k->new Motion(clear)):new Motion(clear);
            if(clear!=motion.mode) {motion.mode=clear;motion.switched=now;}
            if(carried) {
                if(motion.using && !using)motion.released=now;
                motion.using=using;
            }
            boolean animate=carried || name.equals(ARM) || name.equals(FAN);
            return new Frame(animate?age:0,clear,using,using?player.getTicksUsingItem():0,
                    using?UseAttack.shieldTicks(player):0,using && player.getPersistentData().getLongOr("StrangleUntil",0)>player.level().getGameTime(),
                    animate?age-motion.switched:0,animate?age-motion.released:0,name.equals(SHIELD)?Gear.shieldColor(stack):null);
        }
        private void transform(PoseStack poses) {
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
                case BARRIER -> {
                    poses.translate(.5,-.5,-.5);
                    float scale=active?.52f:.36f;
                    poses.scale(scale,scale,scale);
                    poses.translate(0,-11f/16,0);
                }
            }
        }
        @Override public void submit(Frame frame,PoseStack poses,SubmitNodeCollector buffers,int light,int overlay,boolean foil,int outline) {
            Identifier tex=texture(name);
            float age=frame.age,partial=age-(int)age;
            int clear=frame.clear;
            boolean using=frame.using,carried=carried();
            rig.reset(age);
            poses.pushPose();
            transform(poses);
            switch(name) {
                case BARRIER -> rig.play("IDLE",age);
                case SKULL -> {
                    if(mode==ItemDisplayContext.HEAD) {
                        poses.translate(.5,.9,.5);
                        poses.scale(-1.6f,-1.6f,1.6f);
                        if(worn==null)worn=armor(SKULL,EquipmentSlot.HEAD);
                        buffers.submitModelPart(worn.head,poses,RenderTypes.entityCutout(MASK_TEXTURE),light,overlay,null,foil,false,-1,null,outline);
                        poses.popPose();
                        return;
                    }
                    skull(rig,poses,null,0);tex=boneTexture();
                }
                case SHIELD -> {
                    tex=colors.getOrDefault(frame.dye,tex);
                    int left=frame.left;
                    if(left>0)rig.play("SHOOT",24-left+partial);
                }
                case BOMB -> {
                    tex=boneTexture();rig.play("GROUND",0);
                    rig.bone("everything").uniformScale(1.25f);
                }
                case FAN -> {
                    if(frame.sinceSwitch<7)rig.play(clear==1?"SWITCH_SUCK":"SWITCH_BLOW",frame.sinceSwitch);
                    else rig.wave((clear==1?"Suck":"Blow")+(using?"":"Idle"),1,1);
                }
                case ARM -> {
                    if(mode==ItemDisplayContext.GUI || mode==ItemDisplayContext.GROUND)rig.wave("Inventory",1,1);
                    else if(using && frame.ticks<8)rig.play("GRAB",frame.ticks+partial);
                    else if(using)rig.wave(frame.strangle?
                            "Strangle":"Grabbing",1,1);
                    else if(carried && frame.sinceRelease<8)rig.play("RELEASE",frame.sinceRelease);
                    else rig.wave(carried?"Standby":"Idle",1,1);
                }
            }
            var pose=rig.capture(null);
            buffers.submitModel(mesh,pose,poses,RenderTypes.entityCutout(tex),light,overlay,-1,null,outline,null);
            if(foil)buffers.submitModel(mesh,pose,poses,RenderTypes.entityGlint(),light,overlay,-1,null,0,null);
            poses.popPose();
        }
    }

    private static final class Flight extends ShulkerBulletRenderState {
        float age,width,height,velocity;
        int variant,progress,id;
        boolean fragment,ground,noGravity,firstPerson,husk,hasOwner;
        ItemStack item;
        Vec3 offset;
        Identifier texture;
        MutationLayer.Rays rays;
        BlockModelRenderState ice;
    }
    private static final class Missile extends EntityRenderer<Shot,Flight> {
        private final RigModel mesh;
        private static final BlockDisplayContext ICE_CONTEXT=BlockDisplayContext.create();
        private final String key;
        private final VisualRig rig;
        private final ShulkerBulletModel spark;
        private final Map<String,Identifier> skins=new HashMap<>();
        Missile(EntityRendererProvider.Context context,String key) {
            super(context);
            this.key=key;rig=model(key);mesh=rig==null?null:new RigModel(rig);
            spark=key.equals(SPARK)?new ShulkerBulletModel(context.bakeLayer(net.minecraft.client.model.geom.ModelLayers.SHULKER_BULLET)):null;
            shadowRadius=key.equals(BONE)?.25f:key.equals(BOMB)?.75f:key.equals(ICE)?.5f:0;
            if(key.equals(BONE))shadowStrength=.5f;
        }
        @Override protected int getBlockLightLevel(Shot s,net.minecraft.core.BlockPos pos) {
            return switch(key) {
                case ROD,BARRIER,SPARK,CLOUD -> 15;
                default -> super.getBlockLightLevel(s,pos);
            };
        }
        @Override protected AABB getBoundingBoxForCulling(Shot entity) {return entity.getBoundingBoxForCulling();}
        @Override public Flight createRenderState() {return new Flight();}
        private static <T extends LivingEntity,S extends LivingEntityRenderState> Identifier revived(
                LivingEntityRenderer<T,S,?> renderer,LivingEntity living) {
            @SuppressWarnings("unchecked") T mob=(T)living;
            return renderer.getTextureLocation(renderer.createRenderState(mob,0));
        }
        private Identifier textureFor(Shot s) {
            return switch(key) {
                case BOMB,BONE -> boneTexture();
                case ROD -> skin(s.fragment()?"entities/rodling":"entities/rodling_hostile");
                case ROCK -> s.variant()==1?skin("entities/mutant_husk_red_sand"):texture(key);
                case BARRIER -> Configs.blazeView.b("armoured_texture")?texture(key):skin("entities/mutant_blaze");
                case SLASH -> s.tickCount/5%2==1?SECOND_SLASH:texture(key);
                case RESPAWN -> skins.computeIfAbsent(s.summoned(),id->{
                    var location=Identifier.tryParse(id);
                    var type=location==null?null:net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getValue(location);
                    var mob=type==null?null:type.create(s.level(),net.minecraft.world.entity.EntitySpawnReason.LOAD);
                    if(mob instanceof LivingEntity living && Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(living)
                            instanceof LivingEntityRenderer<?,?,?> renderer)return revived(renderer,living);
                    return Identifier.withDefaultNamespace("textures/entity/zombie/zombie.png");
                });
                default -> texture(key);
            };
        }
        @Override public Vec3 getRenderOffset(Flight state) {
            return state.offset==null?super.getRenderOffset(state):state.offset;
        }
        @Override public void extractRenderState(Shot s,Flight out,float partial) {
            super.extractRenderState(s,out,partial);
            out.age=s.frame(partial);
            out.yRot=Mth.rotLerp(partial,s.yRotO,s.getYRot());
            out.xRot=Mth.lerp(partial,s.xRotO,s.getXRot());
            out.variant=s.variant();
            out.progress=s.progress();
            out.id=s.getId();
            out.velocity=(float)s.getDeltaMovement().horizontalDistance();
            out.fragment=s.fragment();
            out.ground=s.onGround();
            out.noGravity=s.isNoGravity();
            if(key.equals(BONE))out.item=s.getItem().copy();
            if(key.equals(RESPAWN))out.husk=s.summoned().equals("minecraft:husk");
            if(key.equals(SHELL) && s.variant()>0) {
                var rand=s.getRandom();
                double strength=s.variant()>1?.04:.02;
                out.offset=new Vec3(rand.nextGaussian()*strength,rand.nextGaussian()*strength,rand.nextGaussian()*strength);
            }
            if(key.equals(CLOUD))out.rays=MutationLayer.extractRays(s,partial);
            if(key.equals(ICE) || key.equals(BARRIER)) {
                var owner=s.getOwner();
                out.hasOwner=owner!=null;
                var e=owner==null?s:owner;
                out.width=e.getBbWidth();out.height=e.getBbHeight();
                var mc=Minecraft.getInstance();
                out.firstPerson=owner==mc.player && mc.options.getCameraType().isFirstPerson();
                if(key.equals(ICE)) {
                    out.ice=new BlockModelRenderState();
                    var ice=net.minecraft.world.level.block.Blocks.FROSTED_ICE.defaultBlockState()
                            .setValue(net.minecraft.world.level.block.FrostedIceBlock.AGE,Math.min(3,s.variant()));
                    mc.getBlockModelResolver().update(out.ice,ice,ICE_CONTEXT);
                }
            }
            if(rig!=null)out.texture=textureFor(s);
        }
        @Override public void submit(Flight s,PoseStack p,SubmitNodeCollector buffers,CameraRenderState camera) {
            float age=s.age;
            if(s.isInvisible || age<0 && (key.equals(SPIKE) || key.equals(RESPAWN)))return;
            p.pushPose();
            switch(key) {
                case CLOUD -> MutationLayer.rays(s.rays,p,buffers);
                case ICE -> {
                    float w=s.width+.6f,h=s.height+.4f;
                    p.translate(-w/2,-.2f,-w/2);p.scale(w,h,w);
                    s.ice.submit(p,buffers,s.lightCoords,OverlayTexture.NO_OVERLAY,s.outlineColor);
                    p.translate(1,1,1);p.scale(-1,-1,-1);
                    s.ice.submit(p,buffers,s.lightCoords,OverlayTexture.NO_OVERLAY,s.outlineColor);
                }
                case SPARK -> spark(s,p,buffers,age);
                default -> draw(s,p,buffers,s.lightCoords,age,s.partialTick,s.yRot,s.xRot);
            }
            p.popPose();
            super.submit(s,p,buffers,camera);
        }
        private void spark(Flight s,PoseStack p,SubmitNodeCollector buffers,float age) {
            var tex=texture(SPARK);
            p.translate(0,.15,0);
            p.mulPose(Axis.YP.rotationDegrees(Mth.sin(age*.1f)*180));
            p.mulPose(Axis.XP.rotationDegrees(Mth.cos(age*.1f)*180));
            p.mulPose(Axis.ZP.rotationDegrees(Mth.sin(age*.15f)*360));
            p.scale(-.5f,-.5f,.5f);
            buffers.submitModel(spark,s,p,spark.renderType(tex),LightCoordsUtil.FULL_BRIGHT,OverlayTexture.NO_OVERLAY,-1,null,s.outlineColor,null);
            p.scale(1.5f,1.5f,1.5f);
            buffers.submitModel(spark,s,p,RenderTypes.entityTranslucent(tex),LightCoordsUtil.FULL_BRIGHT,OverlayTexture.NO_OVERLAY,0x26ffffff,null,0,null);
        }
        private void draw(Flight s,PoseStack p,SubmitNodeCollector buffers,int light,float age,float partial,float yaw,float pitch) {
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
                    if(rock)rig.part("sandBlock").setRotation(t*600*s.velocity,Mth.HALF_PI,0);
                    else rig.part("snowBlock").setRotation(0,Mth.HALF_PI+t*100,t*400);
                }
                case SHARD -> {
                    p.mulPose(Axis.YP.rotationDegrees(yaw+180));
                    p.mulPose(Axis.XP.rotationDegrees(pitch));
                    p.translate(0,-.8,1);
                }
                case SLASH -> {
                    float size=s.variant==1?3:1;
                    p.scale(-size,-size,size);p.translate(0,-1.5,0);
                    rig.part("everything").setRotation(-pitch*Mth.DEG_TO_RAD,(yaw-180)*Mth.DEG_TO_RAD,0);
                }
                default -> {
                    float scale=1;
                    switch(key) {
                        case BARRIER -> {
                            if(s.hasOwner)scale=s.width+.4f;
                            if(s.firstPerson) {
                                int alpha=Math.round(255*Configs.blazeGearView.f("shields_first_person_opacity"));
                                color=(alpha<<24)|0xffffff;
                            }
                            rig.play("IDLE",age);
                            for(int i=0;i<4;i++)rig.part(i==0?"shield":"shield"+(i+1)).visible=i<s.progress;
                            light=LightCoordsUtil.FULL_BRIGHT;
                        }
                        case ROD -> {
                            int flags=s.variant;
                            boolean plain=(flags&1)==0;
                            MutantModels.rod(rig,(flags&2)!=0,(flags&4)!=0,2,plain);
                            p.mulPose(Axis.YP.rotationDegrees(s.id*500));
                            if(plain)scale=1.5f;
                            else if(s.fragment && s.ground)MutantModels.sit(rig,age);
                            else rig.play("PROJECTILE",0);
                            glow=true;
                        }
                        case BONE -> {
                            scale=1.2f;
                            var stack=s.item;
                            for(String n:List.of("limb","rib","head","pelvis","shoulderPad")) {
                                String item=n.equals("head")?"skull":n.equals("shoulderPad")?"shoulder_pad":n;
                                rig.part(n).visible=stack.is(Content.item("mutant_wither_skeleton_"+item));
                            }
                            rig.part("sword").visible=false;
                        }
                        case BOMB -> {
                            if(s.progress>0)rig.play("ACTIVATE",s.progress+partial);
                            else if(s.noGravity && age<10)rig.play("DEPLOY",age);
                            else rig.play("GROUND",0);
                            if(!s.noGravity) {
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
                        if(s.husk) {p.translate(0,-.1,0);p.scale(1.0625f,1.0625f,1.0625f);}
                    }
                }
            }
            var tex=s.texture;
            RenderType layer=color!=-1 || key.equals(SHELL) || key.equals(SHARD)?RenderTypes.entityTranslucent(tex):RenderTypes.entityCutout(tex);
            var pose=rig.capture(null);
            buffers.submitModel(mesh,pose,p,layer,light,OverlayTexture.NO_OVERLAY,color,null,s.outlineColor,null);
            if(glow)buffers.submitModel(mesh,pose,p,RenderTypes.entityTranslucentEmissive(tex),LightCoordsUtil.FULL_BRIGHT,
                    OverlayTexture.NO_OVERLAY,-1,null,0,null);
        }
    }
}
