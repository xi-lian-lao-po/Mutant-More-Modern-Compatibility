package com.hp.mutantmorecompat;

import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.event.EventHooks;
import static com.hp.mutantmorecompat.Content.*;

final class Terrain {
    static final TagKey<Block> RED=tag("red_sand");
    private static final TagKey<Block> PROTECTED = tag("unbreakable"), STOMP = tag("mutant_hoglin_stomp_breaks");
    private static final org.slf4j.Logger LOG=com.mojang.logging.LogUtils.getLogger();
    private static final java.util.Set<String> REPORTED=java.util.concurrent.ConcurrentHashMap.newKeySet();
    private static boolean denied(Entity source,String reason) {
        if (LOG.isDebugEnabled() && REPORTED.add(reason))
            LOG.debug("Terrain edit blocked: {} (first source: {})",reason,source==null?"unknown":source.getType());
        return false;
    }
    static TagKey<Block> tag(String name) { return TagKey.create(Registries.BLOCK,id(name)); }

    // 每个动作只检查一次全局许可。延迟命中重新检查，禁止用施法时的旧结果。
    static boolean permitted(ServerLevel level, Entity source) {
        if (!level.getGameRules().get(GameRules.MOB_GRIEFING)) return denied(source,"mobGriefing=false");
        if (source == null || source.isRemoved() || source.level() != level) return denied(source,"missing or detached owner");
        if (source instanceof Mutant m && (!STATS.get(m.kind()).grief().get() || m.getPersistentData().getIntOr("griefing",0)!=0)) return denied(source,"entity settings");
        return EventHooks.canEntityGrief(level,source) || denied(source,"NeoForge event");
    }

    private static boolean eligible(ServerLevel world,BlockPos pos) {
        return world.isInWorldBounds(pos) && world.getWorldBorder().isWithinBounds(pos) && world.hasChunkAt(pos);
    }

    private static boolean writable(ServerLevel world, LivingEntity source, BlockPos pos, BlockState state) {
        return !state.isAir() && !state.hasBlockEntity() && state.getFluidState().isEmpty() && !state.is(PROTECTED)
                && state.getDestroySpeed(world,pos)>=0 && state.canEntityDestroy(world,pos,source)
                && EventHooks.onEntityDestroyBlock(source,pos,state);
    }

    static boolean trample(ServerLevel level,Mutant mob,BlockPos pos,BlockState state) {
        return permitted(level,mob) && !Configs.general.b("mob_griefing_off") && eligible(level,pos)
                && writable(level,mob,pos,state);
    }

    static void geyser(ServerLevel world,Mutant owner,AABB area,boolean red) {
        if(!permitted(world,owner) || Configs.general.b("mob_griefing_off") || Configs.general.b("quicksand_griefing_off")
                || !Configs.husk.b("geyser_attack_griefing")) return;
        BlockPos.betweenClosedStream(area.inflate(2)).filter(pos->world.getRandom().nextInt(40)==0)
                .forEach(pos->cover(world,owner,pos.immutable(),red));
    }

    static void clear(ServerLevel world, Mutant mob, AABB bounds, boolean stomp, boolean mutation) {
        if (!permitted(world,mob) || Configs.general.b("mob_griefing_off")) return;
        var allowed = stomp ? STOMP : mob.walkable;
        for (BlockPos p : BlockPos.betweenClosed(BlockPos.containing(bounds.minX,bounds.minY,bounds.minZ),
                BlockPos.containing(bounds.maxX,bounds.maxY,bounds.maxZ))) {
            if (!eligible(world,p)) continue;
            var state = world.getBlockState(p);
            if (!(mutation ? !state.getCollisionShape(world,p).isEmpty() : state.is(allowed))) continue;
            var pos = p.immutable();
            if (writable(world,mob,pos,state)) world.destroyBlock(pos,Configs.general.b("griefing_drops_blocks_on"),mob);
        }
    }

