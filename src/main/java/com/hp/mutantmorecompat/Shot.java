package com.hp.mutantmorecompat;

import net.minecraft.core.UUIDUtil;

import java.util.*;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.level.storage.loot.*;
import net.minecraft.world.level.storage.loot.parameters.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.neoforged.neoforge.event.EventHooks;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import static com.hp.mutantmorecompat.Content.*;
import static com.hp.mutantmorecompat.Configs.*;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;

final class Shot extends ThrowableItemProjectile {
    private static final EntityDataAccessor<Boolean> FRAGMENT=SynchedEntityData.defineId(Shot.class,EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> LOCKED=SynchedEntityData.defineId(Shot.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> CLOUD_PROGRESS=SynchedEntityData.defineId(Shot.class,EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> PROGRESS=SynchedEntityData.defineId(Shot.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> VISUAL_START=SynchedEntityData.defineId(Shot.class,EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> VARIANT=SynchedEntityData.defineId(Shot.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> SUMMON=SynchedEntityData.defineId(Shot.class,EntityDataSerializers.STRING);
    int variant() {return entityData.get(VARIANT);}
    String summoned() {return entityData.get(SUMMON);}
    float frame(float partial) {return level().getGameTime()-entityData.get(VISUAL_START)+partial;}
    boolean fragment() {return entityData.get(FRAGMENT);}
    @Override public void onAddedToLevel() {
        super.onAddedToLevel();
        if(level().isClientSide())return;
        var tag=getPersistentData();
        int delay=tag.getIntOr("StartDelay",0);
        if(kind.equals("wither_bomb"))delay=tag.getIntOr("Deploy",0);
        entityData.set(VISUAL_START,level().getGameTime()-age+delay);
        int variant=switch(kind) {
            case "ice_cube" -> fuse;
            case "sand_boulder" -> tag.getBooleanOr("RedSand",false)?1:0;
            case "mutant_shulker_bullet" -> tag.getIntOr("Hits",0);
            case "mutant_blaze_rod_projectile" -> (tag.getBooleanOr("Rodling",false)?1:0)|(tag.getBooleanOr("Helmet",false)?2:0)|(tag.getBooleanOr("Shields",false)?4:0);
            default -> strong?1:0;
        };
        entityData.set(VARIANT,variant);
        if(kind.equals("zombie_resurrection"))entityData.set(SUMMON,tag.contains("Summon")?tag.getStringOr("Summon",""):
                (getOwner() instanceof Mutant m && m.kind().equals("mutant_frozen_zombie")?frost:husk).text("roar_summoned_zombie_type"));
    }
    void lock(Mob mob,float progress) {
        var tag=getPersistentData();
        int result=switch(tag.getStringOr("Fx","")) {
            case "mutation_swirl" -> 1;
            case "motion_snowstorm" -> 2;
            case "sand" -> 3;
            default -> 0;
        };
        entityData.set(VARIANT,result|(strong?4:0)|(tag.getBooleanOr("Classic",false)?8:0));
        entityData.set(LOCKED,mob.getId());
        entityData.set(CLOUD_PROGRESS,progress);
    }
    Entity locked() {return level().getEntity(entityData.get(LOCKED));}
    float cloudProgress() {return entityData.get(CLOUD_PROGRESS);}
    int progress() {return entityData.get(PROGRESS);}
    // 第二波的弹体渲染器从这里取得突变云覆盖的受体范围。
    public AABB getBoundingBoxForCulling() {
        if("mutation_cloud".equals(kind) && locked() instanceof Mob mob) return mob.getBoundingBox().inflate(.5);
        return getBoundingBox();
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(FRAGMENT,false);
        data.define(VISUAL_START,0L);
        data.define(VARIANT,0);
        data.define(SUMMON,"");
        data.define(LOCKED,-1);
        data.define(CLOUD_PROGRESS,0f);
        data.define(PROGRESS,0);
    }
    final String kind;
    int age;
    private int fuse;
    boolean strong;
    UUID target;
    float damage;
    private Set<Integer> linked=new HashSet<>();

    Shot delay(int ticks) { getPersistentData().putInt("StartDelay",ticks); return this; }
    Shot summon(String type) { getPersistentData().putString("Summon",type); return this; }
    Shot rodling(boolean armour,boolean shields) {
        getPersistentData().putBoolean("Rodling",true);
        getPersistentData().putBoolean("Helmet",armour);
        getPersistentData().putBoolean("Shields",shields);
        return this;
    }
    Shot area(int type,float size,float limit,float growth,float height,int duration,double horizontal,double vertical,
              boolean continuous,boolean directional,int disableShield) {
        var data=getPersistentData();
        data.putInt("AreaType",type);
        if(getOwner() instanceof LivingEntity e) {
            data.putLong("SentFrom",BlockPos.containing(e.getX(),e.getY(.6),e.getZ()).asLong());
            data.putBoolean("RedSand",level().getBlockState(e.blockPosition().below()).is(Terrain.RED));
        }
        data.putFloat("Size",size);
        data.putFloat("Limit",limit);
        data.putFloat("Growth",growth);
        data.putFloat("Height",height);
        data.putInt("ExtraTime",duration);
        data.putDouble("Horizontal",horizontal);
        data.putDouble("Vertical",vertical);
        data.putBoolean("Continuous",continuous);
        data.putBoolean("Directional",directional);
        data.putInt("DisableShield",disableShield);
        return this;
    }
    Shot link(Set<Integer> shared) {linked=shared;return this;}
    static void hammer(ServerLevel level,Player player,Vec3 center) {
        var direction=Vec3.directionFromRotation(0,player.getYHeadRot());
        Set<Integer> group=new HashSet<>();
        int length=huskGear.i("hammer_shockwave_length");
        for(int i=0;i<length;i++) {
            boolean geyser=i==length-1;
            var location=center.add(direction.scale(i*2.25+(geyser?.25:0)));
            var pos=BlockPos.containing(location);
            if(!level.hasChunkAt(pos)) break;
            for(int n=0;n<4 && !level.getBlockState(pos).getCollisionShape(level,pos).isEmpty();n++) pos=pos.above();
            for(int n=0;n<4 && level.getBlockState(pos.below()).getCollisionShape(level,pos.below()).isEmpty();n++) pos=pos.below();
            var zone=create(level,"area_damage",player).delay(i*2).area(geyser?2:1,2.5f,2.5f,0,geyser?5:.4f,geyser?25:5,
                    geyser?0:huskGear.d("hammer_shockwave_knockback"),geyser?huskGear.d("hammer_geyser_knockback"):.05,false,true,0);
            zone.setPos(location.x,pos.getY(),location.z);
            zone.setYRot(player.getYHeadRot());
            zone.damage=huskGear.f("hammer_shockwave_damage");
            if(!geyser) zone.linked=group;
            level.addFreshEntity(zone);
        }
    }
    Shot bypass(boolean bypass) { getPersistentData().putBoolean("Bypass",bypass); return this; }
    boolean hitSuccessfully(LivingEntity e) { return struck.contains(e.getId()); }
    private static final TagKey<EntityType<?>> VINE_TARGETS=TagKey.create(Registries.ENTITY_TYPE,id("sentry_vine_targets"));
    private static final TagKey<EntityType<?>> CLOUD_SAFE=TagKey.create(Registries.ENTITY_TYPE,id("mutant_jungle_zombie_cant_hurt"));
    private void zone(ServerLevel level,LivingEntity owner) {
        var data=getPersistentData();
        int active=age-data.getIntOr("StartDelay",0);
        if(active<=0) return;
        int type=data.getIntOr("AreaType",0);
        float limit=data.getFloatOr("Limit",0),growth=data.getFloatOr("Growth",0);
        float width=Math.min(limit,data.getFloatOr("Size",0)+growth*(active-1));
        var bounds=new AABB(getX()-width/2,getY(),getZ()-width/2,getX()+width/2,getY()+data.getFloatOr("Height",0),getZ()+width/2);
        if(active==1 && type==2) Content.play(this,"entity.mutant_husk.geyser");
        if(type==2 && owner instanceof Mutant husk && husk.kind().equals("mutant_husk"))
            Terrain.geyser(level,husk,bounds,data.getBooleanOr("RedSand",false));
        if(!data.getBooleanOr("VineSweep",false) && (type==2 || active==1 || type>=3 && active%3==0 && (type!=4 || active<data.getIntOr("ExtraTime",0)-60)))
            fx(level,switch(type) {case 1->"sand"; case 2->"sand_geyser"; case 3->"poison_cloud"; case 4->"wither_gas"; default->"ground_trail";},position());
        for(var e:level.getEntitiesOfClass(LivingEntity.class,bounds,LivingEntity::isAlive)) {
            if(e==owner || e.isSpectator() || e instanceof Player creative && creative.isCreative()
                    || owner instanceof Mutant m && m.friendly(e)
                    || owner==null && (e.getType().builtInRegistryHolder().is(CLOUD_SAFE) || isAlliedTo(e) && !general.b("friendly_fire_on"))
                    || owner instanceof Player p && (e.isAlliedTo(p) || e.getType().builtInRegistryHolder().is(HAMMER_IMMUNE) || e instanceof Player other && !p.canHarmPlayer(other))) continue;
            if(owner instanceof Mutant vine && vine.kind().equals("sentry_vine") && vine.getTeam()==null && e.getTeam()==null
                    && !(e instanceof net.minecraft.world.entity.monster.Enemy) && !e.getType().builtInRegistryHolder().is(VINE_TARGETS)
                    && !jungleGear.b("vine_friendly_fire") && !general.b("friendly_fire_on")) continue;
            if(type==4) {
                var from=Vec3.atLowerCornerOf(BlockPos.of(data.getLongOr("SentFrom",0)));
                if(distanceTo(e)>width/2 || level.clip(new net.minecraft.world.level.ClipContext(from,e.getEyePosition(),
                        net.minecraft.world.level.ClipContext.Block.COLLIDER,net.minecraft.world.level.ClipContext.Fluid.NONE,this)).getType()!=HitResult.Type.MISS) continue;
                e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS,bone.i("wither_breath_blindness_length")));
                e.addEffect(new MobEffectInstance(MobEffects.WITHER,bone.i("wither_breath_wither_length"),bone.i("wither_breath_wither_level")));
                e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,bone.i("wither_breath_slowness_length"),bone.i("wither_breath_slowness_level")));
                e.addEffect(new MobEffectInstance(FATIGUE,bone.i("wither_breath_slowness_length")));
                continue;
            }
            if(type==3 && !e.canBeAffected(new MobEffectInstance(MobEffects.POISON))) continue;
            float amount=type==3?Math.min(damage,e.getHealth()-1):damage;
            if(amount<=0 || !data.getBooleanOr("Continuous",false) && !linked.add(e.getId())) continue;
            var source=switch(type) {
                case 2 -> Content.damage("geyser",this,owner);
                case 3 -> Content.damage("poison_cloud",this,owner);
                default -> owner instanceof Player p?damageSources().playerAttack(p):damageSources().mobAttack(owner);
            };
            if(Mutant.hitWithCooldown(e,source,amount,data.getBooleanOr("Bypass",false))) {
                struck.add(e.getId());
                if(data.getBooleanOr("VineSweep",false)) {
                    var options=owner instanceof Mutant m && m.kind().equals("sentry_vine")?jungleGear:jungle;
                    e.addEffect(new MobEffectInstance(MobEffects.POISON,options.i("vine_attack_poison_length"),options.i("vine_attack_poison_level")));
                }
            }
            double horizontal=data.getDoubleOr("Horizontal",0),vertical=data.getDoubleOr("Vertical",0);
            boolean directional=data.getBooleanOr("Directional",false);
            if((horizontal>0 || vertical>0) && (directional || distanceTo(e)>=.5)) {
                var delta=e.position().subtract(position()).multiply(1,0,1);
                var dir=directional?Vec3.directionFromRotation(0,getYRot()):delta.scale(1/Math.max(.001,delta.lengthSqr()));
                Gear.push(e,dir.scale(horizontal).add(0,vertical,0));
            }
            disable(e,data.getIntOr("DisableShield",0));
        }
        if((width+growth>=limit || growth<=0) && ++fuse>=data.getIntOr("ExtraTime",0)) discard();
    }
    private static final TagKey<EntityType<?>> HAMMER_IMMUNE=TagKey.create(Registries.ENTITY_TYPE,id("husk_hammer_shockwave_cant_hurt"));
    static void disable(LivingEntity e,int duration) {
        if(duration>0 && e instanceof Player p && p.isBlocking()) {
            p.getCooldowns().addCooldown(p.getUseItem(),duration);
            p.stopUsingItem();
        }
    }
    void hatch(boolean scatter) {
        if(!(level() instanceof ServerLevel server)) return;
        if(scatter) {
            entityData.set(FRAGMENT,true);
            getPersistentData().putBoolean("Egg",true);
            setGlowingTag(general.b("mutant_parts_glow_on") || blaze.b("parts_glow"));
            shoot(server.getRandom().nextDouble()-.5,.5,server.getRandom().nextDouble()-.5,.7f,2);
            server.addFreshEntity(this);
        } else {
            var child=MOBS.get("rodling").get().create(server,net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
            if(child==null) return;
            child.setPos(position());
            getPersistentData().read("Tamer",UUIDUtil.CODEC).ifPresent(child::adopt);
            server.addFreshEntity(child);
        }
    }
    static void boneParts(ServerLevel world,Mutant mob) {
        String[] kinds={"pelvis","skull","rib","limb","shoulder_pad"};
        for(int index=0;index<18;index++) {
            int kind=index<2?index:index<8?2:index<16?3:4;
            double x=(index%2==0?1:-1)*switch(kind) {case 2->.25;case 3->index<12?.5:.75;case 4->.5;default->0;};
            double y=switch(kind) {case 0->2;case 1->3.5;case 2->2.5+(index/2-1)*.25;case 3->new double[]{.5,1.5,2,3}[index/2-4];default->3.25;};
            var part=create(world,"mutant_wither_skeleton_body_part",mob);
            part.setPos(mob.position().add(x,y,kind==1?1:kind==4?.5:0));
            part.setItem(new ItemStack(item("mutant_wither_skeleton_"+kinds[kind])));
            part.entityData.set(FRAGMENT,true);
            part.setGlowingTag(general.b("mutant_parts_glow_on") || bone.b("parts_glow"));
            part.damage=mob.power(bone.d("part_collision_damage")/STATS.get(mob.kind()).damage());
            part.shoot(x+world.getRandom().nextDouble()-.5,.5,world.getRandom().nextDouble()-.5,.5f,2);
            world.addFreshEntity(part);
        }
    }
    static void scatter(ServerLevel world,Mutant mob,DamageSource cause,String table,int count) {
        var pool=world.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE,id("entities/"+table)));
        var params=new LootParams.Builder(world).withParameter(LootContextParams.THIS_ENTITY,mob)
                .withParameter(LootContextParams.ORIGIN,mob.position()).withParameter(LootContextParams.DAMAGE_SOURCE,cause)
                .withOptionalParameter(LootContextParams.ATTACKING_ENTITY,cause.getEntity())
                .withOptionalParameter(LootContextParams.DIRECT_ATTACKING_ENTITY,cause.getDirectEntity()).create(LootContextParamSets.ENTITY);
        boolean blaze=table.equals("mutant_blaze_part");
        for(int roll=0;roll<count;roll++) pool.getRandomItems(params,stack->{
            if(!blaze) {mob.spawnAtLocation(world,stack);return;}
            for(int i=0;i<stack.getCount();i++) {
                var part=create(world,blaze?"mutant_blaze_rod_projectile":"mutant_wither_skeleton_body_part",mob);
                part.entityData.set(FRAGMENT,true);
                var config=blaze?Configs.blaze:bone;
                part.damage=mob.power(config.d("part_collision_damage")/STATS.get(mob.kind()).damage());
                part.setGlowingTag(general.b("mutant_parts_glow_on") || config.b("parts_glow"));
                part.setItem(stack.copyWithCount(1));
                part.shoot(world.getRandom().nextDouble()-.5,.45,world.getRandom().nextDouble()-.5,.52f,2);
                world.addFreshEntity(part);
            }
        });
    }
    @Override public boolean isPickable() {
        return "ice_cube".equals(kind) || "wither_bomb".equals(kind) || "custom_shulker_bullet".equals(kind) || entityData.get(FRAGMENT) || "mutant_shulker_bullet".equals(kind) || "mutant_blaze_fireball".equals(kind);
    }
    @Override public InteractionResult interact(Player p,InteractionHand hand,Vec3 location) {
        if("wither_bomb".equals(kind) && p==getOwner() && p.isShiftKeyDown() && p.getItemInHand(hand).isEmpty()) {
            if(level() instanceof ServerLevel world) { spawnAtLocation(world,item("wither_bomb")); discard(); }
            return level().isClientSide()?InteractionResult.SUCCESS:InteractionResult.CONSUME;
        }
        if(!entityData.get(FRAGMENT) || getPersistentData().getBooleanOr("Egg",false)) return InteractionResult.PASS;
        if(!level().isClientSide() && isAlive() && p.addItem(getItem().copy())) discard();
        return level().isClientSide()?InteractionResult.SUCCESS:InteractionResult.CONSUME;
    }
    @Override public boolean hurtServer(net.minecraft.server.level.ServerLevel damageLevel,DamageSource damageSource,float amount) {
        if(level().isClientSide()) return false;
        if(kind.equals("ice_cube")) {
            if(age>=getPersistentData().getIntOr("NextCrack",0)) crack();
            return true;
        }
        if(kind.equals("custom_shulker_bullet")) { discard();return true; }
        if(!(damageSource.getEntity() instanceof LivingEntity attacker)) return false;
        if(kind.equals("mutant_shulker_bullet")) {
            if(age<getPersistentData().getIntOr("ImmuneUntil",0)) return false;
            getPersistentData().putInt("ImmuneUntil",age+60);
            fuse=0;
            shootFromRotation(attacker,attacker.getXRot(),attacker.getYRot(),0,.5f,1);
            hurtMarked=true;
            int remaining=getPersistentData().getIntOr("Hits",0)+1;
            getPersistentData().putInt("Hits",remaining);
            entityData.set(VARIANT,remaining);
            if(remaining>=shell.i("mutant_shulker_bullet_hits")) discard();
            return true;
        }
        if(kind.equals("mutant_blaze_fireball")) {
            setOwner(attacker);setDeltaMovement(attacker.getLookAngle().scale(1.2));hurtMarked=true;
            return true;
        }
        return false;
    }
    private void crack() {
        getPersistentData().putInt("NextCrack",age+3);
        entityData.set(VARIANT,++fuse);
        if(fuse>=4) {
            if(getOwner() instanceof LivingEntity victim) {
                victim.removeEffect(FREEZE);
                victim.setIsInPowderSnow(false);
                victim.setTicksFrozen(0);
            }
            discard();
        }
        playSound(net.minecraft.sounds.SoundEvents.GLASS_BREAK,1,.75f+fuse*.1f);
    }
    private static final TagKey<EntityType<?>> BOMB_PASSIVE=TagKey.create(Registries.ENTITY_TYPE,id("wither_bomb_isnt_triggered_by"));
    private static final TagKey<net.minecraft.world.level.block.Block> PASS_THROUGH=Terrain.tag("mutant_shulker_bullet_flies_through");
    private final boolean anchored;
    private TagKey<EntityType<?>> noHit,noHurt;
    private void filterTags(Entity owner) {
        String base=switch(kind) {
            case "custom_shulker_bullet" -> getPersistentData().getBooleanOr("TrapBullet",false)
                    ?"mutant_shulker_trap_shulker_bullet":"mutant_shulker_turret_shulker_bullet";
            case "mutant_blaze_fireball","mutant_blaze_rod_projectile","wither_bomb" -> kind;
            case "rodling_fireball" -> owner instanceof Mutant m && m.isPet()?"tamed_rodling_fireball":"hostile_rodling_fireball";
            default -> (owner instanceof Mutant m?m.kind():"player")+"_"+(kind.equals("custom_shulker_bullet")?"shulker_bullet":kind);
        };
        noHit=TagKey.create(Registries.ENTITY_TYPE,id(base+"_cant_hit"));
        noHurt=TagKey.create(Registries.ENTITY_TYPE,id(base+"_cant_hurt"));
    }
    // 死亡弹幕可以晚于施法者移除，反弹换主时同步清理旧归属。
    private Mutant deathCaster;
    @Override public Entity getOwner() {
        Entity live=super.getOwner();
        return live!=null?live:deathCaster;
    }
    @Override public void setOwner(Entity source) {
        deathCaster=source instanceof Mutant m && m.isDeadOrDying() &&
                ("mutant_blaze_fireball".equals(kind) || "mutant_shulker_bullet".equals(kind))?m:null;
        super.setOwner(source);
        if(kind!=null && source!=null) filterTags(source);
    }
    private final Set<Integer> struck=new HashSet<>();

    Shot(EntityType<? extends Shot> type,Level level,String key) {
        super(type,level);
        kind=key;
        anchored=switch(key) {
            case "mutation_cloud","area_damage","ice_cube","icicle_spike","mutant_blaze_shields","zombie_resurrection" -> true;
            default -> false;
        };
        if (key.equals("mutant_blaze_rod_projectile")) setItem(new ItemStack(Items.BLAZE_ROD));
    }
    @Override protected Item getDefaultItem() { return Items.FIRE_CHARGE; }
    static Shot create(ServerLevel server,String type,LivingEntity owner) {
        var shot=Objects.requireNonNull(SHOTS.get(type).get().create(server,net.minecraft.world.entity.EntitySpawnReason.TRIGGERED));
        if(type.equals("custom_shulker_bullet") && owner instanceof Mutant trap && trap.kind().endsWith("_trap"))
            shot.getPersistentData().putBoolean("TrapBullet",true);
        shot.setOwner(owner);
        shot.setPos(owner.getX(),owner.getEyeY()-.12,owner.getZ());
        return shot;
    }
    static void fire(ServerLevel server,String type,LivingEntity user,LivingEntity victim,float power,float speed) {
        Shot shot=create(server,type,user);
        shot.damage=power;
        if(user instanceof Mutant m) {
            double base=STATS.get(m.kind()).damage();
            double value=switch(type) {
                case "mutant_blaze_fireball" -> blaze.d("fireball_damage");
                case "mutant_blaze_rod_projectile" -> blaze.d("rod_damage");
                case "rodling_fireball" -> rod.d(m.isPet()?"tamed_fireball_damage":"hostile_fireball_damage");
                case "mutant_shulker_bullet" -> m.kind().endsWith("_turret")?shellGear.d("turret_mutant_shulker_bullet_damage"):shell.d("mutant_shulker_bullet_damage");
                case "custom_shulker_bullet" -> shellGear.d(m.kind().endsWith("_trap")?"trap_shulker_bullet_damage":"turret_shulker_bullet_damage");
                case "sand_boulder" -> husk.d("sand_boulder_damage");
                case "thrown_icicle" -> frost.d("thrown_icicle_damage");
                case "wither_slash" -> {
                    shot.strong=power>m.power(1);
                    yield bone.d(shot.strong?"big_wither_slash_damage":"wither_slash_damage");
                }
                default -> -1;
            };
            if(value>=0) shot.damage=m.power(value/base);
        }
        Vec3 aim=user.getLookAngle();
        if (victim!=null) {
            shot.target=victim.getUUID();
            aim=victim.getEyePosition().subtract(shot.position());
        }
        shot.shoot(aim.x,aim.y,aim.z,speed,.5f);
        server.addFreshEntity(shot);
    }
    static void fx(ServerLevel world,String name,Vec3 pos) {
        world.sendParticles(FX.get(name).get(),pos.x,pos.y,pos.z,2,.15,.12,.15,.01);
    }
    static void bindIce(LivingEntity e) {
        if (e.level() instanceof ServerLevel server && !e.getPersistentData().read("MutantIce",UUIDUtil.CODEC).isPresent()) {
            var cube=create(server,"ice_cube",e);
            cube.setPos(e.position());
            if(server.addFreshEntity(cube)) e.getPersistentData().store("MutantIce",UUIDUtil.CODEC,cube.getUUID());
        } else if(e.level() instanceof ServerLevel server && server.getEntity(e.getPersistentData().read("MutantIce",UUIDUtil.CODEC).orElseThrow())==null)
            e.getPersistentData().remove("MutantIce");
    }
    @Override protected double getDefaultGravity() {
        if(entityData.get(FRAGMENT)) return .05;
        return switch(kind) {
            case "wither_bomb","mutant_wither_skeleton_body_part","thrown_mutation_potion" -> .05;
            case "sand_boulder","giant_snowball" -> .025;
            default -> 0;
        };
    }
    @Override protected boolean canHitEntity(Entity e) {
        if(e instanceof BlazeShieldPart part && (getOwner()==part.getParent() || !part.isPickable())) return false;
        if(noHit==null && (getOwner()!=null || kind.equals("custom_shulker_bullet"))) filterTags(getOwner());
        return (!kind.equals("wither_bomb") || !e.getType().builtInRegistryHolder().is(BOMB_PASSIVE)) && (noHit==null || !e.getType().builtInRegistryHolder().is(noHit)) && super.canHitEntity(e) && e!=getOwner() && !(e instanceof Shot) && !struck.contains(e.getId())
                && !(getOwner() instanceof Mutant m && m.friendly(e));
    }
    @Override public void tick() {
        age++;
        if(!level().isClientSide() && kind.equals("rodling_fireball") && getOwner() instanceof Mutant rodling
                && rodling.isPet() && rodling.attackMode()==2) {
            discard();
            return;
        }
        if(entityData.get(FRAGMENT)) {
            baseTick();
            boolean hot=kind.equals("mutant_blaze_rod_projectile");
            if(!level().isClientSide() && getPersistentData().getBooleanOr("Egg",false) && (onGround() || age>=60)) {hatch(false);discard();return;}
            if(age>(hot?blaze:bone).i("part_persist_length")) {discard();return;}
            if(!onGround() && level() instanceof ServerLevel world) {
                for(var e:world.getEntitiesOfClass(LivingEntity.class,getBoundingBox(),v->v!=getOwner() && v.isAlive())) {
                    if(!struck.add(e.getId())) continue;
                    e.hurtServer(world,damageSources().thrown(this,getOwner()),damage);
                    if(hot) e.igniteForSeconds(blaze.i("part_fire_length"));
                    else e.addEffect(new MobEffectInstance(MobEffects.WITHER,bone.i("part_collision_wither_mobs_length"),bone.i("part_collision_wither_mobs_level")));
                }
            }
            if(isInLava()) setDeltaMovement(getDeltaMovement().multiply(.8,0,.8).add(0,.1,0));
            if(!onGround()) {
                setDeltaMovement(getDeltaMovement().scale(.98).add(0,-.05,0));
                move(MoverType.SELF,getDeltaMovement());
            } else setDeltaMovement(Vec3.ZERO);
            return;
        }
        if(level().isClientSide() && kind.equals("rodling_fireball") && getOwner() instanceof Mutant pet && pet.soul() && pet.particles())
            level().addParticle(net.minecraft.core.particles.ParticleTypes.SOUL_FIRE_FLAME,getX(),getY(),getZ(),0,.01,0);
        if (level().isClientSide() && age%2==0 && !(kind.equals("rodling_fireball") && getOwner() instanceof Mutant pet && (pet.soul() || !pet.particles()))) {
            String effect=switch(kind) {
                case "mutant_shulker_bullet","custom_shulker_bullet" -> "mutant_shulker_bullet";
                case "rodling_fireball","mutant_blaze_fireball","mutant_blaze_rod_projectile" -> "fire_trail";
                case "wither_bomb" -> null;
                case "wither_slash" -> "wither_gas";
                case "giant_snowball","thrown_icicle" -> "motion_snowstorm";
                default -> null;
            };
            if(effect!=null) level().addParticle(FX.get(effect).get(),getX(),getY(),getZ(),0,.01,0);
        }
        if(!anchored && !level().isClientSide() && !level().hasChunkAt(BlockPos.containing(position().add(getDeltaMovement())))) {
            discard();
            return;
        }
        if (anchored || kind.equals("wither_bomb") && isNoGravity()) baseTick();
        else super.tick();
        if (isRemoved() || !(level() instanceof ServerLevel server)) return;
        if (kind.equals("mutation_cloud")) { Mutations.tick(this,server); return; }
        if(kind.equals("wither_bomb")) { bomb(server);return; }
        if(kind.equals("mutant_blaze_shields") && (!(getOwner() instanceof LivingEntity guard) || !guard.isAlive())) {
            var candidates=server.getEntitiesOfClass(LivingEntity.class,getBoundingBox(),v->v.isAlive() && !v.isSpectator()
                    && !v.getPersistentData().read("GuardSource",UUIDUtil.CODEC).isPresent());
            if(candidates.isEmpty() || progress()<=0) {discard();return;}
            var next=candidates.get(random.nextInt(candidates.size()));
            setOwner(next);
            next.addTag("mutantmore.flame_guard");
            next.getPersistentData().store("GuardSource",UUIDUtil.CODEC,getUUID());
            next.getPersistentData().putInt("FlameGuard",progress());
        }
        if(kind.equals("thrown_mutation_potion")) {
            if(age>200) discard();
            return;
        }
        if(kind.equals("area_damage") && getPersistentData().getIntOr("AreaType",0)==3 && !(getOwner() instanceof LivingEntity)) {
            zone(server,null);
            return;
        }
        if(kind.equals("custom_shulker_bullet")) { guide(server);return; }
        if(!(getOwner() instanceof LivingEntity source)) { discard();return; }
        switch(kind) {
            case "ice_cube" -> {
                if(!source.isAlive()) {discard();return;}
                source.setPos(position());
                source.setDeltaMovement(Vec3.ZERO);
                source.setIsInPowderSnow(true);
                source.setTicksFrozen(200);
                if(!(source instanceof Player) && age%30==0) crack();
            }
            case "mutant_blaze_shields" -> {
                setPos(source.position());
                var tag=source.getPersistentData();
                if(!source.isAlive() || source.isSpectator() || tag.getIntOr("FlameGuard",0)<=0 || !getUUID().equals(tag.read("GuardSource",UUIDUtil.CODEC).orElse(null))) discard();
                else entityData.set(PROGRESS,tag.getIntOr("FlameGuard",0));
            }
            case "sand_boulder" -> {
                boolean mob=source instanceof Mutant;
                if(age>=(mob?husk.i("sand_boulder_lifespan"):huskGear.i("cannon_sand_boulder_lifespan"))) { discard();return; }
                setDeltaMovement(getDeltaMovement().scale(1.01));
                for(var v:server.getEntitiesOfClass(LivingEntity.class,getBoundingBox(),this::canHitEntity)) {
                    apply(source,v);
                    struck.add(v.getId());
                }
                if(mob?husk.b("sand_boulder_griefing"):huskGear.b("cannon_griefing"))
                    Terrain.trail(server,source,getBoundingBox(),mob?getPersistentData().getBooleanOr("RedSand",false):server.getBlockState(blockPosition().below()).is(Terrain.RED));
                if(age%2==0) {
                    var sand=getPersistentData().getBooleanOr("RedSand",false)?net.minecraft.world.level.block.Blocks.RED_SAND:net.minecraft.world.level.block.Blocks.SAND;
                    server.sendParticles(new net.minecraft.core.particles.BlockParticleOption(net.minecraft.core.particles.ParticleTypes.BLOCK,sand.defaultBlockState()),
                            getX(),getY(),getZ(),4,.4,.2,.4,.08);
                }
            }
            case "mutant_shulker_bullet" -> guide(server);
            case "area_damage" -> zone(server,source);
            case "icicle_spike" -> {
                int t=age-getPersistentData().getIntOr("StartDelay",0);
                if(t==2) splash(server,source,1.75);
                if(t>=60) discard();
            }
            case "zombie_resurrection" -> {
                int t=age-getPersistentData().getIntOr("StartDelay",0);
                if(t==1) Content.play(this,"entity.zombie_resurrection");
                if(t>=91) {
                    var cfg=source instanceof Mutant m && m.kind().equals("mutant_frozen_zombie")?frost:husk;
                    var data=getPersistentData();
                    String name=data.contains("Summon")?data.getStringOr("Summon",""):cfg.text("roar_summoned_zombie_type");
                    var id=Identifier.tryParse(name);
                    var fallback=cfg==frost?EntityType.ZOMBIE:EntityType.HUSK;
                    EntityType<?> type=id==null?fallback:BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(fallback);
                    if(type.create(server,net.minecraft.world.entity.EntitySpawnReason.TRIGGERED) instanceof Mob risen) {
                        risen.setPos(position());
                        risen.getPersistentData().store("Summoner",UUIDUtil.CODEC,source.getUUID());
                        risen.finalizeSpawn(server,server.getCurrentDifficultyAt(blockPosition()),EntitySpawnReason.MOB_SUMMONED,null);
                        risen.setBaby(false);
                        if(source instanceof Mob m) risen.setTarget(m.getTarget());
                        if(source.getTeam()!=null) server.getScoreboard().addPlayerToTeam(risen.getScoreboardName(),source.getTeam());
                        server.addFreshEntity(risen);
                    }
                    discard();
                }
            }
            case "mutant_blaze_rod_projectile" -> { if(age>=1200) discard(); }
            default -> { if(age>200) discard(); }
        }
    }

    private void guide(ServerLevel server) {
        boolean small=kind.equals("custom_shulker_bullet");
        if(small && server.getDifficulty()==net.minecraft.world.Difficulty.PEACEFUL) {discard();return;}
        var data=getPersistentData();
        if(age>1200) {discard();return;}
        if(age<data.getIntOr("ImmuneUntil",0) || age<data.getIntOr("GuideDelay",0)) return;
        if(!small && age>20 && getOwner()!=null && distanceTo(getOwner())<=getOwner().getBbWidth()*2) {
            var away=position().subtract(getOwner().position()).normalize().multiply(.3,0,.3);
            setDeltaMovement(getDeltaMovement().add(away));
        }
        if(target==null || !(server.getEntity(target) instanceof LivingEntity victim) || !victim.isAlive() || victim.isSpectator()) {
            if(small) setDeltaMovement(getDeltaMovement().add(0,-.04,0));
            return;
        }
        Vec3 delta=victim.getBoundingBox().getCenter().subtract(position());
        Vec3 desired=new Vec3(data.getDoubleOr("VX",0),data.getDoubleOr("VY",0),data.getDoubleOr("VZ",0));
        if(small) {
            Direction previous=Direction.from3DDataValue(data.getIntOr("Dir",0));
            if(--fuse<=0 || !server.isEmptyBlock(blockPosition().relative(previous)) || delta.length()<2
                    || Math.abs(delta.dot(previous.getUnitVec3()))<.5) {
                var routes=new ArrayList<Direction>();
                for(var dir:Direction.values()) {
                    if(dir.getAxis()!=previous.getAxis() && delta.dot(dir.getUnitVec3())>0
                            && server.isEmptyBlock(blockPosition().relative(dir))) routes.add(dir);
                }
                var dir=routes.isEmpty()?Direction.values()[random.nextInt(6)]:routes.get(random.nextInt(routes.size()));
                data.putInt("Dir",dir.get3DDataValue());
                desired=(delta.length()<2?delta.normalize():dir.getUnitVec3()).scale(.15);
                fuse=10+10*random.nextInt(5);
            }
            desired=desired.scale(1.025);
            desired=new Vec3(Math.clamp(desired.x,-1,1),Math.clamp(desired.y,-1,1),Math.clamp(desired.z,-1,1));
        } else if(fuse<=0 || delta.length()>=7.5 && --fuse<=0) {
            desired=delta.normalize().scale(1.25);
            fuse=20;
        }
        data.putDouble("VX",desired.x);
        data.putDouble("VY",desired.y);
        data.putDouble("VZ",desired.z);
        setDeltaMovement(getDeltaMovement().lerp(desired,small?.2:.1));
    }

    private void bomb(ServerLevel server) {
        if(!isNoGravity() || age<=getPersistentData().getIntOr("Deploy",0)) return;
        if(fuse==0) {
            double range=boneGear.d("bomb_detection_range");
            if(!strong && server.getEntitiesOfClass(LivingEntity.class,getBoundingBox().inflate(range),
                    v->v!=getOwner() && !v.isInvulnerable() && v.isAlive() && !v.isSpectator() && !v.getType().builtInRegistryHolder().is(BOMB_PASSIVE)
                            && !(v instanceof Player p && p.isCreative()) && v.hasLineOfSight(this)).isEmpty()) return;
            fuse=67;
            Content.play(this,"item.wither_bomb.open");
        } else fuse--;
        entityData.set(PROGRESS,67-fuse);
        if(fuse<=1) {discard();return;}
        if(fuse<=55) server.sendParticles(FX.get("wither_bomb").get(),getX(),getY()+.25,getZ(),8,0,0,0,0);
        if(fuse>37) return;
        var victims=server.getEntitiesOfClass(LivingEntity.class,getBoundingBox().inflate(boneGear.d("bomb_damage_range")),
                e->e.isAlive() && !e.isSpectator() && !e.getType().builtInRegistryHolder().is(BOMB_IMMUNE));
        for(var v:victims) {
            if(v.tickCount%Math.max(1,boneGear.i("bomb_damage_interval"))==0) {
                v.invulnerableTime=0;
                v.hurtServer(server,damageSources().magic(),boneGear.f("bomb_damage"));
            }
            v.addEffect(new MobEffectInstance(MobEffects.WITHER,boneGear.i("bomb_wither_length"),boneGear.i("bomb_wither_level")));
            v.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,boneGear.i("bomb_slowness_length"),boneGear.i("bomb_slowness_level")));
            v.addEffect(new MobEffectInstance(FATIGUE,boneGear.i("bomb_slowness_length")));
            v.addEffect(new MobEffectInstance(MobEffects.BLINDNESS,boneGear.i("bomb_blindness_length")));
        }
    }
    private static final TagKey<EntityType<?>> BOMB_IMMUNE=TagKey.create(Registries.ENTITY_TYPE,id("wither_bomb_cant_hurt"));
    boolean canBlast(Entity entity) {
        var source=getOwner();
        if(source==null) return true;
        if(noHurt==null) filterTags(source);
        if(source instanceof Player shooter && entity instanceof Player player && !shooter.canHarmPlayer(player)) return false;
        return source!=entity && !entity.getType().builtInRegistryHolder().is(noHurt) && !source.isAlliedTo(entity)
                && !(source instanceof Mutant m && m.friendly(entity));
    }
    private void apply(LivingEntity source, LivingEntity victim) {
        if(noHurt==null) filterTags(source);
        if (victim.getType().builtInRegistryHolder().is(noHurt) || victim==source || source.isAlliedTo(victim) || source instanceof Mutant m && m.friendly(victim)) return;
        if(source instanceof Player p && victim instanceof Player v && !p.canHarmPlayer(v)) return;
        boolean player=source instanceof Player;
        boolean tamed=source instanceof Mutant m && m.isPet();
        if(kind.equals("giant_snowball")) {
            bindIce(victim);
            if(source instanceof Mutant m && victim==m.getTarget()) m.getPersistentData().putBoolean("WantsIceSmash",true);
            return;
        }
        String type=switch(kind) {
            case "mutant_blaze_fireball","rodling_fireball" -> "fire_resistance_bypassing_fireball";
            case "thrown_icicle","icicle_spike" -> "icicle";
            case "mutant_blaze_rod_projectile","mutant_shulker_bullet","sand_boulder","wither_slash" -> kind;
            default -> "";
        };
        if(kind.equals("thrown_icicle")) disable(victim,player?frostGear.i("charge_icicle_disable_shield_length"):frost.i("thrown_icicle_disable_shield_length"));
        boolean combo=source instanceof Mutant m && Configs.mob(m.kind())!=null && !m.kind().equals("rodling")
                ?Configs.mob(m.kind()).b("ignores_invulnerability_time"):kind.equals("thrown_icicle")
                || kind.equals("rodling_fireball") && rod.b(tamed?"tamed_ignores_invulnerability_time":"hostile_ignores_invulnerability_time");
        if(!Mutant.hitWithCooldown(victim,type.isEmpty()?damageSources().thrown(this,source):Content.damage(type,this,source),damage,combo)) return;
        switch(kind) {
            case "mutant_blaze_fireball" -> victim.igniteForSeconds(blaze.i("fireball_fire_length"));
            case "rodling_fireball" -> victim.igniteForSeconds(rod.i(tamed?"tamed_fireball_fire_length":"hostile_fireball_fire_length"));
            case "mutant_blaze_rod_projectile" -> victim.igniteForSeconds(blaze.i("rod_fire_length"));
            case "sand_boulder" -> Gear.push(victim,getDeltaMovement());
            case "wither_slash" -> {
                String prefix=player?"scimitar_wither_slash_":strong?"big_wither_slash_":"wither_slash_";
                var cfg=player?boneGear:bone;
                victim.forceAddEffect(new MobEffectInstance(MobEffects.WITHER,cfg.i(prefix+"wither_length"),cfg.i(prefix+"wither_level")),source);
                if(source instanceof Mutant m) m.leech(victim,cfg.f(prefix+"leech_amount"));
            }
            case "mutant_shulker_bullet" -> {
                boolean boss=source instanceof Mutant m && m.kind().equals("mutant_shulker");
                String prefix=player?"shield_bullet_":boss?"mutant_shulker_bullet_":"turret_mutant_shulker_bullet_";
                var cfg=boss?shell:shellGear;
                victim.forceAddEffect(new MobEffectInstance(MobEffects.LEVITATION,cfg.i(prefix+"levitation_length"),cfg.i(prefix+"levitation_level")),source);
            }
            case "thrown_icicle","icicle_spike" -> {
                var cfg=player?frostGear:frost;
                String prefix=player?"charge_icicle_":kind.equals("icicle_spike")?"icicle_slam_":"thrown_icicle_";
                var previous=victim.getEffect(FREEZE);
                int duration=cfg.i(prefix+"freezing_length")+(previous==null?0:previous.getDuration());
                victim.addEffect(new MobEffectInstance(FREEZE,duration,cfg.i(prefix+"freezing_level")));
                if(kind.equals("icicle_spike")) Gear.push(victim,new Vec3(0,.25,0));
            }
        }
    }
    private void splash(ServerLevel server,LivingEntity owner,double radius) {
        for(var e:server.getEntitiesOfClass(LivingEntity.class,getBoundingBox().inflate(radius),
                e->e.isAlive() && e.distanceToSqr(this)<=radius*radius)) apply(owner,e);
        fx(server,kind.equals("wither_bomb")?"wither_gas":"shockwave",position());
    }
    @Override protected ProjectileDeflection hitTargetOrDeflectSelf(HitResult hit) {
        // 冰锥一刻可跨过多个紧邻目标。沿同一段重新裁剪，保留墙体阻挡、偏转和事件否决。
        if(!(kind.equals("thrown_icicle") || kind.equals("wither_slash") || kind.equals("sand_boulder")) || level().isClientSide()) return super.hitTargetOrDeflectSelf(hit);
        while(true) {
            int before=struck.size();
            var result=super.hitTargetOrDeflectSelf(hit);
            if(isRemoved() || result!=ProjectileDeflection.NONE || struck.size()==before) return result;
            hit=ProjectileUtil.getHitResultOnMoveVector(this,this::canHitEntity);
            if(hit.getType()==HitResult.Type.MISS || EventHooks.onProjectileImpact(this,hit)) return result;
        }
    }
    @Override protected void onHit(HitResult hit) {
        if (!(level() instanceof ServerLevel server)) return;
        if(hit instanceof EntityHitResult result && result.getEntity() instanceof BlazeShieldPart part) {
            if(damage>0 && part.hurtServer(server,damageSources().thrown(this,getOwner()),damage) && !kind.equals("mutant_blaze_fireball")) {
                discard();return;
            }
        }
        if(kind.equals("mutant_shulker_bullet") && hit instanceof BlockHitResult contact
                && server.getBlockState(contact.getBlockPos()).is(PASS_THROUGH)) return;
        if(kind.equals("mutant_blaze_rod_projectile")) Content.play(this,"entity.mutant_blaze.rod_impact");
        if(kind.equals("mutant_shulker_bullet")) Content.play(this,"entity.mutant_shulker.projectile_impact");
        Vec3 origin=position();
        setPos(hit.getLocation());
        if (kind.equals("thrown_mutation_potion")) {
            server.levelEvent(2007,blockPosition(),3673433);
            if(getItem().is(item("incomplete_formula_y")) || getItem().is(item("incomplete_compound_z"))) {
                Terrain.unstable(server,this);
                discard();
                return;
            }
            var cloud=SHOTS.get("mutation_cloud").get().create(server,net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
            if (cloud!=null) {
                cloud.strong=strong;cloud.setOwner(getOwner());cloud.setPos(position());
                server.addFreshEntity(cloud);
                playSound(net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.getValue(id(strong?"item.compound_z.land":"item.formula_y.land")),1,1);
            }
            discard();
            return;
        }
        if(kind.equals("wither_bomb")) {
            if(hit instanceof BlockHitResult block && block.getDirection()==Direction.UP) {
                setDeltaMovement(Vec3.ZERO);
                setNoGravity(true);
                getPersistentData().putInt("Deploy",age);
                entityData.set(VISUAL_START,level().getGameTime());
                Content.play(this,"item.wither_bomb.deploy");
            } else setDeltaMovement(0,-.05,0);
            return;
        }
        // 陷阱完成消失动画后也允许子弹继续追踪，伤害归属随发射者的可用性确定。
        if(kind.equals("custom_shulker_bullet")) {
            LivingEntity shooter=getOwner() instanceof LivingEntity living?living:null;
            if(noHurt==null) filterTags(shooter);
            if(hit instanceof EntityHitResult contact && contact.getEntity() instanceof LivingEntity e
                    && !e.getType().builtInRegistryHolder().is(noHurt) && !(shooter instanceof Mutant m && m.friendly(e))
                    && e.hurtServer(server,damageSources().mobProjectile(this,shooter),damage)) {
                String prefix=getPersistentData().getBooleanOr("TrapBullet",false)?"trap_shulker_bullet_":"turret_shulker_bullet_";
                e.addEffect(new MobEffectInstance(MobEffects.LEVITATION,shellGear.i(prefix+"levitation_length"),shellGear.i(prefix+"levitation_level")),shooter);
            }
            discard();
            return;
        }
        if (!(getOwner() instanceof LivingEntity source)) {discard();return;}
        if(kind.equals("sand_boulder") && hit instanceof BlockHitResult block) {
            var velocity=getDeltaMovement();
            if(block.getDirection()==Direction.UP) {
                if(velocity.y<-.2) Shake.send(server,this,.15f,10,10);
                setDeltaMovement(velocity.x,Math.max(.05,-velocity.y*.5),velocity.z);
                setPos(getX(),getY()+.01,getZ());
                return;
            }
            if(server.isEmptyBlock(block.getBlockPos().above()) && server.isEmptyBlock(block.getBlockPos().above(2))) {
                setPos(getX(),block.getBlockPos().getY()+1.01,getZ());
                return;
            }
        }
        if(kind.equals("mutant_blaze_fireball") || kind.equals("mutant_shulker_bullet")) {
            boolean fire=kind.equals("mutant_blaze_fireball");
            if(fire && age>10 && hit instanceof EntityHitResult contact && contact.getEntity() instanceof Mutant victim
                    && victim.brain instanceof FireBrain brain) brain.stun(true);
            boolean boss=source instanceof Mutant m && m.kind().equals("mutant_shulker");
            var cfg=fire?blaze:boss?shell:shellGear;
            String prefix=fire?"fireball_":boss?"mutant_shulker_bullet_":source instanceof Player?"shield_bullet_":"turret_mutant_shulker_bullet_";
            double radius=Math.max(1,cfg.d(prefix+(fire?"explosion_radius":"explosion_size")));
            if(hit instanceof EntityHitResult e && e.getEntity() instanceof LivingEntity victim) apply(source,victim);
            float blast=fire?source instanceof Mutant m?m.power(blaze.d("fireball_explosion_damage")/STATS.get(m.kind()).damage()):blaze.f("fireball_explosion_damage"):damage;
            Terrain.blast(server,this,source,(float)radius,blast,cfg.b(prefix+"griefing"),
                    cfg.b(prefix+"griefing_drops_blocks"),fire && cfg.b("fireball_explosion_fire"));
            fx(server,fire?"fire_trail":"mutant_shulker_bullet",position());
        } else if(hit instanceof EntityHitResult entity && entity.getEntity() instanceof LivingEntity victim) {
            apply(source,victim);
            if(kind.equals("thrown_icicle") || kind.equals("sand_boulder") || kind.equals("wither_slash")) {
                struck.add(victim.getId());
                setPos(origin);
                return;
            }
        }
        if(kind.equals("mutant_blaze_rod_projectile") && source instanceof Mutant m) {
            if(getPersistentData().getBooleanOr("Rodling",false)) {
                var minion=MOBS.get("rodling").get().create(server,net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
                if(minion!=null) {
                    minion.setPos(position());
                    minion.own(m);
                    minion.equipRod(getPersistentData().getBooleanOr("Helmet",false),getPersistentData().getBooleanOr("Shields",false));
                    minion.setTarget(m.getTarget());
                    server.addFreshEntity(minion);
                }
            } else if(hit instanceof BlockHitResult block && blaze.b("rod_griefing")) {
                Terrain.breakRod(server,m,block.getBlockPos());
                if(blaze.b("rod_fire")) Terrain.ignite(server,m,block.getBlockPos());
            }
        }
        if(kind.equals("rodling_fireball") && source instanceof Mutant m && (m.isPet() || rod.b("hostile_fireball_griefing"))
                && hit instanceof BlockHitResult block) Terrain.ignite(server,m,block.getBlockPos().relative(block.getDirection()));
        discard();
    }
    @Override public void onRemovedFromLevel() {
        if(level() instanceof ServerLevel server && kind.equals("mutation_cloud")) Mutations.release(this,server);
        if(kind.equals("ice_cube") && getRemovalReason()!=null && getRemovalReason().shouldDestroy() && getOwner()!=null)
            getOwner().getPersistentData().remove("MutantIce");
        if(kind.equals("mutant_blaze_shields") && getOwner()!=null && getRemovalReason()!=null && getRemovalReason().shouldDestroy()) {
            var data=getOwner().getPersistentData();
            if(getUUID().equals(data.read("GuardSource",UUIDUtil.CODEC).orElse(null))) {
                getOwner().removeTag("mutantmore.flame_guard");
                data.remove("FlameGuard");data.remove("GuardSource");data.remove("GuardUntil");
            }
        }
        super.onRemovedFromLevel();
    }
    @Override public void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Fragment",entityData.get(FRAGMENT));
        tag.putInt("Fuse",fuse);
        tag.putInt("EffectProgress",progress());
        tag.putInt("Age",age);tag.putFloat("Power",damage);tag.putBoolean("Strong",strong);
        if(target!=null) tag.store("Target",UUIDUtil.CODEC,target);
    }
    @Override public void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(FRAGMENT,tag.getBooleanOr("Fragment",false));
        fuse=tag.getIntOr("Fuse",0);
        entityData.set(PROGRESS,tag.getIntOr("EffectProgress",0));
        age=tag.getIntOr("Age",0);damage=tag.getFloatOr("Power",0);strong=tag.getBooleanOr("Strong",false);
        tag.read("Target",UUIDUtil.CODEC).ifPresent(value->target=value);
    }
}
