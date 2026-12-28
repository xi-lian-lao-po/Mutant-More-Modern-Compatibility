package com.hp.mutantmorecompat;

import net.minecraft.core.UUIDUtil;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import static com.hp.mutantmorecompat.Content.*;
import static com.hp.mutantmorecompat.Mutant.*;

final class FireBrain extends Brain {
    private static final TagKey<EntityType<?>> IMMUNE=TagKey.create(Registries.ENTITY_TYPE,id("mutant_blaze_cant_heat"));
    private double side;
    private boolean reverse;
    private int avoiding;
    private Vec3 landing;
    FireBrain(Mutant m) {super(m);}
    void breakShield(BlazeShieldPart part) {
        m.shieldsMask(m.mask()&~(1<<part.slot));
        cool("shield"+part.slot,Math.max(1,i("shield_regenerate_speed")));
        sound("shieldbreak");
        world().sendParticles(FX.get("broken_mutant_blaze_shield").get(),part.getX(),part.getY()+.9,part.getZ(),20,.45,.65,.45,0);
        if(m.mask()==0) stun(false);
    }
    void stun(boolean returned) {
        if(!b("stunnable") || is("stun") || !m.isAlive()) return;
        land();
        start("stun",203);
        sound(returned?"stun_start":"stun_shields_break");
        state().putBoolean("ReturnedFireball",returned);
        for(int n=0;n<7;n++) cool("shield"+n,223);
    }
    private void land() {
        m.flag(AIR,false); m.setNoGravity(false);landing=null;
        cool("fly",i("fly_cooldown"));
    }
    private void flight(LivingEntity e) {
        if(e==null || ready("land")) {
            if(landing==null || m.tickCount%40==0) {
                int h=i("fly_land_search_range_horizontal"),v=i("fly_land_search_range_vertical");
                for(int k=0;k<12;k++) {
                    Vec3 p=floor(pos().add(between(-h,h),0,between(-h,h)),v);
                    if(p!=null && valid(p)) {landing=p;break;}
                }
            }
            if(landing==null || landing.distanceTo(pos())<1 || m.onGround()) {land();return;}
            m.setDeltaMovement(landing.subtract(pos()).normalize().scale(d("flying_movement_speed")));
            return;
        }
        Vec3 aim=e.position().subtract(pos()),axis=aim.multiply(1,0,1).normalize();
        double max=d("flying_sideways_speed");
        if(Math.abs(side)>=max || m.horizontalCollision) reverse=side>0;
        side=Math.clamp(side+(reverse?-1:1)*d("flying_sideways_change_speed"),-max,max);
        double speed=d("flying_movement_speed")*(aim.length()>d("fly_approach_target_min_distance")?1:aim.length()<d("fly_avoid_target_max_distance")?-1:0);
        double vertical=d("flying_vertical_speed");
        m.setDeltaMovement(axis.scale(speed).add(axis.z*side,Math.clamp((aim.y+d("fly_height"))*.15,-vertical,vertical),-axis.x*side));
    }
    private boolean cramped(Vec3 at) {
        return world().getBlockCollisions(m,new AABB(at,at).inflate(.95,0,.95).expandTowards(0,4.5,0)).iterator().hasNext();
    }
    @Override void passive(LivingEntity e) {
        if(!is("stun")) for(var part:m.getParts()) {
            if(m.sector(part.slot)) continue;
            String key="shield"+part.slot;
            if(state().getLongOr("Next_"+key,0)-world().getGameTime()==20) sound("reshield");
            if(ready(key)) {
                m.shieldsMask(m.mask()|1<<part.slot);
                fx("mutant_blaze_heal",part.position());
                if(i("shield_regenerate_speed")<20) sound("reshield");
            }
        }
        if(!is("stun") || t()>=153) {
            Heat.area(world(),box(),m,c,"",IMMUNE);
            if(b("heat_griefing") && roll(i("heat_griefing_chance"))) {
                int h=(int)d("heat_range"),v=(int)d("heat_range_y");
                Terrain.ignite(world(),m,m.blockPosition().offset(between(-h,h),between(-v,v),between(-h,h)));
            }
        }
        boolean low=cramped(pos());
        if(m.isCrouching()!=low) m.setPose(low?Pose.CROUCHING:Pose.STANDING);
        if(m.flag(AIR)) flight(e);
        else if(m.getDeltaMovement().y<0) m.setDeltaMovement(m.getDeltaMovement().multiply(1,.6,1));
        if(!is("") || m.flag(AIR) || m.tickCount%5!=0) return;
        if(low && b("avoids_corridors")) {
            for(int n=0;n<16;n++) {
                Vec3 goal=floor(pos().add(between(-10,10),2,between(-10,10)),6);
                if(goal!=null && !cramped(goal) && m.getNavigation().moveTo(goal.x,goal.y,goal.z,d("avoid_corridor_movement_speed_multiplier"))) {
                    cool("busy",10);return;
                }
            }
        }
        if(e==null || !b("avoids_target")) return;
        double dist=m.distanceTo(e);
        if(avoiding==0 && dist<=d("avoid_target_max_range")) avoiding=200;
        if(dist>=d("stop_avoiding_target_min_distance")) avoiding=0;
        if(avoiding>0) {
            avoiding-=5;
            var p=pos().add(pos().subtract(e.position()).normalize().scale(8));
            m.getNavigation().moveTo(p.x,p.y,p.z,d("avoid_target_movement_speed_multiplier"));
        }
    }
    @Override void approach(LivingEntity e,double distance) {
        if(!m.flag(AIR) && avoiding<=0 && ready("busy")) super.approach(e,distance);
    }
    @Override void choose(LivingEntity e,double distance) {
        if(!m.flag(AIR) && b("uses_fly") && (ready("fly") && visible(e) && ratio()*100<=i("fly_health_threshold") || e.getY()-m.getY()>=d("fly_below_target_start_distance"))) {
            start("rise",20);sound("start_flying");
            m.flag(AIR,true);m.setNoGravity(true);cool("land",i("stop_flying_time"));return;
        }
        if(distance<=4 && ready("heat") && visible(e)) {start("heat",36);sound("flare");}
        else if(available("fireball_attack")) {start("barrage",70);sound("prepare_shoot");}
        else if(available("rod_shot") && visible(e)) {
            start("rods",105);
            int count=world().getEntitiesOfClass(Mutant.class,box().inflate(50),v->v.kind().equals("rodling") && !v.isPet()).size();
            int slots=0;
            if(SUMMON.get() && count<=i("rodling_shot_max_nearby_rodlings")) {
                int amount=Math.min(13,i("rodling_shot_rodling_amount"));
                if(REINFORCEMENTS.get()>0) amount=Math.min(amount,REINFORCEMENTS.get()-count);
                for(int k=0;k<13 && amount>0;k++) if(rng.nextInt(13-k)<amount) {slots|=1<<k;amount--;}
            }
            state().putInt("Hatch",slots);
        }
    }
    boolean gear(String kind) {
        return ratio()*100<=i("rodling_shot_"+kind+"_rodlings_health_threshold") && rng.nextInt(100)<i("rodling_shot_shoot_"+kind+"_rodlings_chance");
    }
    private void wave(boolean full) {
        shake(.08f,25,20);fx("heat",pos());fx("shockwave",pos());
        for(var v:inside(box().inflate(full?d("stun_shockwave_range"):5))) {
            attack(v,power("stun_shockwave_damage")*(full?1:.25f),"",full?.55:.3,b("ignores_invulnerability_time"));
            v.igniteForSeconds(i(full?"stun_shockwave_fire_length":"rod_fire_length"));
            if(full) Shot.disable(v,i("stun_shockwave_disable_shield_length"));
        }
    }
    @Override void act(LivingEntity e,double distance) {
        int t=t();
        switch(m.action()) {
            case "stun" -> {
                if(t==20) {
                    for(var part:m.getParts()) if(m.sector(part.slot)) fx("broken_mutant_blaze_shield",part.position());
                    m.shieldsMask(0);
                }
                if(t==22) {sound(state().getBooleanOr("ReturnedFireball",false)?"stun_shields_break":"stun_start");shake(.08f,25,12);}
                if(t==135) fx("mutant_blaze_heal",pos());
                if(t==147) sound("stun_end");
                if(t==183) {wave(true);sound("flare");}
                if(done()) {sound("reshield");m.end(0);}
            }
            case "rise" -> {if(done()) m.end(0);}
            case "heat" -> {
                if(t==20) wave(false);
                if(done()) {cool("heat",100);m.end(0);}
            }
            case "barrage" -> {
                int shots=1+(ratio()*100<=i("fireball_attack_extra_fireballs_health_threshold_1")?2:0)
                        +(ratio()*100<=i("fireball_attack_extra_fireballs_health_threshold_2")?2:0);
                m.round(shots);
                if(t>=15 && (t-15)%5==0 && (t-15)/5<shots) fx("mutant_blaze_charge_shot",m.getEyePosition());
                if(e!=null && t>=40 && (t-40)%6==0 && (t-40)/6<shots) {sound("shoot");fire("mutant_blaze_fireball",e,.85f);}
                if(done()) finish("fireball_attack");
            }
            case "rods" -> {
                if(e!=null && t>=71 && t<=84) {
                    var rod=Shot.create(world(),"mutant_blaze_rod_projectile",m);
                    rod.setPos(pos().add(forward().scale(.5)).add(0,5.1,0));
                    rod.damage=power("rod_damage");
                    if((state().getIntOr("Hatch",0)&(1<<(t-71)))!=0) rod.rodling(gear("armoured"),gear("shielded"));
                    var aim=e.getEyePosition().subtract(rod.position());
                    rod.shoot(aim.x,aim.y,aim.z,1.8f,5);
                    sound("rodshot");world().addFreshEntity(rod);
                }
                if(done()) finish("rod_shot");
            }
            default -> m.end(0);
        }
    }
    @Override void death(int tick,DamageSource source) {
        if(tick>=20 && tick<180) {
            m.setNoGravity(true);m.setDeltaMovement(0,.05,0);
            if(tick%4==0) fx("mutant_blaze_charge_shot",m.getEyePosition());
        }
        if(tick>=180) m.setDeltaMovement(Vec3.ZERO);
        if(tick==180) {sound("flare");fx("mutant_blaze_charge_shot",m.getEyePosition());}
        if(tick!=200) return;
        sound("death");shake(.025f,25,33);wave(true);
        for(int layer=-2;layer<=2;layer++) {
            boolean pole=Math.abs(layer)==2;
            int count=pole?3:10;
            for(int n=0;n<count;n++) {
                var ball=Shot.create(world(),"mutant_blaze_fireball",m);
                ball.damage=power("fireball_damage");
                double a=2*Math.PI*n/count,r=pole?.5:1;
                ball.shoot(Math.cos(a)*r,layer*(pole?.625:.75),Math.sin(a)*r,1,0);
                world().addFreshEntity(ball);
            }
        }
        if(!loot()) return;
        boolean scatter=b("explode_into_parts") && !Configs.general.b("mutants_explode_into_parts_off");
        int amount=Math.max(0,i("part_amount")-i("rodling_part_amount"));
        if(scatter) Shot.scatter(world(),m,source,"mutant_blaze_part",amount);
        else for(int n=0;n<amount;n++) m.spawnAtLocation(world(),Items.BLAZE_POWDER);
        for(int n=0;n<i("rodling_part_amount");n++) {
            var hatch=Shot.create(world(),"mutant_blaze_rod_projectile",m).rodling(false,false);
            hatch.damage=power("part_collision_damage");
            if(m.killer()!=null) hatch.getPersistentData().store("Tamer",UUIDUtil.CODEC,m.killer());
            hatch.hatch(scatter);
        }
    }
}
