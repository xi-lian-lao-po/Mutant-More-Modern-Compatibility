package com.hp.mutantmorecompat;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import static com.hp.mutantmorecompat.Content.*;
import static com.hp.mutantmorecompat.Mutant.*;

abstract class Brain {
    final Mutant m;
    final Configs.Group c;
    final net.minecraft.util.RandomSource rng;
    private int pull;
    private LivingEntity pulling;
    Brain(Mutant m) {
        this.m=m;
        c=Configs.mob(m.kind());
        rng=m.getRandom();
    }
    ServerLevel world() {return (ServerLevel)m.level();}
    CompoundTag state() {return m.getPersistentData();}
    float ratio() {return m.getHealth()/m.getMaxHealth();}
    double d(String key) {return c.d(key);}
    int i(String key) {return c.i(key);}
    boolean b(String key) {return c.b(key);}
    boolean roll(int n) {return rng.nextInt(Math.max(1,n))==0;}
    int between(int min,int max) {return min+rng.nextInt(Math.max(1,max-min+1));}
    boolean ready(String key) {return world().getGameTime()>=state().getLongOr("Next_"+key,0);}
    void cool(String key,int ticks) {state().putLong("Next_"+key,world().getGameTime()+ticks);}
    void finish(String key) {
        cool(key,i(key+"_cooldown"));
        m.end(0);
    }
    void varied(String key) {
        cool(key,between(i("min_"+key+"_cooldown"),i("max_"+key+"_cooldown")));
        m.end(0);
    }
    boolean available(String key) {return b("uses_"+key) && ready(key);}
    boolean within(String key,double distance) {return available(key) && distance<=d("max_"+key+"_distance");}
    boolean visible(LivingEntity e) {return e!=null && m.hasLineOfSight(e);}
    Vec3 pos() {return m.position();}
    AABB box() {return m.getBoundingBox();}
    Vec3 forward() {return m.direction;}
    int t() {return m.elapsed();}
    boolean done() {return t()>=m.duration();}
    boolean is(String name) {return m.action().equals(name);}
    void start(String name,int length) {m.begin(name,length);}
    void sound(String name) {m.cue(name);}
    void fx(String name,Vec3 p) {
        switch(name) {
            case "mutant_blaze_charge_shot","rodling_charge_shot","heat","snowstorm","ground_trail" -> FollowFx.send(world(),name,m,p);
            default -> Shot.fx(world(),name,p);
        }
    }
    void shake(float amount,int radius,int duration) {Shake.send(world(),m,amount,duration,radius);}
    void fire(String name,LivingEntity e,float speed) {m.launch(name,e,1,speed);}
    boolean loot() {return world().getGameRules().get(net.minecraft.world.level.gamerules.GameRules.MOB_DROPS);}
    List<LivingEntity> inside(AABB area) {
        return world().getEntitiesOfClass(LivingEntity.class,area,e->e.isAlive() && !e.isSpectator() && !m.friendly(e)
                && !(e instanceof Player p && p.isCreative()));
    }
    float power(String key) {return m.power(d(key)/STATS.get(m.kind()).damage());}
    boolean strike(LivingEntity v,String key,String type,double force) {
        return attack(v,power(key),type,force,b("ignores_invulnerability_time"));
    }
    boolean attack(LivingEntity v,float damage,String type,double force,boolean bypass) {
        if(v==null || m.friendly(v)) return false;
        var src=type.isEmpty()?m.damageSources().mobAttack(m):Content.damage(type,m,m);
        if(!Mutant.hitWithCooldown(v,src,damage,bypass)) return false;
        if(force>0) v.knockback(Math.min(.6,force),m.getX()-v.getX(),m.getZ()-v.getZ());
        return true;
    }
    void slow(LivingEntity v,String prefix) {
        int time=i(prefix+"_slowness_length");
        v.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,time,i(prefix+"_slowness_level")));
        v.addEffect(new MobEffectInstance(FATIGUE,time));
    }
    void slowSpeed(String name,double amount) {
        var speed=m.getAttribute(Attributes.MOVEMENT_SPEED);
        var key=id(name);
        if(amount==0) speed.removeModifier(key);
        else if(!speed.hasModifier(key)) speed.addTransientModifier(new AttributeModifier(key,amount,AttributeModifier.Operation.ADD_VALUE));
    }
    boolean valid(Vec3 goal) {
        return world().hasChunkAt(BlockPos.containing(goal)) && world().getWorldBorder().isWithinBounds(BlockPos.containing(goal))
                && world().noCollision(m,box().move(goal.subtract(pos())));
    }
    Vec3 floor(Vec3 goal,int depth) {
        BlockPos p=BlockPos.containing(goal);
        if(!world().hasChunkAt(p)) return null;
        int y=p.getY();
        while(!world().getBlockState(p).getCollisionShape(world(),p).isEmpty() && p.getY()-y<4) p=p.above();
        while(world().getBlockState(p.below()).getCollisionShape(world(),p.below()).isEmpty() && y-p.getY()<depth) p=p.below();
        if(world().getBlockState(p.below()).getCollisionShape(world(),p.below()).isEmpty()) return null;
        return new Vec3(goal.x,p.getY(),goal.z);
    }
    Mutant summon(String key,Vec3 at,LivingEntity target) {
        if(!SUMMON.get() || !world().hasChunkAt(BlockPos.containing(at))) return null;
        int limit=REINFORCEMENTS.get();
        if(limit>0 && world().getEntitiesOfClass(Mutant.class,box().inflate(48),
                e->key.equals(e.kind()) && m.getUUID().equals(e.owner)).size()>=limit) return null;
        Mutant child=MOBS.get(key).get().create(world(),net.minecraft.world.entity.EntitySpawnReason.MOB_SUMMONED);
        if(child==null) return null;
        child.setPos(at);child.own(m);child.setTarget(target);child.color(m.skin());
        return (key.endsWith("_trap") || world().noCollision(child)) && world().addFreshEntity(child)?child:null;
    }
    void spawn() {}
    void hurt(DamageSource source) {}
    void death(int tick,DamageSource source) {}
    void passive(LivingEntity e) {}
    void tick(LivingEntity e) {
        passive(e);
        double still=c==Configs.blaze || c==Configs.shell?.1:.01;
        if(is("special")) {
            if(c==Configs.shell && m.flag(CLOSED) && t()==30) sound("close");
            if(done() || e!=null || m.getDeltaMovement().horizontalDistance()>still) m.end(0);
            else return;
        }
        if(is("") && e==null && m.getDeltaMovement().horizontalDistance()<=still && roll(400)) {
            int length=switch(m.kind()) {
                case "mutant_blaze" -> 80;
                case "mutant_husk" -> 75;
                case "mutant_jungle_zombie" -> 90;
                case "mutant_frozen_zombie" -> 60;
                case "mutant_hoglin" -> 30;
                case "mutant_shulker" -> m.flag(CLOSED)?50:45;
                default -> 0;
            };
            if(length>0) {
                if(c==Configs.shell && m.flag(CLOSED)) sound("open");
                start("special",length);
                return;
            }
        }
        if(is("intro")) {if(done()) m.end(0);return;}
        if(is("revive")) {act(null,0);return;}
        if(e!=null && (c!=Configs.phantom || m.flag(BROKEN)) && pull(e)) return;
        if(e==null) {pulling=null;pull=0;}
        double distance=e==null?Double.POSITIVE_INFINITY:m.distanceTo(e);
        if(is("pull")) {m.end(0);return;}
        if(!is("")) {
            act(e,distance);
        } else if(e!=null) {
            if(ready("busy")) choose(e,distance);
            if(is("")) approach(e,distance);
        }
    }
    private boolean pull(LivingEntity e) {
        double dy=m.getY()-e.getY();
        if(pulling!=e || dy<=0) {pulling=null;pull=0;}
        if(pulling==null) {
            if(!is("") || !m.onGround() || dy<3 || pos().subtract(e.position()).horizontalDistance()>=2
                    || m.getLastHurtByMob()!=e || m.tickCount-m.getLastHurtByMobTimestamp()>=20) return false;
            pulling=e;
            start("pull",20);
        }
        if(!is("pull")) {pulling=null;return false;}
        Gear.push(e,new Vec3(0,.3,0));
        if(++pull>=20) {
            var goal=pos().add(rng.nextGaussian(),.25,rng.nextGaussian());
            if(e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)<=0 && world().noCollision(e,e.getBoundingBox().move(goal.subtract(e.position()))))
                e.teleportTo(goal.x,goal.y,goal.z);
            shake(.025f,6,5);
            pulling=null;pull=0;m.end(0);
        }
        return true;
    }
    void approach(LivingEntity e,double distance) {
        if(m.tickCount%5!=0) return;
        double range=d(c==Configs.blaze || c==Configs.bone?"following_target_distance":"follow_target_wanted_distance");
        if(m.stormTicks>0 || c==Configs.phantom && m.flag(BROKEN)) range=0;
        if(distance>range || !visible(e)) m.getNavigation().moveTo(e,d(m.stormTicks>0?"following_movement_speed_multiplier_snowstorm":"following_movement_speed_multiplier"));
        else m.getNavigation().stop();
    }
    abstract void choose(LivingEntity e,double distance);
    abstract void act(LivingEntity e,double distance);
}
