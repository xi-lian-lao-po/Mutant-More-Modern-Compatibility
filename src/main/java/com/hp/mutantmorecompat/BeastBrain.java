package com.hp.mutantmorecompat;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.phys.Vec3;
import static com.hp.mutantmorecompat.Content.*;
import static com.hp.mutantmorecompat.Mutant.*;

final class BeastBrain extends Brain {
    BeastBrain(Mutant m) {super(m);}
    private float anger() {return state().getFloatOr("RageAmount",0);}
    private void rage(float value) {
        state().putFloat("RageAmount",value);m.anger(value);
        m.phase(value>=1?3:value>=.5?2:value>0?1:0);
        var attr=m.getAttribute(Attributes.MOVEMENT_SPEED);
        if(value==0) attr.removeModifier(id("enraged_speed"));
        else attr.addOrUpdateTransientModifier(new AttributeModifier(id("enraged_speed"),
                value*d("enraged_speed_multiplier"),AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
    }
    @Override void hurt(DamageSource source) {
        if(c!=Configs.hog) return;
        rage(Math.min(1,anger()+c.f("enrage_amount")));
        int remaining=(int)Math.max(0,state().getLongOr("Next_rage",0)-world().getGameTime());
        int duration=Math.min(i("max_enrage_duration"),remaining+i("enrage_duration"));
        cool("rage",duration);
        if(anger()>=1) {
            m.addEffect(new MobEffectInstance(RAGE,duration,2));
            if(source.getEntity() instanceof ServerPlayer p) Mutations.award(p,"enrage_mutant_hoglin","enraged");
        }
    }
    @Override float power(String key) {
        return (float)(super.power(key)*(1+anger()*d("enraged_damage_multiplier")));
    }
    private double force() {return Math.min(.58,.2*d("attack_knockback")*(1+anger()*d("enraged_knockback_multiplier")));}
    @Override void passive(LivingEntity e) {
        if(c==Configs.hog) {
            if(anger()>0 && ready("rage")) rage(Math.max(0,anger()-c.f("enrage_lower_speed")));
            else if(anger()>0 && !m.getAttribute(Attributes.MOVEMENT_SPEED).hasModifier(id("enraged_speed"))) rage(anger());
            return;
        }
        double recover=Math.clamp(d("revive_health")/STATS.get(m.kind()).hp(),.5,1);
        boolean broken=ratio()<.5f || m.flag(BROKEN) && ratio()<recover;
        if(m.flag(BROKEN)!=broken) {
            m.flag(BROKEN,broken);m.phase(broken?1:0);m.setNoGravity(!broken);
            if(broken) start("broken_wings",30);else m.end(0);
        }
        if(!broken && is("") && e==null && m.tickCount%30==0)
            m.setDeltaMovement(rng.nextGaussian()*.2,rng.nextDouble()*.25-.08,rng.nextGaussian()*.2);
        m.flag(AIR,!broken || !m.onGround());
    }
    @Override void choose(LivingEntity e,double distance) {
        if(c==Configs.phantom) {
            if(m.flag(BROKEN)) {
                if(distance<=3) start("bite",20);
                else if(m.onGround() && distance>6 && ready("hop")) {start("jump",24);cool("hop",60);}
            } else if(ready("dive") && visible(e) && m.getY()>e.getY()+4) start("dive",12);
            else start("orbit",40);
            return;
        }
        boolean behind=e.position().subtract(pos()).dot(Vec3.directionFromRotation(0,m.yBodyRot))<0;
        if(visible(e) && behind && b("uses_kick_attack") && ready("kick") && distance<=d("max_kick_attack_distance")) {
            start("kick",45);m.direction=Vec3.directionFromRotation(0,m.yBodyRot).scale(-1);
        } else if(available("charge")) {
            m.round((int)((1-ratio())*100/Math.max(1,i("lost_health_percent_for_bonus_charge"))));
            start("windup",26);
        } else if(available("stomp_attack") && ready("stomp")) start("stomp",50);
        else if(visible(e) && within("basic_attack",distance)) start("tusk",22);
    }
    private void quake(boolean death) {
        double range=d(death?"death_range":"stomp_attack_range")*(death?1:1+anger()*.2);
        shake(.15f,(int)range,6);fx("shockwave",pos());
        var block=world().getBlockState(m.blockPosition().below());
        if(!block.isAir()) world().sendParticles(new BlockParticleOption(ParticleTypes.BLOCK,block),m.getX(),m.getY()+.1,m.getZ(),32,2,.1,2,.15);
        for(var v:inside(box().inflate(range))) {
            if(!v.onGround() && !(v.isPassenger() && v.getVehicle().onGround())) continue;
            strike(v,death?"death_damage":"stomp_attack_damage","earthquake_attack",force());
            Gear.push(v,new Vec3(rng.nextGaussian()*.12,.26+anger()*.12,rng.nextGaussian()*.12));
        }
        Terrain.quake(world(),m,range,death,power(death?"death_falling_block_damage":"stomp_attack_falling_block_damage"));
    }
    @Override void act(LivingEntity e,double distance) {
        int t=t();
        if(c==Configs.phantom) {phantom(e,distance);return;}
        switch(m.action()) {
            case "tusk" -> {
                if(t==9 && e!=null && distance<=d("max_basic_attack_damage_distance")
                        && strike(e,"basic_attack_damage","",force())) Gear.push(e,new Vec3(0,.28,0));
                if(done()) finish("basic_attack");
            }
            case "windup" -> {
                if(t==25 && e!=null) m.face(e);
                if(done()) start("charge",30);
            }
            case "charge" -> {
                var speed=m.getAttributeValue(Attributes.MOVEMENT_SPEED)*(m.onGround()?1.25:.75);
                if(done() || m.onGround() && floor(pos().add(forward().scale(2)),10)==null) {
                    if(e!=null && m.round()>0) {m.round(m.round()-1);start("windup",26);}
                    else varied("charge");
                    return;
                }
                m.setDeltaMovement(forward().scale(speed).add(0,m.getDeltaMovement().y,0));
                if(t%2==0) fx("dash",pos());
                var sweep=box().expandTowards(m.getDeltaMovement()).inflate(.2);
                if(m.horizontalCollision && t%2==0) Terrain.skill(world(),m,sweep,"charge");
                for(var v:inside(sweep)) if(m.hit.add(v.getId())) {
                    strike(v,"charge_attack_damage","",force());
                    Shot.disable(v,i("charge_disable_shield_length"));
                }
            }
            case "stomp" -> {
                if(t==11 || t==26 || t==37) quake(false);
                if(done()) varied("stomp");
            }
            case "kick" -> {
                if(t==21) {
                    fx("ground_trail",pos().add(forward()));
                    for(var v:m.nearby(d("max_kick_attack_distance"))) if(v.position().subtract(pos()).dot(forward())>0) {
                        if(strike(v,"kick_attack_damage","",force())) {
                            slow(v,"kick");Gear.push(v,forward().scale(.17).add(0,.28,0));
                            if(v==e) cool("charge",0);
                        }
                        Shot.disable(v,i("kick_disable_shield_length"));
                    }
                }
                if(done()) finish("kick");
            }
            default -> m.end(0);
        }
    }
    private void phantom(LivingEntity e,double distance) {
        if(e==null) {m.end(0);return;}
        double speed=d("flying_movement_speed")*d("following_movement_speed_multiplier");
        switch(m.action()) {
            case "orbit" -> {
                double angle=(m.tickCount+m.getId())*.065,r=d("follow_target_wanted_distance");
                Vec3 goal=e.position().add(Math.cos(angle)*r,8+Math.sin(angle*2)*1.5,Math.sin(angle)*r);
                Vec3 seek=goal.subtract(pos()).normalize().scale(speed*2);
                m.setDeltaMovement(m.getDeltaMovement().lerp(seek,.35).add(0,m.horizontalCollision?.35:0,0));
            }
            case "dive" -> {if(done()) {start("diving",32);return;}}
            case "diving" -> {
                m.setDeltaMovement(e.getEyePosition().subtract(m.getEyePosition()).normalize().scale(speed*4));
                if(distance<3 || m.horizontalCollision || m.onGround() || done()) {
                    if(distance<3) attack(e,m.power(1),"",.35,b("ignores_invulnerability_time"));
                    start("dive_land",18);cool("dive",80);return;
                }
            }
            case "dive_land" -> m.setDeltaMovement(0,speed,0);
            case "jump" -> {if(t()==6) m.setDeltaMovement(forward().scale(speed*2).add(0,.43,0));}
            case "bite" -> {if(t()==9 && distance<=3.5) attack(e,m.power(1),"",.25,b("ignores_invulnerability_time"));}
        }
        if(done()) m.end(0);
    }
    @Override void death(int tick,DamageSource source) {
        if(c==Configs.hog && tick==65) quake(true);
    }
}