    static void skill(ServerLevel world,Mutant mob,AABB box,String reason) {
        if (!permitted(world,mob) || Configs.general.b("mob_griefing_off")) return;
        var cfg=Configs.mob(mob.kind());
        if(!cfg.b(reason+"_griefing")) return;
        boolean drops=Configs.general.b("griefing_drops_blocks_on") || cfg.b(reason+"_griefing_drops_blocks");
        for(var p:BlockPos.betweenClosed(BlockPos.containing(box.minX,box.minY,box.minZ),BlockPos.containing(box.maxX,box.maxY,box.maxZ))) {
            if(!eligible(world,p)) continue;
            var state=world.getBlockState(p);
            if(reason.equals("hurt") && (cfg==Configs.frost && state.is(Blocks.SNOW)
                    || cfg==Configs.husk && (state.is(block("quicksand")) || state.is(block("red_quicksand"))))) continue;
            if(reason.equals("walk") && !state.is(mob.walkable) || reason.equals("stomp") && !state.is(STOMP)) continue;
            var pos=p.immutable();
            if(writable(world,mob,pos,state)) world.destroyBlock(pos,drops,mob);
        }
    }

    static void snow(ServerLevel world,Mutant mob,int horizontal,int vertical) {
        if (!permitted(world,mob) || Configs.general.b("mob_griefing_off") || !Configs.frost.b("snowstorm_griefing")) return;
        for(int n=0;n<10;n++) {
            var pos=mob.blockPosition().offset(world.getRandom().nextInt(Math.max(1,horizontal*2))-horizontal,
                    world.getRandom().nextInt(Math.max(1,vertical*2))-vertical,world.getRandom().nextInt(Math.max(1,horizontal*2))-horizontal);
            if(!eligible(world,pos)) continue;
            var old=world.getBlockState(pos);
            var next=Blocks.SNOW.defaultBlockState();
            if(old.is(Blocks.SNOW)) {
                if(old.getValue(SnowLayerBlock.LAYERS)>=8 || !writable(world,mob,pos,old)) continue;
                next=old.cycle(SnowLayerBlock.LAYERS);
            } else if(!old.isAir() || !writable(world,mob,pos.below(),world.getBlockState(pos.below()))) continue;
            if(next.canSurvive(world,pos) && allowPlacement(world,mob,pos)) world.setBlockAndUpdate(pos,next);
        }
    }

    static void quake(ServerLevel world,Mutant mob,double range,boolean death,float damage) {
        if (!permitted(world,mob) || Configs.general.b("mob_griefing_off") || !Configs.hog.b(death?"death_griefing":"stomp_griefing")) return;
        var area=mob.getBoundingBox().inflate(range,3*range,range);
        var low=BlockPos.containing(area.minX,Math.max(area.minY,world.getMinY()),area.minZ);
        var high=BlockPos.containing(area.maxX,Math.min(area.maxY,world.getMaxY()),area.maxZ);
        // 逐区段跳过空层，避免踩踏加载邻近区块。
        for(int x=low.getX()>>4;x<=high.getX()>>4;x++) for(int z=low.getZ()>>4;z<=high.getZ()>>4;z++) {
            var chunk=world.getChunkSource().getChunkNow(x,z);
            if(chunk==null) continue;
            for(int y=low.getY()>>4;y<=high.getY()>>4;y++) {
                var section=chunk.getSection(world.getSectionIndex(y<<4));
                if(section.hasOnlyAir()) continue;
                for(var point:BlockPos.betweenClosed(Math.max(low.getX(),x*16),Math.max(low.getY(),y*16),Math.max(low.getZ(),z*16),
                        Math.min(high.getX(),x*16+15),Math.min(high.getY(),y*16+15),Math.min(high.getZ(),z*16+15))) {
                    var old=section.getBlockState(point.getX()&15,point.getY()&15,point.getZ()&15);
                    if(old.isAir()) continue;
                    boolean vines=!death && old.is(STOMP);
                    if(!vines && (world.getRandom().nextInt(death?10:100)!=0 || !world.isEmptyBlock(point.below()))) continue;
                    var pos=point.immutable();
                    if(!eligible(world,pos) || !writable(world,mob,pos,old)) continue;
                    if(vines) world.destroyBlock(pos,Configs.general.b("griefing_drops_blocks_on") || Configs.hog.b("stomp_griefing_drops_blocks"),mob);
                    else {
                        var debris=net.minecraft.world.entity.item.FallingBlockEntity.fall(world,pos,old);
                        debris.setHurtsEntities(damage,(int)damage);
                    }
                }
            }
        }
    }

