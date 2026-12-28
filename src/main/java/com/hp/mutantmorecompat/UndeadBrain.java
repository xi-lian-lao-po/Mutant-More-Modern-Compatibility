package com.hp.mutantmorecompat;

import net.minecraft.core.UUIDUtil;

import java.util.List;
import java.util.Set;
import java.util.ArrayList;
import java.util.HashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import static com.hp.mutantmorecompat.Content.*;
import static com.hp.mutantmorecompat.Mutant.*;

final class UndeadBrain extends Brain {
    private static final TagKey<EntityType<?>> COLD_SAFE=TagKey.create(Registries.ENTITY_TYPE,id("unaffected_by_snowstorms"));
    private static final TagKey<EntityType<?>> STORM_SAFE=TagKey.create(Registries.ENTITY_TYPE,id("unaffected_by_mutant_frozen_zombie_snowstorms"));
    private static final TagKey<Item> WARM=TagKey.create(Registries.ITEM,id("resists_mutant_frozen_zombie_snowstorms"));
    private final List<Shot> geysers=new ArrayList<>();
    private int airborne;
    UndeadBrain(Mutant m) {super(m);}
    @Override void spawn() {
        if(c==Configs.husk && world().getBlockState(m.blockPosition().below()).is(Terrain.RED)) m.color("red_sand");
    }
    @Override void passive(LivingEntity e) {
        if(c==Configs.husk && !is("boulder") && m.skin().isEmpty() && m.onGround() && world().getBlockState(m.blockPosition().below()).is(Terrain.RED)) m.color("red_sand");
        if(m.stormTicks>0 && c==Configs.frost) {
            double range=d("roar_snowstorm_range"),height=d("roar_snowstorm_range_y");
            if(m.tickCount%10==0) fx("snowstorm",pos());
            for(var v:inside(box().inflate(range,height,range))) {
                if(v.getType().builtInRegistryHolder().is(COLD_SAFE) || v.getType().builtInRegistryHolder().is(STORM_SAFE)) continue;
                boolean warm=false;
                for(var slot:Content.ARMOR_SLOTS) if(v.getItemBySlot(slot).is(WARM)) {warm=true;break;}
                if(warm) continue;
                Heat.freeze(v,i("roar_snowstorm_freeze_speed"),i("roar_snowstorm_max_freeze_amount"));
            }
            if(b("snowstorm_griefing")) Terrain.snow(world(),m,(int)range,(int)height);
            m.stormTicks--;
        }
        m.flag(STORM,m.stormTicks>0);
    }
    @Override void choose(LivingEntity e,double distance) {
        if(c==Configs.husk) {
            if(visible(e) && within("punch_attack",distance)) start("punch",55);
            else if(available("roar") && visible(e) && !hasReinforcements()) {start("roar",120);sound("roar");}
            else if(visible(e) && within("geyser_attack",distance)) {start("geyser",70);sound("geyser_warn");airborne=0;geysers.clear();}
            else if(visible(e) && within("basic_attack",distance)) {start("slam",26);sound("attack");}
            else if(visible(e) && within("sand_throw",distance) && distance>=d("min_sand_throw_distance")) {
                start("boulder",47);
                var sand=BlockPos.containing(pos().add(forward().scale(3))).below();
                m.color(world().getBlockState(sand).is(Terrain.RED)?"red_sand":"");
                sound("attack");
            }
        } else if(c==Configs.frost) {
            if(visible(e) && b("uses_ice_smash") && (state().getBooleanOr("WantsIceSmash",false) || e.isFullyFrozen() && distance<15 && ready("ice_smash"))) {
                state().remove("WantsIceSmash");start("jump",7);
            } else if(visible(e) && within("melee_attack",distance)) start("smash",32);
            else if(available("roar") && visible(e)) start("storm",120);
            else if(visible(e) && e.canFreeze() && available("snow_throw")) start("snowball",62);
            else if(m.stormTicks<=0 && visible(e) && within("icicle_slam",distance)) start("spikes",70);
            else if(m.stormTicks<=0 && visible(e) && within("icicle_throw",distance) && distance>=d("min_icicle_throw_distance")) {
                start("icicles",42);
                m.round(Math.max(1+(int)((1-ratio())*4),1+m.revives*i("lost_life_thrown_icicle_bonus")));
            }
        } else if(state().getIntOr("Misses",0)>=3+m.revives) {
            state().remove("Misses");start("rest",60);
        } else if(visible(e) && within("strangle_attack",distance)) start("try_grab",35);
        else if(visible(e) && within("slam_attack",distance)) start("try_whip",30);
        else if(visible(e) && within("punch_attack",distance)) {start("punch",25);m.round(1);}
        else if(b("uses_jump") && m.onGround() && (distance>=d("min_jump_distance") || Math.abs(m.getY()-e.getY())>=d("min_jump_distance_y"))) start("jump",20);
        else if(visible(e) && within("vine_attack",distance)) start(rng.nextBoolean()?"vine_low":"vine_high",30);
    }
    private boolean hasReinforcements() {
        if(!ready("check_reinforcements")) return true;
        boolean alive=!world().getEntitiesOfClass(Mob.class,box().inflate(64),v->v.isAlive()
                && m.getUUID().equals(v.getPersistentData().read("Summoner",UUIDUtil.CODEC).orElse(null))).isEmpty();
        if(alive) cool("check_reinforcements",20);
        return alive;
    }
    private void summonDead() {
        if(!SUMMON.get()) return;
        int range=i("roar_summon_zombies_range"),count=between(i("roar_min_summoned_zombies"),i("roar_max_summoned_zombies"));
        for(int n=0;n<count;n++) {
            Vec3 at=floor(pos().add(between(-range,range),2,between(-range,range)),8);
            if(at==null) continue;
            var shot=Shot.create(world(),"zombie_resurrection",m).delay(rng.nextInt(100)).summon(c.text("roar_summoned_zombie_type"));
            shot.setPos(at);world().addFreshEntity(shot);
        }
    }
    private void wave(boolean geyser) {
        int count=i(geyser?"geyser_attack_shockwave_length":"basic_attack_shockwave_length");
        Set<Integer> linked=new HashSet<>();
        for(int n=0;n<count;n++) {
            var p=floor(pos().add(forward().scale(2+n*2.5)),5);
            if(p==null) continue;
            float size=geyser?2.5f:3.5f;
            var zone=Shot.create(world(),"area_damage",m).delay(n*(geyser?1:2)).link(linked).bypass(b("ignores_invulnerability_time"))
                    .area(geyser?2:1,size,size,0,geyser?12:.4f,geyser?25:5,geyser?0:Math.min(.55,d("basic_attack_knockback")),geyser?.8:.05,false,true,0);
            zone.setPos(p);zone.setYRot(m.aimYaw());zone.damage=power(geyser?"geyser_attack_damage":"basic_attack_damage");
            if(geyser) geysers.add(zone);
            world().addFreshEntity(zone);
        }
    }
    private void hunger(LivingEntity v,String prefix) {
        if(strike(v,prefix+"_damage","",.4)) v.addEffect(new MobEffectInstance(MobEffects.HUNGER,i(prefix+"_hunger_length"),i(prefix+"_hunger_level")));
        Shot.disable(v,i(prefix+"_disable_shield_length"));
    }
    private void throwAt(LivingEntity e,String type,float speed,double arc) {
        var ball=Shot.create(world(),type,m);
        var aim=e.getEyePosition().subtract(ball.position());
        ball.target=e.getUUID();
        if(c==Configs.husk) {
            ball.damage=power("sand_boulder_damage");
            ball.getPersistentData().putBoolean("RedSand",m.skin().equals("red_sand"));
        }
        ball.shoot(aim.x,aim.y+aim.horizontalDistance()*arc,aim.z,speed,c==Configs.husk?1.5f:0);
        world().addFreshEntity(ball);
    }
    private void husk(LivingEntity e,double distance) {
        int t=t();
        switch(m.action()) {
            case "slam" -> {
                if(t==15) {sound("thud");wave(false);shake(.08f,20,10);}
                if(done()) finish("basic_attack");
            }
            case "punch" -> {
                if(t==22) {
                    sound("punch");shake(.1f,15,8);
                    var center=pos().add(forward().scale(3));
                    for(var v:inside(new AABB(center,center).inflate(2.5))) hunger(v,"punch_attack");
                    if(b("punch_attack_griefing")) Terrain.sand(world(),m,BlockPos.containing(center).below(),2);
                    fx("sand",center);
                }
                if(done()) finish("punch_attack");
            }
            case "boulder" -> {
                if(t==26 && e!=null) {sound("sand_throw");throwAt(e,"sand_boulder",1,.1);}
                if(done()) varied("sand_throw");
            }
            case "roar" -> {
                if(t==17) {
                    double r=d("roar_damage_range");
                    for(var v:inside(box().inflate(r,r/2,r))) strike(v,"roar_damage","",.3);
                    shake(.1f,25,20);summonDead();state().putLong("SandCenter",m.blockPosition().below().asLong());
                }
                if(t>=17 && t-17<=d("roar_quicksand_range") && b("roar_attack_griefing") && state().contains("SandCenter"))
                    Terrain.ring(world(),m,BlockPos.of(state().getLongOr("SandCenter",0)),t-17);
                if(done()) varied("roar");
            }
            case "geyser" -> {
                if(t==32) sound("geyser_vocal");
                if(t==33) {shake(.15f,25,20);wave(true);}
                if(e!=null && (airborne>0 || geysers.stream().anyMatch(s->s.hitSuccessfully(e))) && ++airborne>=10 && !e.onGround()) {
                    geysers.clear();sound("grunt");start("jump",7);
                } else if(done()) {geysers.clear();varied("geyser_attack");}
            }
            default -> m.end(0);
        }
    }
    private void spikes() {
        for(int wave=0;wave<2;wave++) for(int ray=0;ray<20;ray++) {
            var dir=Vec3.directionFromRotation(0,m.yBodyRot+ray*18+(wave==0?17:8));
            for(int n=0;n<i("icicle_slam_icicle_row_length");n++) {
                var p=pos().add(dir.scale(3+n*(wave==0?1.8:1.4)));
                if(!world().hasChunkAt(BlockPos.containing(p))) break;
                var spike=Shot.create(world(),"icicle_spike",m).delay((wave==0?10:80)+n/2);
                spike.setPos(p);spike.damage=power("icicle_slam_icicle_damage");world().addFreshEntity(spike);
            }
        }
    }
    private void smash(LivingEntity v) {
        boolean frozen=b("uses_ice_smash") && (v.isFullyFrozen() || v.getPersistentData().read("MutantIce",UUIDUtil.CODEC).isPresent() || is("jump_slam"));
        if(frozen) {
            Shot.disable(v,i("ice_smash_disable_shield_length"));
            strike(v,"ice_smash_damage","",.38);
            for(var ice:world().getEntitiesOfClass(Shot.class,v.getBoundingBox(),s->s.kind.equals("ice_cube") && s.getOwner()==v)) ice.discard();
            v.removeEffect(FREEZE);v.setTicksFrozen(0);v.setIsInPowderSnow(false);
            cool("ice_smash",40);
        } else if(strike(v,"melee_attack_damage","",.3)) {
            var old=v.getEffect(FREEZE);
            v.addEffect(new MobEffectInstance(FREEZE,i("melee_attack_freezing_length")+(old==null?0:old.getDuration()),i("melee_attack_freezing_level")));
        }
    }
    private void frost(LivingEntity e,double distance) {
        int t=t();
        switch(m.action()) {
            case "smash" -> {
                if(t==15) {
                    shake(.15f,10,13);
                    for(var v:inside(box().move(forward().scale(2)).inflate(1.6))) if(v!=e) smash(v);
                    if(e!=null && distance<=d("max_melee_attack_distance")+1) smash(e);
                }
                if(done()) finish("melee_attack");
            }
            case "storm" -> {
                if(t==20) {
                    m.stormTicks=i("roar_snowstorm_duration");m.flag(STORM,true);
                    if(!hasReinforcements()) summonDead();
                    shake(.12f,25,20);
                }
                if(done()) varied("roar");
            }
            case "snowball" -> {
                if(t==42 && e!=null) throwAt(e,"giant_snowball",2,.2);
                if(done()) finish("snow_throw");
            }
            case "spikes" -> {
                if(t==34) {spikes();shake(.12f,25,20);}
                if(done()) varied("icicle_slam");
            }
            case "icicles" -> {
                if(t==23 && e!=null) for(int n=0;n<m.round();n++) {
                    var spike=Shot.create(world(),"thrown_icicle",m);
                    spike.damage=power("thrown_icicle_damage");
                    var aim=e.getEyePosition().subtract(spike.position());
                    spike.shoot(aim.x,aim.y+aim.horizontalDistance()*.2,aim.z,1.6f,4*(m.round()-1));
                    world().addFreshEntity(spike);
                }
                if(done()) finish("icicle_throw");
            }
            default -> m.end(0);
        }
    }
    private void leap(LivingEntity e,double distance) {
        if(is("jump")) {
            if(t()==5 && e!=null) m.setDeltaMovement(e.position().subtract(pos()).multiply(.175,.1,.175).add(0,c==Configs.frost?.6:0,0));
            if(done()) start("airborne",60);
        } else if(is("airborne")) {
            if(distance<=3) start("jump_slam",12);
            else if(done() || t()>10 && m.onGround()) {
                if(c==Configs.husk) varied("geyser_attack");else m.end(0);
            }
        } else {
            if(t()==2 && e!=null && distance<5) {
                if(c==Configs.husk) hunger(e,"geyser_attack_slam");else smash(e);
                Gear.push(e,new Vec3(0,-.5,0));m.setDeltaMovement(0,-.6,0);shake(.09f,16,12);
            }
            if(done()) {if(c==Configs.husk) varied("geyser_attack");else m.end(0);}
        }
    }
    private void cloud(boolean death) {
        var cloud=Shot.create(world(),"area_damage",m);
        cloud.setPos(pos());
        cloud.damage=power(death?"death_poison_cloud_damage":"jump_poison_cloud_damage");
        cloud.delay(death?10:0).area(3,0,death?30:5,death?.3f:.2f,death?5:1.5f,80,0,0,true,false,0);
        if(m.getTeam()!=null) world().getScoreboard().addPlayerToTeam(cloud.getScoreboardName(),m.getTeam());
        world().addFreshEntity(cloud);
    }
    private void poison(LivingEntity e,String prefix) {
        e.addEffect(new MobEffectInstance(MobEffects.POISON,i(prefix+"_poison_length"),i(prefix+"_poison_level")));
    }
    private void fist(LivingEntity e) {
        if(strike(e,"punch_attack_damage","",.18)) poison(e,"punch_attack");
        Shot.disable(e,i("punch_attack_disable_shield_length"));
    }
    private void record(boolean success) {state().putInt("Misses",success?0:state().getIntOr("Misses",0)+1);}
    private void jungle(LivingEntity e,double distance) {
        int t=t();
        switch(m.action()) {
            case "rest" -> {if(done()) start("recover",25);}
            case "recover" -> {if(done()) m.end(0);}
            case "jump" -> {
                if(t==8 && e!=null) {
                    var delta=e.position().subtract(pos());
                    cloud(false);m.setDeltaMovement(delta.multiply(.15,0,.15).add(0,.6+Math.clamp(delta.y*.075,0,10),0));
                }
                if(t>8 && m.horizontalCollision) Terrain.skill(world(),m,box().expandTowards(m.getDeltaMovement()),"jump");
                if(done()) start("airborne",100);
            }
            case "airborne" -> {
                if(m.onGround() || done()) {cloud(false);m.end(0);}
                else if(m.horizontalCollision) Terrain.skill(world(),m,box().expandTowards(m.getDeltaMovement()),"jump");
            }
            case "punch" -> {
                if(t>=11 && t<=16) {
                    m.setDeltaMovement(forward().scale(.5).add(0,m.getDeltaMovement().y,0));
                    if(e!=null && distance<=d("max_punch_attack_damage_distance") && m.hit.add(e.getId())) fist(e);
                }
                if(t==24 && e!=null && m.hit.contains(e.getId()) && m.round()<5) {m.round(m.round()+1);start("punch",25);}
                else if(done()) finish("punch_attack");
            }
            case "try_grab","try_whip" -> {
                boolean choke=is("try_grab");
                String key=choke?"strangle_attack":"slam_attack";
                if(t<= (choke?11:6) && e!=null) m.face(e);
                if(t>=(choke?17:19) && t<=(choke?26:21) && visible(e) && distance<=d("max_"+key+"_grab_distance")
                        && e.position().subtract(pos()).normalize().dot(forward())>.7) {
                    e.stopRiding();record(true);start(choke?"grab":"whip",80);
                } else if(done()) {record(false);varied(key);}
            }
            case "grab" -> {
                if(e!=null && t<65) {
                    Vec3 to=pos().add(forward().scale(2.5)).add(0,2,0).subtract(e.position());
                    Gear.push(e,to.normalize().scale(Math.min(.55,to.length()*.25)).subtract(e.getDeltaMovement().scale(.45)));
                    e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,20,255,false,false,false));
                    if(t%3==0) shake(.05f,4,10);
                    if(!e.isBlocking() || m.tickCount%10==0) attack(e,e.isBlocking()?m.power(1):power("strangle_attack_damage"),"strangle",0,false);
                }
                if(t==65 && e!=null) {poison(e,"strangle_attack");Gear.push(e,forward().scale(.46).add(0,.21,0));}
                if(done() || e==null) varied("strangle_attack");
            }
            case "whip" -> {
                if(e!=null && t<45) {
                    boolean down=t==9 || t==19 || t==30 || t==41;
                    if(t==2 || t==12 || t==23 || t==34 || down)
                        Gear.push(e,pos().subtract(e.position()).multiply(1,0,1).normalize().scale(.33).add(0,down?-.9:.65,0));
                    if(t==12 || t==23 || t==34 || t==44) {
                        strike(e,"slam_attack_damage","earthquake_attack",0);shake(.08f,12,6);
                    }
                }
                if(t==56 && e!=null && distance<=d("max_punch_attack_distance")+2) fist(e);
                if(done() || e==null) varied("slam_attack");
            }
            case "vine_low","vine_high" -> {
                if(t==(is("vine_low")?13:16)) {
                    var p=pos().add(forward().scale(5)).add(0,is("vine_low")?0:1.6,0);
                    var zone=Shot.create(world(),"area_damage",m).area(1,11,11,0,.5f,5,.28,.05,false,false,0)
                            .bypass(b("ignores_invulnerability_time"));
                    zone.damage=power("vine_attack_damage");zone.setPos(p);zone.getPersistentData().putBoolean("VineSweep",true);
                    world().addFreshEntity(zone);
                    state().store("Sweep",UUIDUtil.CODEC,zone.getUUID());
                    if(ready("sentry")) {
                        var ground=floor(p,6);
                        if(ground!=null && summon("sentry_vine",ground,e)!=null) cool("sentry",200);
                    }
                }
                if(state().read("Sweep",UUIDUtil.CODEC).isPresent() && world().getEntity(state().read("Sweep",UUIDUtil.CODEC).orElseThrow()) instanceof Shot s && e!=null && s.hitSuccessfully(e)) m.hit.add(e.getId());
                if(done()) {record(!m.hit.isEmpty());finish("vine_attack");}
            }
            default -> m.end(0);
        }
    }
    @Override void act(LivingEntity e,double distance) {
        if(is("revive")) {
            if(t()==7) {sound("thud");shake(.06f,15,10);}
            if(t()==40) sound("revive");
            if(t()==1 && c==Configs.jungle) {state().remove("Misses");cloud(true);}
            if(done()) {
                m.setHealth(m.getMaxHealth()*(m.isOnFire() && c!=Configs.husk?.5f:1));
                m.flag(DOWN,false);m.end(0);
            }
        } else if(c==Configs.jungle) jungle(e,distance);
        else if(is("jump") || is("airborne") || is("jump_slam")) leap(e,distance);
        else if(c==Configs.husk) husk(e,distance);
        else frost(e,distance);
    }
    @Override void death(int tick,DamageSource source) {
        if(c==Configs.jungle && tick==1) cloud(true);
        if(c==Configs.husk && tick==7) sound("thud");
    }
}
