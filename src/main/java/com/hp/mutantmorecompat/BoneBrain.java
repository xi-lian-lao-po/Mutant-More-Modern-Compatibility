package com.hp.mutantmorecompat;

import net.minecraft.core.UUIDUtil;

import net.minecraft.core.BlockPos;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class BoneBrain extends Brain {
    BoneBrain(Mutant m) {
        super(m);
        if(b("walks_on_lava")) m.setPathfindingMalus(net.minecraft.world.level.pathfinder.PathType.LAVA,0);
    }
    @Override void passive(LivingEntity e) {
        if(is("lunging")) return;
        boolean low=!world().noCollision(m,new AABB(pos(),pos()).inflate(.62,0,.62).expandTowards(0,3.9,0)
                .move(m.getDeltaMovement().multiply(1,0,1)));
        Pose pose=low?Pose.CROUCHING:Pose.STANDING;
        if(m.getPose()!=pose) m.setPose(pose);
        slowSpeed("crouch",low || m.isInLava()?-d("crouching_movement_speed_decrease"):0);
        if(is("block") || is("stunned")) m.phase(2);
        else m.phase(low?1:0);
    }
    @Override void choose(LivingEntity e,double distance) {
        if(available("lunge") && (visible(e) && distance>=d("min_lunge_distance") || Math.abs(e.getY()-m.getY())>5)) {
            start("lunge",15);sound("doubleattack");
        } else if(!visible(e)) return;
        else if(within("wither_slash",distance) && distance>=d("min_wither_slash_distance")) {
            start("slash",70);sound("doubleattack");
        } else if(within("rib_crush",distance)) {
            start("rib",35);sound("doubleattack");
        } else if(within("melee_attack",distance)) {
            boolean chained=e.getUUID().equals(state().read("BladeTarget",UUIDUtil.CODEC).orElse(null))
                    && !ready("chain") && m.round()<3;
            m.round(chained?m.round()+1:1);
            boolean left=chained?!state().getBooleanOr("LeftBlade",false):rng.nextBoolean();
            state().putBoolean("LeftBlade",left);
            state().remove("BladeTarget");
            start(m.round()==3?"charge_slash":left?"attack_left":"attack_right",23);
            sound(m.round()==3?"doubleattack":"attack");
        } else if(within("wither_breath",distance) && box().intersects(e.getBoundingBox().move(m.getX()-e.getX(),0,m.getZ()-e.getZ()))) {
            start("breath",100);sound("doubleattack");
        }
    }
    @Override void act(LivingEntity e,double distance) {
        int t=t();
        switch(m.action()) {
            case "attack_left","attack_right","charge_slash","rib" -> {
                boolean rib=is("rib");
                String key=rib?"rib_crush":"melee_attack";
                if(is("charge_slash") && t<8) {
                    if(e!=null) m.face(e);
                    if(t%2==0) fx("wither_gas",m.getEyePosition().add(forward()));
                }
                if(!rib && t==8) sound("swoosh");
                if(t==(rib?18:10)) {
                    if(rib) sound("ribcrush");
                    if(visible(e) && distance<=d("max_"+key+"_damage_distance")) {
                        if(strike(e,key+"_damage",rib?"rib_crush":"",rib?.32:d("melee_attack_knockback"))) {
                            e.addEffect(new MobEffectInstance(MobEffects.WITHER,i(key+"_wither_length"),i(key+"_wither_level")));
                            m.leech(e,c.f(key+"_leech_amount"));
                            if(!rib) {
                                sound("sword");
                                if(is("charge_slash")) {
                                    sound("doublesword");
                                    shake(.055f,10,6);
                                } else {
                                    state().store("BladeTarget",UUIDUtil.CODEC,e.getUUID());
                                    cool("chain",m.duration()-t+i("melee_attack_cooldown")+20);
                                }
                            }
                        }
                        if(rib) Shot.disable(e,i("rib_crush_disable_shield_length"));
                    }
                }
                if(done()) {if(rib) varied(key); else finish(key);}
            }
            case "slash" -> {
                if(t==13 || t==24 || t==33 || t==48) {
                    sound("swoosh");
                    if(e!=null) {
                        var shot=Shot.create(world(),"wither_slash",m);
                        shot.strong=t==48;
                        shot.damage=power(shot.strong?"big_wither_slash_damage":"wither_slash_damage");
                        Vec3 aim=e.position().add(0,shot.strong?1.9:e.getBbHeight()*.5,0).subtract(shot.position());
                        shot.shoot(aim.x,aim.y,aim.z,2,0);
                        world().addFreshEntity(shot);
                        sound("fire_slash");
                    }
                }
                if(done()) varied("wither_slash");
            }
            case "breath" -> {
                if(e!=null && t<=20) m.face(e);
                if(t==20) sound("roar");
                Vec3 center=pos().add(forward().scale(8+m.getBbWidth()));
                if(t>20 && t<75) {
                    double reach=(t-20)*.035*(8+m.getBbWidth());
                    if(t%2==0) fx("wither_gas",pos().add(forward().scale(reach)).add(0,1.5,0));
                    for(var v:inside(new AABB(center,center).inflate(8,1,8).expandTowards(0,2,0))) {
                        if(m.distanceTo(v)>reach || !visible(v)) continue;
                        v.addEffect(new MobEffectInstance(MobEffects.BLINDNESS,i("wither_breath_blindness_length")));
                        v.addEffect(new MobEffectInstance(MobEffects.WITHER,i("wither_breath_wither_length"),i("wither_breath_wither_level")));
                        slow(v,"wither_breath");
                    }
                }
                if(t==75) {
                    var cloud=Shot.create(world(),"area_damage",m).area(4,16,16,0,3,200,0,0,false,false,0);
                    cloud.setPos(center);world().addFreshEntity(cloud);
                }
                if(done()) varied("wither_breath");
            }
            case "block" -> {
                if(t==20) {
                    sound("doublesword");shake(.15f,20,10);
                    double w=m.getBbWidth()*1.25;
                    Vec3 center=pos().add(forward().scale(w*2));
                    for(var v:inside(new AABB(center,center).inflate(w).expandTowards(0,m.getBbHeight()/2,0))) {
                        strike(v,"block_damage","",.48);slow(v,"block");
                    }
                    m.heal(12);
                }
                if(done()) m.end(0);
            }
            case "lunge" -> {
                if(done()) {
                    if(e==null) {finish("lunge");return;}
                    start("lunging",80);
                    shake(.1f,10,10);sound(m.surface("bigjump"));sound("swoosh");
                    Vec3 jump=e.position().subtract(pos()).multiply(.275,.15125,.275).add(0,.5,0);
                    m.setDeltaMovement(jump);
                }
            }
            case "lunging","lunge_land" -> {
                var velocity=m.getDeltaMovement();
                var sweep=box().expandTowards(velocity).inflate(.32);
                if(m.horizontalCollision || m.verticalCollision && velocity.y>0) {
                    var wall=box().move(forward().scale(.7));
                    long count=BlockPos.betweenClosedStream(wall).filter(p->!world().getBlockState(p).getCollisionShape(world(),p).isEmpty()).limit(4).count();
                    Terrain.skill(world(),m,wall,"lunge");
                    if(count>=4 && (is("lunging") || t<=10)) {
                        start("stunned",110);m.setDeltaMovement(Vec3.ZERO);sound(m.surface("bigland"));return;
                    }
                }
                if(is("lunging")) {
                    fx("dash",pos());
                    for(var v:inside(sweep)) if(m.hit.add(v.getId())) {
                        strike(v,"lunge_damage","",.48);Shot.disable(v,i("lunge_disable_shield_length"));
                        Gear.push(v,forward().scale(.16).add(0,.2,0));
                    }
                    if(e!=null && m.hit.contains(e.getId())) m.setDeltaMovement(velocity.add(0,-1,0));
                    else if(e!=null && m.getY()>e.getY()+2 && velocity.y>0) m.setDeltaMovement(velocity.multiply(1,0,1));
                    if(done() || t>2 && (m.onGround() || m.isInLava())) {
                        start("lunge_land",55);sound(m.surface("bigland"));sound("land_hit");shake(.075f,25,12);
                        fx("shockwave",pos());
                        for(var v:m.nearby(4)) Gear.push(v,v.position().subtract(pos()).normalize().scale(.4).add(0,.24,0));
                    }
                } else {
                    double speed=Math.clamp(1-(t-13)/20d,0,1);
                    if(speed>0 && floor(pos().add(forward().scale(2)),10)!=null) {
                        m.setDeltaMovement(forward().scale(speed).add(0,velocity.y,0));
                        if(t%2==0) fx("ground_trail",pos());
                    }
                    if(done()) finish("lunge");
                }
            }
            case "stunned" -> {if(done()) finish("lunge");}
            default -> m.end(0);
        }
    }
    @Override void death(int tick,DamageSource source) {
        if(tick!=5 || !loot()) return;
        if(!b("explode_into_parts") || Configs.general.b("mutants_explode_into_parts_off")) {
            Shot.scatter(world(),m,source,"mutant_wither_skeleton_parts",1);
            return;
        }
        shake(.035f,25,20);
        Shot.boneParts(world(),m);
    }
}