    static boolean fit(ServerLevel world, Mob mob,boolean clearBlocks) {
        var origin=mob.position();
        var box=mob.getBoundingBox().deflate(.001);
        if (clearBlocks && mob instanceof Mutant m && world.getBlockCollisions(mob,box).iterator().hasNext())
            clear(world,m,box,false,true);
        for(int radius=0;radius<=3;radius++) for(int dy=0;dy<=2;dy++)
            for(int x=-radius;x<=radius;x++) for(int z=-radius;z<=radius;z++) {
                if(Math.max(Math.abs(x),Math.abs(z))!=radius) continue;
                var area=box.move(x,dy,z);
                if(!world.hasChunksAt(BlockPos.containing(area.minX,area.minY,area.minZ),BlockPos.containing(area.maxX,area.maxY,area.maxZ))
                        || !world.getWorldBorder().isWithinBounds(area) || world.getBlockCollisions(mob,area).iterator().hasNext()) continue;
                mob.setPos(origin.add(x,dy,z));
                return true;
            }
        return false;
    }

    private static boolean allowPlacement(ServerLevel world,LivingEntity mob,BlockPos pos) {
        return !EventHooks.onBlockPlace(mob,net.neoforged.neoforge.common.util.BlockSnapshot.create(world.dimension(),world,pos),Direction.UP);
    }

    static void breakRod(ServerLevel world,Mutant owner,BlockPos pos) {
        if(!permitted(world,owner) || Configs.general.b("mob_griefing_off") || !eligible(world,pos)) return;
        if(writable(world,owner,pos,world.getBlockState(pos)))
            world.destroyBlock(pos,Configs.general.b("griefing_drops_blocks_on") || Configs.blaze.b("rod_griefing_drops_blocks"),owner);
    }

    static void ignite(ServerLevel world,Mutant m,BlockPos p) {
        if (!permitted(world,m) || Configs.general.b("mob_griefing_off") || !eligible(world,p) || !world.isEmptyBlock(p)) return;
        var fire=BaseFireBlock.getState(world,p);
        if (fire.canSurvive(world,p) && writable(world,m,p.below(),world.getBlockState(p.below())) && allowPlacement(world,m,p)) world.setBlockAndUpdate(p,fire);
    }

    static void impact(ServerLevel world, LivingEntity owner, Vec3 center, int radius, boolean fire) {
        if (!permitted(world,owner) || Configs.general.b("mob_griefing_off")) return;
        var origin=BlockPos.containing(center);
        for (var p : BlockPos.betweenClosed(origin.offset(-radius,-radius,-radius),origin.offset(radius,radius,radius))) {
            if (p.distSqr(origin)>radius*radius || !eligible(world,p)) continue;
            var state=world.getBlockState(p);
            if (state.isAir() || state.getDestroySpeed(world,p)>radius) continue;
            var target=p.immutable();
            if (writable(world,owner,target,state)) world.destroyBlock(target,Configs.general.b("griefing_drops_blocks_on") || owner instanceof Mutant m && m.kind().equals("mutant_shulker") && m.isDeadOrDying(),owner);
        }
        if (fire && eligible(world,origin) && world.isEmptyBlock(origin) && Blocks.FIRE.defaultBlockState().canSurvive(world,origin) && writable(world,owner,origin.below(),world.getBlockState(origin.below())) && allowPlacement(world,owner,origin))
            world.setBlockAndUpdate(origin,BaseFireBlock.getState(world,origin));
    }

