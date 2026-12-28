package com.hp.mutantmorecompat;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import static com.hp.mutantmorecompat.Content.*;

final class SupportBrain extends Brain {
    private final LivingEntity[] targets=new LivingEntity[2];
    private boolean following;
    SupportBrain(Mutant m) {super(m);}
    @Override void spawn() {
        if(m.kind().endsWith("_turret")) {start("deploy",65);sound("deploy");}
        if(m.kind().equals("sentry_vine")) start("deploy",20);
    }
    private void lock() {
        m.setDeltaMovement(m.getDeltaMovement().multiply(0,1,0));
    }
    @Override void tick(LivingEntity e) {
        if(is("deploy")) {lock();if(done()) m.end(0);return;}
        switch(m.kind()) {
            case "mutant_shulker_trap" -> m.tickTrap(world());
            case "concoction_w" -> {
                if(m.owner!=null && world().getPlayerByUUID(m.owner) instanceof ServerPlayer p) Companion.follow(m,p);
                else {m.discard();return;}
                if(is("special")) {if(done()) m.end(0);}
                else if(m.getDeltaMovement().horizontalDistance()<=.1 && roll(250)) {start("special",30);sound("ambient");}
            }
            case "rodling" -> rod(e);
            case "mutant_shulker_turret" -> {
                if(Configs.shellGear.b("turret_locked_horizontal_movement")) lock();
                m.phase(m.cracks());
                turret(e);
            }
            case "sentry_vine" -> {
                if(Configs.jungleGear.b("vine_locked_horizontal_movement")) lock();
                if(is("")) {if(e!=null) choose(e,m.distanceTo(e));}
                else act(e,e==null?Double.POSITIVE_INFINITY:m.distanceTo(e));
            }
        }
    }
    private void rod(LivingEntity e) {
        boolean pet=m.isPet();
        String prefix=pet?"tamed_":"hostile_";
        m.phase(pet?1:0);
        m.syncOrders();
        boolean particles=state().getIntOr("particles",0)==0;
        if(particles && m.tickCount%4==0) {
            if(m.soul()) world().sendParticles(ParticleTypes.SOUL_FIRE_FLAME,m.getX(),m.getY(),m.getZ(),2,.12,.1,.12,.01);
            else fx("fire_trail",pos());
        }
        float remaining=state().getFloatOr("FoodHealing",0);
        if(remaining>0) {
            float step=Math.min(remaining,m.getMaxHealth()*i("tamed_fed_heal_percent")/100f/Math.max(1,i("tamed_heal_time")));
            m.heal(step);state().putFloat("FoodHealing",remaining-step);
        }
        double speed=m.getAttributeValue(Attributes.MOVEMENT_SPEED);
        if(pet && m.attackMode()==2) {
            m.setTarget(null);e=null;
            if(is("shoot")) m.end(0);
        }
        boolean sit=pet && m.followMode()==2;
        if(pet && m.owner!=null && world().getPlayerByUUID(m.owner) instanceof ServerPlayer p) {
            if(m.attackMode()!=2) m.defend(p);
            double distance=m.distanceTo(p);
            following=m.followMode()==0 && distance>d(following?"tamed_follow_owner_stop_max_distance":"tamed_follow_owner_start_min_distance");
            if(following) {
                Vec3 dest=p.getEyePosition().add(1,.25,0);
                if(distance>=15 && valid(dest)) m.setPos(dest);
                else m.setDeltaMovement(dest.subtract(pos()).normalize().scale(speed*d("tamed_follow_owner_movement_speed_multiplier")));
            }
        } else following=false;
        if(sit) m.setDeltaMovement(Vec3.ZERO);
        if(e!=null) {
            double distance=m.distanceTo(e);
            if(!sit && !following && (distance>d(pet?"tamed_follow_target_wanted_distance":"hostile_following_target_distance") || !visible(e)))
                m.setDeltaMovement(e.getEyePosition().subtract(pos()).normalize().scale(speed*d(prefix+"following_movement_speed_multiplier")));
            if(is("") && ready("shoot") && visible(e) && distance<=d(prefix+"shoot_max_distance")) {start("shoot",22);sound("charge_shot");}
        } else if(!sit && !following && m.tickCount%40==0)
            m.setDeltaMovement(rng.nextGaussian()*speed,rng.nextGaussian()*speed*.5,rng.nextGaussian()*speed);
        if(is("shoot")) {
            if(t()==5 && particles) fx("rodling_charge_shot",m.getEyePosition());
            if(t()==15 && e!=null) {sound("shoot");fire("rodling_fireball",e,.7f);}
            if(done() || e==null) {cool("shoot",20);m.end(0);}
        } else if(is("special")) {if(done()) m.end(0);}
        else if(e==null && roll(400)) start("special",30);
    }
    private void turret(LivingEntity bottom) {
        var cfg=Configs.shellGear;
        int cd=cfg.i("turret_shoot_cooldown");
        if(is("") && bottom!=null && ready("bottom") && visible(bottom)) {
            start("shoot",22);cool("bottom",cd);
        }
        if(is("shoot")) {
            if(t()==17 && bottom!=null) launch(bottom,.9,true);
            if(done()) m.end(0);
        }
        for(int n=0;n<2;n++) {
            LivingEntity v=targets[n];
            double range=m.getAttributeValue(Attributes.FOLLOW_RANGE);
            if(v!=null && (!v.isAlive() || !m.canAttack(v) || !visible(v) || m.distanceTo(v)>Math.min(range,20))) v=null;
            if(v==null && roll(20)) {
                var candidates=world().getEntitiesOfClass(LivingEntity.class,box().inflate(range,6,range),
                        enemy->m.canAttack(enemy) && m.distanceTo(enemy)<=range && visible(enemy) && m.autoTarget(enemy));
                if(!candidates.isEmpty()) v=candidates.get(rng.nextInt(candidates.size()));
            }
            targets[n]=v;
            double height=n==0?2.5:3.75;
            if(v!=null && ready("head"+n) && m.headFrame(n)>=22) {
                cool("head"+n,cd);m.fireHead(n);
            }
            m.trackHead(n,v,height);
            if(v!=null && m.headFrame(n)==17) launch(v,height,false);
        }
    }
    private void launch(LivingEntity e,double height,boolean big) {
        var key=big?"mutant_shulker_bullet":"custom_shulker_bullet";
        var shot=Shot.create(world(),key,m);
        shot.damage=m.power(Configs.shellGear.d(big?"turret_mutant_shulker_bullet_damage":"turret_shulker_bullet_damage")/STATS.get(m.kind()).damage());
        shot.setPos(pos().add(0,height,0));shot.target=e.getUUID();
        var aim=e.getEyePosition().subtract(shot.position());
        shot.shoot(aim.x,aim.y,aim.z,big?1:.2f,0);
        world().addFreshEntity(shot);
        Content.play(m,"entity.mutant_shulker.shoot");
    }
    @Override void choose(LivingEntity e,double distance) {
        if(!visible(e)) return;
        if(distance<=15 && ready("slam")) start("try_slam",41);
        else if(distance<=10 && ready("bite")) start("bite",40);
    }
    @Override void act(LivingEntity e,double distance) {
        var cfg=Configs.jungleGear;
        int t=t();
        if(is("bite")) {
            if(t==13) {
                var zone=Shot.create(world(),"area_damage",m).area(1,11,11,0,.5f,5,.5,.05,false,true,0)
                        .bypass(cfg.b("vine_ignores_invulnerability_time"));
                zone.setPos(pos().add(forward().scale(5)));zone.setYRot(m.aimYaw());
                zone.damage=m.power(cfg.d("vine_attack_damage")/STATS.get(m.kind()).damage());
                zone.getPersistentData().putBoolean("VineSweep",true);world().addFreshEntity(zone);
            }
            if(done()) {cool("bite",cfg.i("vine_attack_cooldown"));m.end(0);}
        } else if(is("try_slam")) {
            if(t>=17 && t<=24 && distance<=15 && visible(e)) {e.stopRiding();start("slam",36);}
            else if(done()) {cool("slam",cfg.i("vine_slam_cooldown"));m.end(0);}
        } else if(is("slam")) {
            if(e!=null) {
                if(t==2 || t==6 || t==9 || t==11 || t==15) {
                    var delta=pos().subtract(e.position()).multiply(1,0,1).normalize();
                    Gear.push(e,delta.scale(.4).add(0,t==6 || t==11?.7:-.8,0));
                }
                if(t==4 || t==10 || t==16) {
                    attack(e,m.power(cfg.d("vine_slam_damage")/STATS.get(m.kind()).damage()),"",0,cfg.b("vine_ignores_invulnerability_time"));
                    shake(.05f,10,6);
                }
            }
            if(done()) {cool("slam",cfg.i("vine_slam_cooldown"));m.end(0);}
        } else m.end(0);
    }
}
