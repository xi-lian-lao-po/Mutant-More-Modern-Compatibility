package com.hp.mutantmorecompat;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import static com.hp.mutantmorecompat.Mutant.*;

final class MutantModels extends EntityModel<ClientViews.State> implements net.minecraft.client.model.ArmedModel<ClientViews.State> {
    private final VisualRig rig;
    private static final class Aim {
        int tick=-2;
        float yaw,pitch,previousYaw,previousPitch;
        void step(int now,float y,float p) {
            if(now==tick)return;
            previousYaw=now==tick+1?yaw:y;
            previousPitch=now==tick+1?pitch:p;
            yaw=y;pitch=p;tick=now;
        }
    }
    private final java.util.Map<Mutant,Aim[]> turrets=new java.util.WeakHashMap<>();
    private MutantModels(String name) {this(new VisualRig(name));}
    private MutantModels(VisualRig rig) {super(rig.root);this.rig=rig;}
    static MutantModels create(String id) {
        return new MutantModels(switch(id) {
            case "mutant_husk" -> "MutantHusk";
            case "mutant_blaze" -> "MutantBlaze";
            case "mutant_wither_skeleton" -> "MutantWitherSkeleton";
            case "mutant_hoglin" -> "MutantHoglin";
            case "mutant_frozen_zombie" -> "MutantFrozenZombie";
            case "mutant_jungle_zombie" -> "MutantJungleZombie";
            case "mutant_shulker" -> "MutantShulker";
            case "mutant_phantom" -> "MutantPhantom";
            case "mutant_shulker_trap" -> "MutantShulkerTrap";
            case "mutant_shulker_turret" -> "MutantShulkerTurret";
            case "rodling" -> "Rodling";
            case "sentry_vine" -> "SentryVine";
            case "concoction_w" -> "ConcoctionW";
            default -> throw new IllegalArgumentException(id);
        });
    }
    private ModelPart part(String name) {return rig.part(name);}
    @Override public void translateToHand(ClientViews.State state,net.minecraft.world.entity.HumanoidArm arm,com.mojang.blaze3d.vertex.PoseStack stack) {
        boolean right=arm==net.minecraft.world.entity.HumanoidArm.RIGHT;
        String side=right?"right":"left";
        boolean bone=rig.type.equals("MutantWitherSkeleton"),husk=rig.type.equals("MutantHusk");
        root().translateAndRotate(stack);
        part("everything").translateAndRotate(stack);
        if(bone) {
            part("pelvis1").translateAndRotate(stack);
            part("pelvis2").translateAndRotate(stack);
            part("spine1").translateAndRotate(stack);
            part("spine2").translateAndRotate(stack);
            part("spine3").translateAndRotate(stack);
        } else {
            part("pelvis").translateAndRotate(stack);
            part("body").translateAndRotate(stack);
        }
        part(side+"Arm").translateAndRotate(stack);
        part(side+"ArmLower").translateAndRotate(stack);
        if(bone)part(side+"Hand").translateAndRotate(stack);
        stack.translate(right?.0625f:-.0625f,bone?-.5625f:husk?.4375f:.25f,bone?0:husk?-.125f:-.0625f);
    }
    private void look(String name,float yaw,float pitch) {
        ModelPart p=part(name);
        p.xRot+=pitch*Mth.DEG_TO_RAD;
        p.yRot+=Mth.wrapDegrees(yaw)*Mth.DEG_TO_RAD;
    }
    @Override public void setupAnim(ClientViews.State state) {
        rig.restore(state.bones);
        // 背包预览在提取之后才写入鼠标朝向。每次从同一份姿态补差，避免发光层重复偏转。
        if(state.lockedAim || state.yRot==state.extractedYaw && state.xRot==state.extractedPitch)return;
        String target=rig.type.equals("MutantHoglin")?"neck":"head";
        if(rig.bone(target)!=null)look(target,state.yRot-state.extractedYaw,state.xRot-state.extractedPitch);
    }
    void extract(Mutant m,ClientViews.State state) {
        state.extractedYaw=state.yRot;
        state.extractedPitch=state.xRot;
        state.lockedAim=m.kind().equals("mutant_shulker_trap") || m.kind().equals("mutant_shulker_turret") && m.aimedId()>=0;
        animate(m,state.walkAnimationPos,state.walkAnimationSpeed,state.ageInTicks,state.yRot,state.xRot);
        state.bones=rig.capture(state.bones);
    }
    private void animate(Mutant m,float walk,float stride,float age,float yaw,float pitch) {
        float partial=Mth.clamp(age-m.tickCount,0,1);
        // elapsed 从同步的动作开始刻计算，重复同名动作和中途追踪都无需本地计时器。
        String a=m.action();
        float t=Math.min(m.duration(),m.elapsed()+partial);
        rig.reset(age);
        rig.dying=a.equals("death") || a.equals("death_dance") || m.deathTime>0;
        if(rig.dying) {
            if(!a.equals("death_dance"))a="death";
            if(m.duration()<=0)t=m.deathTime+partial;
        }
        float speed=Math.max(stride*.25f,(float)m.getDeltaMovement().horizontalDistance());
        rig.ground=speed*3;
        rig.walk=walk/1200;
        switch(m.kind()) {
            case "mutant_blaze" -> blaze(m,a,t,partial,speed);
            case "mutant_wither_skeleton" -> skeleton(m,a,t,partial,stride);
            case "mutant_shulker" -> shell(m,a,t,speed);
            case "mutant_phantom" -> phantom(m,a,t,stride);
            case "mutant_husk","mutant_jungle_zombie","mutant_frozen_zombie","mutant_hoglin" -> walker(m,a,t,speed,stride,age);
            case "rodling" -> {
                rod(rig,m.helmet(),m.shields(),m.guard(),false);
                if(m.followMode()==2) sit(rig,age);
                else rig.play("IDLE",age,speed*7.5f);
                if(a.equals("shoot"))rig.play("SHOOT",t);
                if(a.equals("special"))rig.play("NOVELTY",t);
            }
            case "mutant_shulker_turret" -> {
                rig.play("IDLE",age);
                if(a.equals("deploy"))rig.play("DEPLOY",t);
                if(a.equals("shoot"))rig.play("BOTTOM_SHOOT",t);
                float body=Mth.rotLerp(partial,m.yBodyRotO,m.yBodyRot);
                Aim[] heads=turrets.computeIfAbsent(m,k->new Aim[]{new Aim(),new Aim(),new Aim()});
                if(m.aimedId()>=0) {
                    Aim base=heads[0];
                    base.step(m.tickCount,m.aimYaw(),m.aimPitch());
                    yaw=Mth.rotLerp(partial,base.previousYaw,base.yaw)-body;
                    pitch=Mth.lerp(partial,base.previousPitch,base.pitch);
                }
                for(int i=0;i<2;i++) {
                    int frame=m.headFrame(i);
                    if(frame<22)rig.play(i==0?"MIDDLE_SHOOT":"TOP_SHOOT",frame+partial);
                    var aim=m.headAim(i);
                    if(aim.z()!=0) {
                        Aim head=heads[i+1];
                        head.step(m.tickCount,aim.x(),aim.y());
                        look(i==0?"head2":"head3",Mth.rotLerp(partial,head.previousYaw,head.yaw)-body,
                                Mth.lerp(partial,head.previousPitch,head.pitch));
                    }
                }
            }
            case "mutant_shulker_trap" -> {
                if(!m.onGround() && m.phase()==1)rig.play("AIRBORNE",age);
                else if(a.equals("snap"))rig.play(Configs.shellGear.b(m.phase()==1?"trap_mutant_shulker_multiuse":"trap_player_multiuse")?"PLAYER_ACTIVATE":"ACTIVATE",t);
                else if(a.equals("vanish"))rig.play("VANISH",t);
                else rig.play("IDLE",age);
            }
            case "sentry_vine" -> {
                switch(a) {
                    case "deploy" -> rig.play("DEPLOY",t);
                    case "bite" -> rig.play("ATTACK",t);
                    case "try_slam" -> rig.play("TRY_SLAM",t);
                    case "slam" -> rig.play("SLAM",t);
                    default -> rig.wave("Idle",1,1);
                }
            }
            case "concoction_w" -> {
                rig.play("IDLE",age);
                if(m.flag(HEAD) || m.isPassenger())rig.play("SIT",0);
                else rig.play("WALK",walk,stride);
                if(a.equals("special"))rig.play("IDLE_RARE",t);
            }
        }
        if(a.equals("pull")) {
            float pull=Mth.sin(t*Mth.PI/20);
            pitch+=35*pull;
            if(rig.bone("rightArm")!=null)part("rightArm").xRot-=pull*1.25f;
            else root().xRot+=pull*.18f;
        }
        if(m.kind().equals("mutant_hoglin"))look("neck",yaw,pitch);
        else if(rig.bone("head")!=null && !m.kind().equals("mutant_shulker_trap"))look("head",yaw,pitch);
    }
    static void rod(VisualRig r,boolean helmet,boolean shields,int guard,boolean projectile) {
        r.part("projectile").visible=projectile;
        r.part("everything").visible=!projectile;
        for(String name:new String[]{"headArmour","rodArmour","rodArmour2","shieldArmour","shieldArmour2"})r.part(name).visible=helmet;
        r.part("shield1").visible=shields && guard>0;
        r.part("shield2").visible=shields && guard>1;
        r.part("rod1").visible=r.part("rod2").visible=!shields;
    }
    static void sit(VisualRig r,float age) {
        r.play("SIT",0);
        r.part("head").xRot+=(-15-VisualRig.cos(age/20,50,-3.5f,-50))*Mth.DEG_TO_RAD;
    }
    private void blaze(Mutant m,String a,float t,float partial,float speed) {
        rig.firing=a.equals("rods");
        if(a.equals("intro"))rig.play("INTRO",t,speed*15);
        else if(a.equals("stun"))rig.play("STUNNED",t,speed*15);
        else rig.play("IDLE",t,speed*15);
        if(m.isCrouching())rig.play("CROUCH",0);
        switch(a) {
            case "special" -> rig.play("NOVELTY",t);
            case "barrage" -> rig.play("SHOOT",t);
            case "rods" -> {rig.play("ROD_SHOT_KEYFRAME",t);rig.play("ROD_SHOT_MATH",t);}
            case "death" -> {rig.play("DEATH_KEYFRAME",t);rig.play("DEATH_MATH",t);}
            case "heat" -> part("coreParts").xScale=part("coreParts").yScale=part("coreParts").zScale=1+.5f*Mth.sin(t*Mth.PI/36);
            case "rise" -> part("rods").yRot+=Mth.TWO_PI*t/20;
        }
        ModelPart body=part("everything");
        if(m.flag(AIR))body.xRot+=Math.min(.35f,speed*.35f);
        body.y=24.016f+(body.y-24.016f)*1.5f;
        body.xScale*=1.5f;body.yScale*=1.5f;body.zScale*=1.5f;
        for(var piece:m.getParts()) {
            var guard=part("guard"+piece.slot);
            guard.visible=m.shieldActive(piece.slot);
            if(!guard.visible)continue;
            double angle=piece.angle(partial)-Math.toRadians(Mth.rotLerp(partial,m.yBodyRotO,m.yBodyRot));
            double radius=piece.slot<4?1.5:1.21875;
            guard.x=(float)(16*radius*Math.cos(angle));
            guard.z=(float)(-16*radius*Math.sin(angle));
            guard.y=(float)(16*(1.501-piece.offset(partial).y-.9375));
            guard.yRot=(float)(angle-Math.PI/2);
            guard.xRot=guard.zRot=0;
            guard.xScale*=1.5f;guard.yScale*=1.5f;guard.zScale*=1.5f;
        }
    }
    private static final class Gait {
        int tick=-2;
        float previousLeft,previousRight,left,right,distance,step;
    }
    private final java.util.Map<Mutant,Gait> legs=new java.util.WeakHashMap<>();
    private float leg(Mutant m,double side) {
        double yaw=Math.toRadians(m.yBodyRot);
        BlockPos pos=BlockPos.containing(m.getX()+side*Math.cos(yaw),m.getY(),m.getZ()+side*Math.sin(yaw));
        int solids=0;
        float height=-2;
        boolean found=false;
        for(int i=-2;i<2;i++) {
            var p=pos.above(i-1);
            var shape=m.level().getBlockState(p).getCollisionShape(m.level(),p);
            if(shape.isEmpty())continue;
            solids++;
            if(Math.abs(i)>=Math.abs(height))continue;
            var above=p.above();
            if(!m.level().getBlockState(above).getCollisionShape(m.level(),above).isEmpty())continue;
            height=i+(float)shape.max(Direction.Axis.Y)-1;
            found=true;
        }
        if(!found && solids>2)height=2;
        return Mth.clamp(height-(float)(m.getY()-pos.getY()),-.75f,1.5f)/1.2f;
    }
    private void skeleton(Mutant m,String a,float t,float partial,float stride) {
        if(m.isCrouching() || m.phase()==1)rig.play("CROUCHING_POSE",t);
        if(m.hurtTime>0 && !rig.dying)rig.play("HURT",10-m.hurtTime+partial);
        // 模型由多只生物共享，步幅和脚底高度按实体保存，每刻只查询一次地面。
        Gait gait=legs.computeIfAbsent(m,k->new Gait());
        if(gait.tick!=m.tickCount) {
            if(gait.tick+1!=m.tickCount)gait.distance=rig.walk;
            else gait.distance+=gait.step/300;
            gait.tick=m.tickCount;
            gait.step=(float)Math.hypot(m.getX()-m.xo,m.getZ()-m.zo);
            gait.previousLeft=gait.left;
            gait.previousRight=gait.right;
            if(m.onGround() && !rig.dying) {
                gait.left=Mth.lerp(.2f,gait.left,leg(m,-.75));
                gait.right=Mth.lerp(.2f,gait.right,leg(m,.75));
            } else gait.left=gait.right=0;
        }
        rig.ground=gait.step*3;
        rig.walk=gait.distance+partial*gait.step/300;
        if(m.onGround() && !rig.dying) {
            rig.left=Mth.lerp(partial,gait.previousLeft,gait.left);
            rig.right=Mth.lerp(partial,gait.previousRight,gait.right);
            rig.play("OFFSET_LEGS",t);
        }
        switch(a) {
            case "attack_left" -> rig.play("ATTACK_LEFT",t);
            case "attack_right" -> rig.play("ATTACK_RIGHT",t);
            case "charge_slash" -> {
                rig.play("ATTACK_RIGHT",t);
                part("rightArm").zRot+=.65f*Mth.sin(Math.min(t,8)*Mth.PI/8);
            }
            case "slash" -> rig.play("WITHER_SLASH",t);
            case "rib" -> rig.play("RIB_CRUSH",t);
            case "breath" -> rig.play("WITHER_BREATH",t);
            case "intro","block","lunge","lunging","lunge_land","stunned","death" -> rig.play(a.toUpperCase(java.util.Locale.ROOT),t);
            default -> {rig.play("IDLE",t,1-stride);rig.play("WALK",t,stride);}
        }
    }
    private void shell(Mutant m,String a,float t,float speed) {
        boolean closed=m.flag(CLOSED);
        switch(a) {
            case "special" -> rig.play(closed?"IDLE_RARE_IN_SHELL":"IDLE_RARE",t);
            case "volley" -> rig.play("SHOOT",t);
            case "volley_in_shell" -> rig.play("SHOOT_IN_SHELL",t);
            case "trap" -> rig.play("SUMMON_TRAPS",t);
            case "trap_in_shell" -> rig.play("SUMMON_TRAPS_IN_SHELL",t);
            case "bite" -> rig.play("BITE",t);
            case "crush" -> {
                rig.play("ANVIL_CRUSH",t);
                if(m.flag(CHARGED))part("box").xRot+=Mth.clamp((float)-m.getDeltaMovement().y,0,1)*.05f;
            }
            case "prepare_fly" -> rig.play("ENTER_SPIN",t);
            case "fly" -> rig.play("SPINNING",t);
            case "heal" -> rig.play("IDLE_IN_SHELL",t);
            case "turret" -> rig.play("SUMMON_TRAPS",t*50/36);
            case "intro" -> rig.play("IDLE_RARE",t);
            case "stunned" -> {rig.play("IDLE_IN_SHELL",t);part("box").zRot+=.17f*Mth.sin(t*.75f)*(1-t/60);}
            case "death" -> rig.play("DEATH",t);
            default -> {
                if(m.flag(AIR))rig.play("SPINNING",t);
                else if(closed || m.flag(ATTACHED))rig.play("IDLE_IN_SHELL",t);
                else if(speed>.01f)rig.play("WALK",t,speed*10);
                else rig.play("IDLE",t);
            }
        }
    }
    private void phantom(Mutant m,String a,float t,float stride) {
        boolean broken=m.flag(BROKEN);
        switch(a) {
            case "orbit" -> {rig.play("GLIDING",t,1-stride);rig.play("FLAPPING",t,stride);}
            case "dive" -> rig.play("DIVE",t*17.5f/12);
            case "diving" -> rig.play("DIVING",t);
            case "dive_land" -> rig.play("DIVE_LAND",t*40/18);
            case "death" -> rig.play(broken?"DEATH":"DEATH_FLYING",t*(broken?2.125f:3.5f));
            case "broken_wings" -> {rig.play("FALLING_DEAD",t,1-t/30);rig.play("IDLE",t,t/30);}
            case "jump" -> {
                if(t<7)rig.play("JUMP",t*15/7);
                else if(t<16)rig.play("JUMPING",t);
                else rig.play("LAND",(t-16)*2.5f);
            }
            case "bite" -> rig.play("BITE",t);
            default -> {
                if(broken) {rig.play("IDLE",t,1-stride);rig.play("WALK",t,stride);}
                else rig.play(m.getDeltaMovement().y>0?"FLAPPING":"GLIDING",t);
            }
        }
    }
    private void walker(Mutant m,String a,float t,float speed,float stride,float age) {
        boolean hog=rig.type.equals("MutantHoglin"),jungle=rig.type.equals("MutantJungleZombie");
        if(rig.type.equals("MutantHusk")) {
            part("sandBlock").visible=a.equals("boulder");
            part("cacti").visible=part("cactus4").visible=part("cactus5").visible=Configs.huskView.b("cacti");
        }
        if(rig.type.equals("MutantFrozenZombie")) {
            part("projectile").visible=a.equals("icicles");
            part("snowBlock").visible=a.equals("snowball");
            if(m.flag(STORM))part("iceSpikes").y+=.35f*Mth.sin(age*.5f);
        }
        if(m.flag(DOWN) && !rig.dying)a="revive";
        switch(a) {
            case "death" -> rig.play(hog?"DEATH":"DOWN",t);
            case "death_dance" -> rig.play("DANCE",t);
            case "revive" -> rig.play("DOWN",t);
            case "intro" -> rig.play("INTRO",t);
            case "special" -> rig.play("NOVELTY",t);
            case "tusk","slam","smash" -> rig.play("ATTACK",t);
            case "punch" -> rig.play(jungle?"PUNCH":"TRAP",t);
            case "roar","storm" -> rig.play("ROAR",t);
            case "boulder" -> rig.play("THROW_SAND",t);
            case "geyser" -> rig.play("GEYSER",t);
            case "jump" -> rig.play("JUMP",t);
            case "airborne" -> {if(jungle)rig.play("JUMP",20);else rig.wave("Jumping",1,1);}
            case "jump_slam" -> rig.play("SLAM",t);
            case "icicles" -> rig.play("THROW",t);
            case "spikes" -> rig.play("ICICLES",t);
            case "snowball" -> rig.play("SNOW_THROW",t);
            case "try_grab" -> rig.play("TRY_CHOKE",t);
            case "grab" -> rig.play("CHOKE",t);
            case "try_whip" -> rig.play("TRY_SLAM",t);
            case "whip" -> rig.play("SLAM",t);
            case "vine_low" -> rig.play("LOW_ATTACK_SLOWED",t);
            case "vine_high" -> rig.play("HIGH_ATTACK_SLOWED",t);
            case "rest" -> rig.wave("Resting",1,1);
            case "recover" -> rig.play("STOP_RESTING",t);
            case "windup" -> rig.play("PREPARE_CHARGE",t*35/26);
            case "charge" -> rig.wave("Charging",speed*8,1);
            case "stomp" -> rig.play("STOMP",t);
            case "kick" -> rig.play("KICK",t);
            default -> {
                rig.wave("Idle",1,1-stride);
                rig.wave("Walk",Math.min(Math.max(speed,(float)m.getDeltaMovement().length())*50,8),stride);
            }
        }
    }
}