    static int sandTime(ServerLevel world) {
        int min=Math.max(1,SAND_TICKS.get());
        return min+world.getRandom().nextInt(Math.max(1,Configs.sand.i("max_lifespan")-min));
    }

    // 爆炸按射线采样计算遮挡。只在射线汇总后检查一次每个方块的保护事件。
    // 新版爆炸一次完成伤害和方块处理，在引爆事件中筛选本次弹体的受影响位置。
    private static final class ShotExplosion extends ServerExplosion {
        final LivingEntity owner;
        final boolean allowed, drops, sparks;
        java.util.List<BlockPos> firePositions=java.util.List.of(), noDrops=java.util.List.of();

        ShotExplosion(ServerLevel level,Shot shot,LivingEntity owner,ExplosionDamageCalculator calc,float radius,
                      boolean allowed,boolean drops,boolean sparks) {
            super(level,shot,level.damageSources().explosion(shot,owner),calc,shot.position(),radius,false,
                    allowed?Explosion.BlockInteraction.DESTROY:Explosion.BlockInteraction.KEEP);
            this.owner=owner;
            this.allowed=allowed;
            this.drops=drops;
            this.sparks=sparks;
        }
    }

    static void detonate(net.neoforged.neoforge.event.level.ExplosionEvent.Detonate event) {
        if(!(event.getExplosion() instanceof ShotExplosion blast) || !blast.allowed) return;
        var level=blast.level();
        var owner=blast.owner;
        var positions=event.getAffectedBlocks();
        if(blast.sparks) blast.firePositions=java.util.List.copyOf(positions);
        positions.removeIf(pos->!eligible(level,pos) || !writable(level,owner,pos,level.getBlockState(pos))
                || owner instanceof net.minecraft.world.entity.player.Player player && !level.mayInteract(player,pos));
        if(!blast.drops) {
            blast.noDrops=java.util.List.copyOf(positions);
            positions.clear();
        }
    }

