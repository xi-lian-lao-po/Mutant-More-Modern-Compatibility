package com.hp.mutantmorecompat;

import net.minecraft.core.BlockPos;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import static com.hp.mutantmorecompat.Content.*;
import static com.hp.mutantmorecompat.Mutant.*;

final class ShellBrain extends Brain {
    ShellBrain(Mutant m) {super(m);}
    private boolean closed() {return m.flag(CLOSED);}
    private void shell(boolean close) {
        m.flag(CLOSED,close);m.phase(close?1:0);
        state().putFloat("ShellRecovery",0);
        sound(close?"close":"open");
        if(!close) cool("shell",i("enter_shell_cooldown"));
    }
    private void stopFlight() {
        m.flag(AIR,false);m.setNoGravity(false);m.phase(0);
        cool("fly",i("fly_cooldown"));m.end(0);
        if(b("enters_shell_after_flying") && ready("shell")) shell(true);
    }
    private void blink(LivingEntity e) {
        var anchor=e==null?pos():e.position();
        for(int j=0;j<12;j++) {
            var dest=anchor.add(between(-15,14),between(-10,9),between(-15,14));
            if(!world().hasChunkAt(BlockPos.containing(dest))) continue;
            if(m.randomTeleport(dest.x,dest.y,dest.z,true)) {sound("teleport");break;}
        }
    }
    @Override void hurt(DamageSource src) {
        if(m.flag(AIR) && b("getting_hit_cancels_flying") && ready("shell")) {
            stopFlight();if(!closed()) shell(true);
        }
        if(src.getDirectEntity() instanceof Shot shot && shot.kind.equals("mutant_shulker_bullet")) {
            if(m.flag(AIR)) stopFlight();
            m.flag(CHARGED,false);
            start("stunned",60);
        }
        if(b("teleports_when_hit") && roll(i("teleport_when_hit_chance"))) blink(null);
    }
    @Override void passive(LivingEntity e) {
        if(state().getBooleanOr("SpawnedInStructure",false) && !state().getBooleanOr("ShellSpawnChecked",false)) {
            state().putBoolean("ShellSpawnChecked",true);
            if(world().getBlockCollisions(m,box()).iterator().hasNext()) Terrain.skill(world(),m,box(),"spawn");
        }
        if(!is("crush")) {
            if(m.getY()<world().getMinY()+2 && b("teleports_to_avoid_falling_into_the_void")) {
                if(e==null) m.randomTeleport(m.getX(),world().getMinY()+96,m.getZ(),true);else blink(e);
            } else if(m.isInWater() && b("teleports_in_water")) blink(e);
            else if(e!=null && roll(i("basic_teleport_chance")) && (!closed() || b("teleports_while_in_shell"))
                    && (!m.flag(AIR) || b("teleports_while_flying"))) blink(b("teleports_to_follow_target")?e:null);
        }
        m.flag(ATTACHED,closed() && m.onGround());
        if(closed() && !is("crush")) {
            if(m.tickCount%Math.max(1,i("shell_heal_interval"))==0 && ratio()<1) {
                m.heal(c.f("shell_heal_amount"));
                state().putFloat("ShellRecovery",state().getFloatOr("ShellRecovery",0)+c.f("shell_heal_amount"));
                fx("mutant_shulker_heal",m.getEyePosition());
            }
            if((is("") || is("heal")) && b("leaves_shell") && (e==null?ratio()>=1 && roll(25):
                    ratio()>=1 || state().getFloatOr("ShellRecovery",0)>=d("leave_shell_health_healed"))) {
                shell(false);m.end(0);
            }
        } else if(is("") && b("enters_shell") && ready("shell") && (e==null?
                ratio()<1 && b("no_target_enter_shell") && roll(i("no_target_enter_shell_chance")):
                ratio()*100<i("enter_shell_health_threshold") && roll(i("targeting_enter_shell_chance")))) {
            shell(true);start("heal",Math.max(1,i("shell_heal_interval")));
        }
    }
    @Override void approach(LivingEntity e,double distance) {if(!closed()) super.approach(e,distance);}
    @Override void choose(LivingEntity e,double distance) {
        String suffix=closed()?"_in_shell":"";
        if(!closed() && available("fly") && ratio()*100<=i("fly_health_threshold")) start("prepare_fly",21);
        else if(closed() && b("uses_anvil_crush") && roll(i("anvil_crush_chance"))) start("crush",43);
        else if(b("uses_scatter_traps"+suffix) && roll(i("scatter_traps"+suffix+"_chance"))) start("trap"+suffix,50);
        else if(!closed() && visible(e) && within("bite",distance)) start("bite",55);
        else if(b("uses_shoot"+suffix) && roll(i("shoot"+suffix+"_chance")) && world().getEntitiesOfClass(Shot.class,box().inflate(100),
                s->s.kind.equals("mutant_shulker_bullet") && (!closed() || s.getOwner()==m)).size()<=i("shoot"+suffix+"_max_nearby_mutant_shulker_bullets"))
            start("volley"+suffix,closed()?47:45);
        else if(!closed() && SUMMON.get() && ready("turret") && roll(120)) start("turret",36);
    }
    private void bullet(LivingEntity e,double angle) {
        var ball=Shot.create(world(),"mutant_shulker_bullet",m);
        ball.damage=power("mutant_shulker_bullet_damage");
        if(e!=null) ball.target=e.getUUID();
        var aim=e==null?new Vec3(between(-50,49),between(2,21),between(-50,49)):e.getEyePosition().subtract(ball.position());
        double a=Math.toRadians(angle);
        ball.shoot(aim.x*Math.cos(a)-aim.z*Math.sin(a),aim.y,aim.z*Math.cos(a)+aim.x*Math.sin(a),1,0);
        ball.getPersistentData().putInt("GuideDelay",60);
        world().addFreshEntity(ball);sound("shoot");
    }
    @Override void act(LivingEntity e,double distance) {
        int t=t();
        switch(m.action()) {
            case "volley","volley_in_shell" -> {
                if(e!=null && (closed()?t==27:t==20 || t==30 || t==35)) bullet(e,t==30?-10:t==35?10:0);
            }
            case "trap","trap_in_shell" -> {
                if(e!=null && t>20 && t<40 && rng.nextBoolean()) {
                    var trap=summon("mutant_shulker_trap",m.getEyePosition(),e);
                    if(trap!=null) {
                        trap.setDeltaMovement(rng.nextGaussian()*1.5,.6,rng.nextGaussian()*1.5);sound("shoot_trap");
                    }
                }
            }
            case "turret" -> {
                if(t==20 && e!=null) {
                    var place=floor(e.position().subtract(forward().scale(3)),5);
                    if(place!=null) summon("mutant_shulker_turret",place,e);
                    cool("turret",400);
                }
            }
            case "bite" -> {
                if(t==17) {
                    sound("bite");
                    if(e!=null && distance<=d("max_bite_damage_distance")) {
                        strike(e,"bite_damage","mutant_shulker_bite",.35);Shot.disable(e,i("bite_disable_shield_length"));
                    }
                }
            }
            case "crush" -> {
                if(t==15 && e!=null) {
                    var top=e.position().add(0,12.5,0);
                    if(valid(top)) {
                        m.teleportTo(top.x,top.y,top.z);sound("teleport");
                        m.setDeltaMovement(0,-1,0);m.flag(CHARGED,true);
                    }
                }
                if(m.flag(CHARGED) && t>15) {
                    for(var v:inside(box().expandTowards(m.getDeltaMovement()).inflate(.1))) if(m.hit.add(v.getId()))
                        strike(v,"anvil_crush_damage","mutant_shulker_anvil_crush",.4);
                    if(m.onGround() || done()) {
                        sound("anvil_crush");shake(.1f,25,15);m.flag(CHARGED,false);
                    }
                }
            }
            case "prepare_fly" -> {
                if(t==13) {sound("prepare_flight");m.setDeltaMovement(0,1,0);}
                if(done()) {sound("roar");start("fly",Math.max(1,i("stop_flying_time")));m.flag(AIR,true);m.setNoGravity(true);m.phase(2);return;}
            }
            case "fly" -> {
                if(done() || e==null) {stopFlight();return;}
                int frame=t%55;
                if(frame==15) {m.direction=e.getEyePosition().subtract(m.getEyePosition()).normalize();m.hit.clear();}
                m.setDeltaMovement(frame<15?new Vec3(0,.1,0):forward().scale(d("flying_movement_speed")));
                AABB sweep=box().expandTowards(m.getDeltaMovement());
                if(m.horizontalCollision || m.verticalCollision) Terrain.skill(world(),m,sweep,"flight");
                for(var v:inside(sweep)) if(m.hit.add(v.getId())) strike(v,"fly_damage","cant_avoid",.4);
                if(t%3==0) fx("mutant_shulker_bullet",pos());
            }
        }
        if(done()) m.end(0);
    }
    @Override void death(int tick,DamageSource source) {
        if(tick>20 && tick<90 && tick%2==0) {bullet(null,rng.nextInt(360));bullet(null,rng.nextInt(360));}
        if(tick==113) {
            shake(.03f,25,26);
            var blast=Shot.create(world(),"area_damage",m);
            blast.setPos(pos());
            Terrain.blast(world(),blast,m,15,power("death_explosion_damage"),b("death_griefing"),b("death_griefing_drops_blocks"),false);
        }
    }
}
