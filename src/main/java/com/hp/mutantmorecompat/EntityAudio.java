package com.hp.mutantmorecompat;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;

final class EntityAudio extends AbstractTickableSoundInstance {
    private static final Map<Entity,Loop> tracked=new IdentityHashMap<>();
    private final Entity emitter;
    private final Loop soundLoop;
    private static final class Loop {
        final String name;
        final float gain,frequency;
        EntityAudio active;
        Loop(String name,float gain,float frequency) {
            this.name=name;this.gain=gain;this.frequency=frequency;
        }
    }
    private EntityAudio(Entity owner,Loop loop) {
        super(BuiltInRegistries.SOUND_EVENT.getValue(Content.id("entity."+loop.name)),owner.getSoundSource(),RandomSource.create());
        emitter=owner;soundLoop=loop;
        looping=true;
        x=owner.getX();y=owner.getY();z=owner.getZ();
        volume=0;pitch=owner instanceof Mutant?0:loop.frequency;
    }
    static void attach(Entity entity) {
        Loop loop=null;
        if(entity instanceof Mutant m && m.kind().equals("mutant_blaze"))loop=new Loop("mutant_blaze.loop",2,1);
        else if(entity instanceof Shot shot)loop=switch(shot.kind) {
            case "sand_boulder" -> new Loop("mutant_husk.sand_boulder_loop",3,1);
            case "mutant_shulker_bullet" -> new Loop("mutant_shulker.projectile_loop",0,0);
            case "wither_slash" -> new Loop("mutant_wither_skeleton.fire_slash_loop",2,1.1f);
            case "mutant_blaze_fireball" -> new Loop("mutant_wither_skeleton.fire_slash_loop",3,1.25f);
            case "mutation_cloud" -> new Loop("mutation_effect.loop",1,1);
            default -> null;
        };
        if(loop!=null)tracked.putIfAbsent(entity,loop);
    }
    private static boolean audible(Entity e) {
        return !e.isSilent() && (!(e instanceof Shot s) || !s.kind.equals("mutation_cloud") || s.locked()!=null && (s.variant()&8)==0);
    }
    static void update(Minecraft mc) {
        tracked.entrySet().removeIf(entry->{
            Entity e=entry.getKey();
            Loop loop=entry.getValue();
            boolean gone=e.isRemoved() || e.level()!=mc.level;
            if(gone || !audible(e)) {
                if(loop.active!=null)loop.active.stop();
                loop.active=null;
            } else if(loop.active==null || loop.active.isStopped()) {
                loop.active=new EntityAudio(e,loop);
                mc.getSoundManager().play(loop.active);
            }
            return gone;
        });
    }
    static void clear() {
        for(Loop loop:tracked.values())if(loop.active!=null)loop.active.stop();
        tracked.clear();
    }
    @Override public boolean canStartSilent() {return true;}
    @Override public void tick() {
        if(emitter.isRemoved() || !audible(emitter) || emitter.level()!=Minecraft.getInstance().level) {stop();return;}
        x=emitter.getX();y=emitter.getY();z=emitter.getZ();
        if(emitter instanceof Mutant m) {
            boolean hot=m.isAlive() && (!m.action().equals("stun") || m.elapsed()>=153);
            volume=Mth.clamp(volume+(hot?.05f:-.05f),0,soundLoop.gain);
            pitch=Mth.clamp(pitch+(hot?.025f:-.025f),0,1);
        } else if(soundLoop.gain==0) {
            float speed=(float)emitter.getDeltaMovement().horizontalDistance();
            volume=speed<.01f?0:1.2f*Math.min(speed,1.5f);
            pitch=speed<.01f?0:Mth.lerp(Mth.clamp(speed,.7f,1.2f),.7f,1.2f);
        } else volume=Math.min(soundLoop.gain,volume+.25f);
    }
}