    static void blast(ServerLevel level,Shot shot,LivingEntity owner,float radius,float damage,boolean grief,boolean drops,boolean fire) {
        boolean allowed=grief && owner!=null && permitted(level,owner) && !Configs.general.b("mob_griefing_off");
        boolean vanilla=damage<0;
        var calc=new ExplosionDamageCalculator() {
            @Override public boolean shouldBlockExplode(Explosion blast,BlockGetter world,BlockPos pos,BlockState state,float power) {
                return allowed && (!state.isAir() || fire) && (!shot.kind.equals("mutant_blaze_fireball")
                        || state.getExplosionResistance(world,pos,blast)<=7) && (!shot.kind.equals("mutant_shulker_bullet")
                        || state.getExplosionResistance(world,pos,blast)<=9);
            }
            @Override public float getEntityDamageAmount(Explosion blast,Entity target,float exposure) {
                return vanilla?super.getEntityDamageAmount(blast,target,exposure):damage;
            }
            @Override public boolean shouldDamageEntity(Explosion blast,Entity target) {
                return vanilla || damage>0 && shot.canBlast(target);
            }
            @Override public float getKnockbackMultiplier(Entity target) {
                return target instanceof LivingEntity e?(float)(1-e.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE)):1;
            }
        };
        var explosion=new ShotExplosion(level,shot,owner,calc,radius,allowed,
                drops || Configs.general.b("griefing_drops_blocks_on"),fire);
        if(EventHooks.onExplosionStart(level,explosion)) return;
        explosion.explode();
        for(var player:explosion.getHitPlayers().keySet()) player.hurtMarked=true;
        if(!shot.kind.equals("mutant_shulker_bullet")) shot.playSound(net.minecraft.sounds.SoundEvents.GENERIC_EXPLODE.value(),1,1);
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.EXPLOSION_EMITTER,shot.getX(),shot.getY(),shot.getZ(),1,0,0,0,0);
        if(!allowed) return;
        for(var pos:explosion.noDrops) level.destroyBlock(pos,false,owner);
        if(owner instanceof Mutant mutant) for(var pos:explosion.firePositions) if(level.getRandom().nextInt(3)==0) ignite(level,mutant,pos);
    }

    static void unstable(ServerLevel world,Shot potion) {
        blast(world,potion,potion.getOwner() instanceof LivingEntity living?living:null,potion.strong?3:1.5f,-1,true,true,false);
    }

    static void sand(ServerLevel world, Mutant owner, BlockPos center, int radius) {
        sandLayer(world,owner,center,0,radius);
    }
    static void ring(ServerLevel world,Mutant owner,BlockPos center,int radius) {
        sandLayer(world,owner,center,radius,radius);
    }
    private static void sandLayer(ServerLevel world,Mutant owner,BlockPos center,int first,int last) {
        if (!permitted(world,owner) || Configs.general.b("mob_griefing_off") || Configs.general.b("quicksand_griefing_off")) return;
        for(int r=first;r<=last;r++) for(var shift:SandPattern.ring(r)) {
            var pos=center.offset(shift.x(),0,shift.z());
            if (!eligible(world,pos)) continue;
            var state=world.getBlockState(pos);
            if (!state.isFaceSturdy(world,pos,Direction.UP)) continue;
            cover(world,owner,pos.above(),state.is(RED));
        }
    }

    private static void cover(ServerLevel level,LivingEntity actor,BlockPos pos,boolean red) {
        if(!eligible(level,pos) || !level.isEmptyBlock(pos)) return;
        var support=pos.below();
        var state=level.getBlockState(support);
        if(!state.isFaceSturdy(level,support,Direction.UP) || !writable(level,actor,support,state)
                || actor instanceof net.minecraft.world.entity.player.Player p && !level.mayInteract(p,pos)
                || !allowPlacement(level,actor,pos)) return;
        var sand=block(red?"red_quicksand":"quicksand");
        if(level.setBlockAndUpdate(pos,sand.defaultBlockState())) {
            if(level.getBlockEntity(pos) instanceof Devices.Tile tile) {
                tile.restore=Blocks.AIR.defaultBlockState();
                tile.setChanged();
                level.scheduleTick(pos,sand,sandTime(level));
            } else level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());
        }
    }
    static void horn(ServerLevel level,LivingEntity user,double range) {
        if(!permitted(level,user) || Configs.general.b("mob_griefing_off") || Configs.general.b("quicksand_griefing_off")) return;
        var bounds=user.getBoundingBox().inflate(range,range/2,range);
        var low=BlockPos.containing(bounds.minX,bounds.minY,bounds.minZ);
        var high=BlockPos.containing(bounds.maxX,bounds.maxY,bounds.maxZ);
        boolean red=level.getBlockState(user.blockPosition().below()).is(RED);
        int dx=high.getX()-low.getX()+1,dy=high.getY()-low.getY()+1,dz=high.getZ()-low.getZ()+1;
        // 几何分布直接跳过未命中的位置，每格独立命中率仍为五十分之一。
        for(long i=-1;i<(long)dx*dy*dz;) {
            i+=1+(long)(Math.log1p(-level.getRandom().nextDouble())/Math.log(.98));
            if(i>=(long)dx*dy*dz) break;
            var pos=low.offset((int)(i%dx),(int)(i/dx%dy),(int)(i/dx/dy));
            if(user.distanceToSqr(pos.getCenter())>=range*range/4) cover(level,user,pos,red);
        }
    }
    static void trail(ServerLevel world,LivingEntity owner,AABB bounds,boolean red) {
        if(!permitted(world,owner) || Configs.general.b("mob_griefing_off") || Configs.general.b("quicksand_griefing_off")) return;
        BlockPos.betweenClosedStream(bounds.inflate(.2)).filter(p->world.getRandom().nextBoolean())
                .forEach(p->cover(world,owner,p.immutable(),red));
    }
}
