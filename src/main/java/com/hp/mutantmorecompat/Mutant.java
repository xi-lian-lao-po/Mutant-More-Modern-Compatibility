package com.hp.mutantmorecompat;

import net.minecraft.core.UUIDUtil;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.registries.*;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.*;
import net.minecraft.world.*;
import net.minecraft.world.damagesource.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.*;
import static com.hp.mutantmorecompat.Content.*;

final class Mutant extends Monster {
    private static final org.slf4j.Logger LOG=com.mojang.logging.LogUtils.getLogger();
    private static final TagKey<EntityType<?>> PET_TARGETS=entityTag("tamed_rodling_targets"), PET_AVOID=entityTag("tamed_rodling_cant_target"),
            TRAP_IGNORE=entityTag("mutant_shulker_trap_wont_snap");
    private static final EntityDataAccessor<Boolean> PET=SynchedEntityData.defineId(Mutant.class,EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> SOUL=SynchedEntityData.defineId(Mutant.class,EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> FIGHTING=SynchedEntityData.defineId(Mutant.class,EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<String> ACTION=SynchedEntityData.defineId(Mutant.class,EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Long> START=SynchedEntityData.defineId(Mutant.class,EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> PHASE=SynchedEntityData.defineId(Mutant.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> SKIN=SynchedEntityData.defineId(Mutant.class,EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Boolean> HELMET=SynchedEntityData.defineId(Mutant.class,EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> SHIELDS=SynchedEntityData.defineId(Mutant.class,EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> GUARD=SynchedEntityData.defineId(Mutant.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SECTORS=SynchedEntityData.defineId(Mutant.class,EntityDataSerializers.INT);
    private final String key;
    private final ServerBossEvent bar;
    final TagKey<Block> walkable;
    private final TagKey<EntityType<?>> targets,avoid,safe;
    private final boolean boss,flying,stationary;
    private static final EntityDataAccessor<Integer> TOTAL=SynchedEntityData.defineId(Mutant.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> AIM=SynchedEntityData.defineId(Mutant.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> FLAGS=SynchedEntityData.defineId(Mutant.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ROUND=SynchedEntityData.defineId(Mutant.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> ANGER=SynchedEntityData.defineId(Mutant.class,EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> ROTATION=SynchedEntityData.defineId(Mutant.class,EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> ELEVATION=SynchedEntityData.defineId(Mutant.class,EntityDataSerializers.FLOAT);
    static final int AIR=1, CLOSED=2, DOWN=4, HEAD=8, BROKEN=16, STORM=32, ATTACHED=64, CHARGED=128;
    private static final EntityDataAccessor<Integer> ORDERS=SynchedEntityData.defineId(Mutant.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> MID_SHOT=SynchedEntityData.defineId(Mutant.class,EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> TOP_SHOT=SynchedEntityData.defineId(Mutant.class,EntityDataSerializers.LONG);
    private static final EntityDataAccessor<org.joml.Vector3fc> MID_AIM=SynchedEntityData.defineId(Mutant.class,EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<org.joml.Vector3fc> TOP_AIM=SynchedEntityData.defineId(Mutant.class,EntityDataSerializers.VECTOR3);
    final Brain brain;
    private final BlazeShieldPart[] parts;
    private int hitCounter,regen,lastLavaStep,hurtClear;
    int revives,stormTicks;
    UUID owner;
    Vec3 direction=Vec3.ZERO;
    private int lastDefense,lastAssist;
    final Set<Integer> hit=new HashSet<>();
    private DamageSource fatal;
    private UUID killer;
    private boolean pendingLoot;
    UUID killer() {return killer;}

    Mutant(EntityType<? extends Mutant> type,Level world,String key) {
        super(type,world);
        this.key=key;
        stationary=STATS.get(key).speed()==0;
        boss=key.startsWith("mutant_") && !stationary;
        flying=key.equals("mutant_blaze") || key.equals("mutant_phantom") || key.equals("rodling") || key.equals("concoction_w");
        walkable=Terrain.tag(key+"_walks_through");
        String prefix=key.equals("rodling")?"hostile_rodling":key;
        targets=entityTag(prefix+"_targets");
        avoid=entityTag(prefix+"_cant_target");
        safe=entityTag(prefix+"_cant_hurt");
        setNoGravity(flying && !key.equals("mutant_blaze"));
        xpReward=boss?Configs.mob(key).i("exp_reward"):key.equals("rodling")?Configs.rod.i("hostile_exp_reward"):0;
        bar=boss?new ServerBossEvent(java.util.UUID.randomUUID(),getDisplayName(),BossEvent.BossBarColor.PURPLE,BossEvent.BossBarOverlay.PROGRESS):null;
        parts=new BlazeShieldPart[key.equals("mutant_blaze")?7:0];
        for(int i=0;i<parts.length;i++) parts[i]=new BlazeShieldPart(this,i);
        if(parts.length>0) {
            setId(ENTITY_COUNTER.getAndAdd(8)+1);
            phase(7);
            moveControl=new MutantNavigation.Turn(this);
        }
        brain=switch(key) {
            case "mutant_wither_skeleton" -> new BoneBrain(this);
            case "mutant_blaze" -> new FireBrain(this);
            case "mutant_shulker" -> new ShellBrain(this);
            case "mutant_hoglin","mutant_phantom" -> new BeastBrain(this);
            case "mutant_frozen_zombie","mutant_jungle_zombie","mutant_husk" -> new UndeadBrain(this);
            default -> new SupportBrain(this);
        };
        if(boss) {
            goalSelector.addGoal(1,new FloatGoal(this));
            goalSelector.addGoal(6,new WaterAvoidingRandomStrollGoal(this,1) {
                @Override public boolean canUse() {return getTarget()==null && action().isEmpty() && !flag(AIR) && super.canUse();}
            });
        }
        if(key.equals("concoction_w")) {setInvulnerable(true);return;}
        if(key.endsWith("_trap")) return;
        targetSelector.addGoal(0,new HurtByTargetGoal(this).setUnseenMemoryTicks(6000));
        targetSelector.addGoal(1,new NearestAttackableTargetGoal<>(this,Player.class,10,true,false,
                (p,server)->!isPet() && (boss || !stationary || owner!=null) && canAttack(p)) {
            @Override protected AABB getTargetSearchArea(double distance) {return Mutant.this.getBoundingBox().inflate(distance);}
        }.setUnseenMemoryTicks(6000));
        targetSelector.addGoal(2,new NearestAttackableTargetGoal<>(this,LivingEntity.class,10,true,false,
                (e,server)->!(e instanceof Player) && canAttack(e) && (!isPet() || !key.equals("rodling") || attackMode()==0)
                    && (e.getType().builtInRegistryHolder().is(isPet() && key.equals("rodling")?PET_TARGETS:targets)
                    || (isPet() || stationary && owner==null) && e instanceof Enemy
                    || e instanceof net.minecraft.world.entity.animal.turtle.Turtle && e.isBaby() && !e.isInWater()
                        && Set.of("mutant_wither_skeleton","mutant_jungle_zombie","mutant_frozen_zombie","mutant_husk").contains(key)
                        && Configs.mob(key).b("attacks_baby_turtles"))) {
            @Override protected AABB getTargetSearchArea(double distance) {
                return Mutant.this.getBoundingBox().inflate(boss?Configs.mob(key).d("follow_non_player_distance"):distance);
            }
        });
    }
    @Override protected net.minecraft.world.entity.ai.navigation.PathNavigation createNavigation(Level level) {
        return new MutantNavigation(this,level);
    }
    @Override public boolean requiresCustomPersistence() {
        return super.requiresCustomPersistence() || isPet() || stationary || hasCustomName() || "concoction_w".equals(key)
                || getPersistentData().getBooleanOr("SpawnedInStructure",false) || boss && !Configs.general.b("mutant_despawning_on") && !Configs.mob(key).b("despawns");
    }
    @Override public boolean isMultipartEntity() {return parts!=null && parts.length>0;}
    @Override public BlazeShieldPart[] getParts() {return parts;}
    @Override public void setId(int id) {
        super.setId(id);
        if(parts!=null) for(int i=0;i<parts.length;i++) parts[i].setId(id+i+1);
    }
    @Override public void tick() {
        super.tick();
        for(var part:parts) part.align();
    }
    private static TagKey<EntityType<?>> entityTag(String name) { return TagKey.create(Registries.ENTITY_TYPE,id(name)); }
    @Override protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(PET,false); data.define(SOUL,false);
        data.define(HELMET,false); data.define(SHIELDS,false); data.define(GUARD,0); data.define(SECTORS,127);
        data.define(ORDERS,0);data.define(MID_SHOT,-100L);data.define(TOP_SHOT,-100L);
        data.define(MID_AIM,new org.joml.Vector3f());data.define(TOP_AIM,new org.joml.Vector3f());
        data.define(TOTAL,0); data.define(AIM,-1); data.define(FLAGS,0); data.define(ROUND,0);
        data.define(ANGER,0f);data.define(ROTATION,0f); data.define(ELEVATION,0f);
        data.define(FIGHTING,false);
        data.define(ACTION,""); data.define(START,0L); data.define(PHASE,0); data.define(SKIN,"");
    }
    boolean inCombat() {return entityData.get(FIGHTING);}
    String kind() { return key; }
    String action() { return entityData.get(ACTION); }
    int elapsed() { return (int)Math.max(0,level().getGameTime()-entityData.get(START)); }
    int phase() { return entityData.get(PHASE); }
    void phase(int state) { entityData.set(PHASE,state); }
    void equipRod(boolean helmet,boolean shields) {
        entityData.set(HELMET,helmet);
        entityData.set(SHIELDS,shields);
        entityData.set(GUARD,shields?2:0);
    }
    void inheritColor(DyeColor dye) { if(dye!=null) entityData.set(SKIN,dye.getName()); }
    String skin() { return entityData.get(SKIN); }
    void adopt(UUID player) {owner=player;entityData.set(PET,true);xpReward=0;setTarget(null);}
    void own(Entity source) { owner=source.getUUID(); entityData.set(PET,source instanceof Player);setTarget(null); }
    boolean isPet() {return entityData.get(PET);}
    boolean helmet() {return entityData.get(HELMET);}
    boolean shields() {return entityData.get(SHIELDS);}
    int guard() {return entityData.get(GUARD);}
    boolean owned() {return owner!=null;}
    boolean sector(int i) {return (entityData.get(SECTORS)&(1<<i))!=0;}
    float shieldAngle(float partial) {return (float)(-((level().getGameTime()%62831853L)+(double)partial)*.2182 % (Math.PI*2));}
    boolean shieldActive(int i) {return isAlive() && sector(i) && !action().equals("stun");}
    void shieldsMask(int mask) {entityData.set(SECTORS,mask);phase(Integer.bitCount(mask));}
    int mask() {return entityData.get(SECTORS);}
    int duration() {return entityData.get(TOTAL);}
    int aimedId() {return entityData.get(AIM);}
    float anger() {return entityData.get(ANGER);}
    void anger(float amount) {entityData.set(ANGER,amount);}
    int round() {return entityData.get(ROUND);}
    void round(int n) {entityData.set(ROUND,n);}
    float aimYaw() {return entityData.get(ROTATION);}
    float aimPitch() {return entityData.get(ELEVATION);}
    boolean flag(int bit) {return (entityData.get(FLAGS)&bit)!=0;}
    void flag(int bit,boolean enabled) {
        int value=entityData.get(FLAGS);
        entityData.set(FLAGS,enabled?value|bit:value&~bit);
    }
    void aim(LivingEntity e) {
        entityData.set(AIM,e==null?-1:e.getId());
        if(e==null) return;
        Vec3 d=e.getEyePosition().subtract(getEyePosition());
        entityData.set(ROTATION,Math.round(Math.toDegrees(Math.atan2(-d.x,d.z))*4)/4f);
        entityData.set(ELEVATION,Math.round(-Math.toDegrees(Math.atan2(d.y,d.horizontalDistance()))*4)/4f);
        getLookControl().setLookAt(e,35,30);
    }
    void color(String name) {entityData.set(SKIN,name);}
    boolean soul() {return entityData.get(SOUL);}
    private boolean excluded(LivingEntity target) {
        return target.getType().builtInRegistryHolder().is(key.equals("rodling") && isPet()?PET_AVOID:avoid)
                || key.equals("mutant_shulker_trap") && target.getType().builtInRegistryHolder().is(TRAP_IGNORE);
    }
    boolean ownedRodling(Player player) { return key.equals("rodling") && player.getUUID().equals(owner); }
    boolean friendly(Entity e) {
        if(isPet() && !Configs.general.b("friendly_fire_on") && e instanceof LivingEntity living && !(living instanceof Enemy)
                && !(owner!=null && level() instanceof ServerLevel world && world.getEntity(owner) instanceof Player keeper
                   && (keeper.getLastHurtByMob()==e || keeper.getLastHurtMob()==e))
                && getTeam()==null && e.getTeam()==null && e!=getTarget() && e!=getLastHurtByMob() && (key.equals("rodling") && !Configs.rod.b("tamed_friendly_fire") && !e.getType().builtInRegistryHolder().is(PET_TARGETS)
                || key.endsWith("_turret") && !Configs.shellGear.b("turret_friendly_fire") && !e.getType().builtInRegistryHolder().is(targets)
                || key.equals("sentry_vine") && !Configs.jungleGear.b("vine_friendly_fire") && !e.getType().builtInRegistryHolder().is(targets))) return true;
        return e==this || e.isAlliedTo(this) && !Configs.general.b("friendly_fire_on") || e.getType().builtInRegistryHolder().is(safe) || e.getUUID().equals(owner)
                || e instanceof Mutant m && (getUUID().equals(m.owner) || owner!=null && owner.equals(m.owner))
                || getUUID().equals(e.getPersistentData().read("Summoner",UUIDUtil.CODEC).orElse(null));
    }
    @Override public void checkDespawn() {
        // 同一类型既有野生个体也有宠物，和平难度按个体判定。
        if(level().getDifficulty()==net.minecraft.world.Difficulty.PEACEFUL && owner==null && !stationary && !"concoction_w".equals(key)) {
            if(!net.neoforged.neoforge.event.EventHooks.checkMobDespawn(this)) discard();
        } else super.checkDespawn();
    }
    void trackHead(int n,LivingEntity e,double height) {
        if(e==null) {
            var prev=headAim(n);
            if(prev.z!=0) entityData.set(n==0?MID_AIM:TOP_AIM,new org.joml.Vector3f(prev.x,prev.y,0));
            return;
        }
        var delta=e.getEyePosition().subtract(position().add(0,height,0));
        entityData.set(n==0?MID_AIM:TOP_AIM,new org.joml.Vector3f((float)Math.toDegrees(Math.atan2(-delta.x,delta.z)),
                (float)-Math.toDegrees(Math.atan2(delta.y,delta.horizontalDistance())),e.getId()));
    }
    org.joml.Vector3f headAim(int n) {return new org.joml.Vector3f(entityData.get(n==0?MID_AIM:TOP_AIM));}
    int headFrame(int n) {return Math.clamp(level().getGameTime()-entityData.get(n==0?MID_SHOT:TOP_SHOT),0,22);}
    void fireHead(int n) {entityData.set(n==0?MID_SHOT:TOP_SHOT,level().getGameTime());}
    boolean autoTarget(LivingEntity e) {
        if(!isPet() && owner!=null) return e instanceof Player || level() instanceof ServerLevel s && s.getEntity(owner) instanceof Mob parent && parent.getTarget()==e;
        return e instanceof Enemy || e.getType().builtInRegistryHolder().is(targets);
    }
    void syncOrders() {entityData.set(ORDERS,followMode() | attackMode()<<2 | getPersistentData().getIntOr("particles",0)<<4);}
    boolean particles() {return (entityData.get(ORDERS)&16)==0;}
    int attackMode() {return level().isClientSide()?entityData.get(ORDERS)>>2&3:getPersistentData().getIntOr("attack_type",0);}
    int followMode() {return level().isClientSide()?entityData.get(ORDERS)&3:getPersistentData().getIntOr("follow_type",0);}
    @Override public boolean canAttack(LivingEntity other) {
        if(other instanceof Player && !isPet() && stationary && owner!=null && Configs.general.b("mutants_attack_players_off")) return false;
        if(other instanceof Player && (boss || key.equals("rodling") && !isPet()) && (Configs.general.b("mutants_attack_players_off")
                || !Configs.mob(key).b(boss?"attacks_players":"hostile_attacks_players"))) return false;
        if(key.equals("mutant_shulker_turret") && Configs.shellGear.b("turret_ignores_levitating_mobs") && other.hasEffect(MobEffects.LEVITATION)) return false;
        if(key.equals("rodling") && isPet() && (attackMode()==2 || distanceTo(other)>Configs.rod.d("tamed_follow_range"))) return false;
        return super.canAttack(other) && !friendly(other) && !excluded(other);
    }
    private boolean assist(Player keeper,LivingEntity enemy,int time) {
        if(enemy==null || !enemy.isAlive() || time<=0 || keeper.tickCount-time>100 || keeper.isAlliedTo(enemy)
                || !canAttack(enemy) || !hasLineOfSight(enemy) || enemy instanceof Player p && !keeper.canHarmPlayer(p)) return false;
        setTarget(enemy);
        return true;
    }
    void defend(Player keeper) {
        int defense=keeper.getLastHurtByMobTimestamp(),attack=keeper.getLastHurtMobTimestamp();
        if(defense!=lastDefense && assist(keeper,keeper.getLastHurtByMob(),defense)) {
            lastDefense=defense;
            lastAssist=attack;
        } else if(attack!=lastAssist && assist(keeper,keeper.getLastHurtMob(),attack)) lastAssist=attack;
    }
    @Override public void onAddedToLevel() {
        super.onAddedToLevel();
        if (!(level() instanceof ServerLevel)) return;
        if(getSpawnType()==EntitySpawnReason.SPAWN_ITEM_USE || getSpawnType()==EntitySpawnReason.DISPENSER || getSpawnType()==EntitySpawnReason.STRUCTURE) setPersistenceRequired();
        if(isPet()) xpReward=0;
        for(var part:parts) {part.align();part.setOldPosAndRot();}
        if(getPersistentData().getBooleanOr("MutantStatsApplied",false)) return;
        brain.spawn();
        var stats=STATS.get(key);
        float ratio=getHealth()/getMaxHealth();
        var options=switch(key) {
            case "sentry_vine" -> Configs.jungleGear;
            case "mutant_shulker_trap","mutant_shulker_turret" -> Configs.shellGear;
            default -> Configs.mob(key);
        };
        String prefix=switch(key) {
            case "rodling" -> isPet()?"tamed_":"hostile_";
            case "sentry_vine" -> "vine_";
            case "mutant_shulker_trap" -> "trap_";
            case "mutant_shulker_turret" -> "turret_";
            default -> "";
        };
        if(options!=null) {
            if(boss) xpReward=options.i("exp_reward");
            if(!stationary) getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(options.d(key.equals("mutant_phantom")?"ground_movement_speed":prefix+"movement_speed"));
            getAttribute(Attributes.ARMOR).setBaseValue(options.d(prefix+"armour"));
            getAttribute(Attributes.ARMOR_TOUGHNESS).setBaseValue(options.d(prefix+"armour_toughness"));
            getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(options.d(prefix+"knockback_resistance"));
            if(!prefix.equals("trap_")) getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(options.d(boss?"follow_player_distance":prefix+"follow_range"));
        }
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(Math.max(1,prefix.isEmpty()?stats.health().get():options.d(prefix+"max_health")));
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(stats.attack().get());
        setHealth(getMaxHealth()*ratio);
        getPersistentData().putBoolean("MutantStatsApplied",true);
    }
    @Override public void startSeenByPlayer(ServerPlayer p) { super.startSeenByPlayer(p); if(bar!=null) bar.addPlayer(p); }
    @Override public void stopSeenByPlayer(ServerPlayer p) { super.stopSeenByPlayer(p); if(bar!=null) bar.removePlayer(p); }
    private SoundEvent sound(String suffix) { return BuiltInRegistries.SOUND_EVENT.getOptional(id("entity."+key+"."+suffix)).orElse(null); }
    void cue(String suffix) { var s=sound(suffix); if(s!=null) playSound(s,1,1); }
    @Override protected SoundEvent getAmbientSound() { return sound("concoction_w".equals(key)?"ambient":"rodling".equals(key) && !isPet()?"idle_hostile":"idle"); }
    String surface(String name) {return isInLava()?name+"_lava":name;}
    @Override protected void playStepSound(BlockPos pos,BlockState state) {
        var step=sound(key.equals("mutant_wither_skeleton")?surface("step"):"step");
        if(step==null) super.playStepSound(pos,state);
        else if(!isInLava() || tickCount-lastLavaStep>=8) {
            playSound(step,.65f,1);
            lastLavaStep=tickCount;
        }
    }
    @Override public void travel(Vec3 input) {
        super.travel(input);
        if(!"mutant_wither_skeleton".equals(key) || !isInLava() || !Configs.bone.b("walks_on_lava")) return;
        var speed=getDeltaMovement();
        double boost=speed.horizontalDistance()<.32?1.5:1;
        setDeltaMovement(speed.x*boost,Math.max(-.04,speed.y+.035),speed.z*boost);
        if(!level().isClientSide() && speed.horizontalDistanceSqr()>.002 && tickCount-lastLavaStep>=12) {
            lastLavaStep=tickCount;
            cue("step_lava");
        }
    }
    @Override protected SoundEvent getHurtSound(DamageSource src) { return sound("hurt"); }
    @Override protected SoundEvent getDeathSound() { return key.equals("mutant_blaze")?null:sound("death"); }

    @Override public boolean canTrample(ServerLevel server,net.minecraft.world.level.block.state.BlockState state,BlockPos pos,double distance) {
        return Terrain.trample(server,this,pos,state) && super.canTrample(server,state,pos,distance);
    }
    @Override public boolean isSensitiveToWater() {
        return "rodling".equals(key) && !helmet() || "mutant_blaze".equals(key);
    }
    @Override public boolean canBeAffected(MobEffectInstance effect) {
        return !("mutant_wither_skeleton".equals(key) && (effect.is(MobEffects.WITHER) || effect.is(MobEffects.POISON))) && super.canBeAffected(effect);
    }

    @Override public boolean hurtServer(ServerLevel world,DamageSource src,float amount) {
        if (src.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurtServer(world,src,amount);
        if (action().equals("block") || src.is(DamageTypes.FALL) || action().equals("revive") || src.getEntity()!=null && friendly(src.getEntity())) return false;
        if(key.equals("mutant_shulker") && (src.getDirectEntity() instanceof net.minecraft.world.entity.projectile.ShulkerBullet
                || flag(CLOSED) && (action().isEmpty() || action().equals("heal")))) return false;
        if(key.equals("mutant_shulker_trap")) {
            if(!onGround() || !action().isEmpty()) return false;
            if(src.getDirectEntity() instanceof LivingEntity e && !src.is(DamageTypeTags.AVOIDS_GUARDIAN_THORNS)
                    && !src.is(DamageTypes.THORNS) && !src.is(DamageTypeTags.BYPASSES_ARMOR))
                e.hurtServer(world,damageSources().thorns(this),power(Configs.shellGear.d("trap_thorns_damage")/STATS.get(key).damage()));
        }
        if(guard()>0 && !isInvulnerableTo(world,src)) {
            if(src.getEntity() instanceof LivingEntity attacker && canAttack(attacker)) setLastHurtByMob(attacker);
            entityData.set(GUARD,guard()-1);
            regen=Math.max(1,Configs.rod.i((isPet()?"tamed_":"hostile_")+"shield_regenerate_speed"));
            cue("shield_break");return false;
        }
        if(helmet() && !src.is(DamageTypeTags.BYPASSES_ARMOR)) amount*=.5f;
        int cracks=cracks();
        boolean hurt=super.hurtServer(world,src,amount);
        if(hurt && key.endsWith("_turret") && cracks()>cracks) cue("crack");
        if(hurt && isAlive() && !flag(DOWN)) {
            brain.hurt(src);
            if(boss && hurtClear==0) hurtClear=20;
        }
        return hurt;
    }
    void damageTaken() {
        if(!isAlive() || !key.equals("mutant_wither_skeleton") || !Configs.bone.b("uses_block")
                || Set.of("intro","lunge","lunging","lunge_land","stunned","block").contains(action())) return;
        if(++hitCounter>=Configs.bone.i("block_hit_requirement")) {
            hitCounter=0;
            begin("block",33);
            cue("land_hit");
        }
    }
    int cracks() {
        float ratio=getHealth()/getMaxHealth();
        return ratio<.25f?3:ratio<.5f?2:ratio<.75f?1:0;
    }
    int remainingRevives() {
        int lives=switch(key) {
            case "mutant_husk" -> REVIVES.get();
            case "mutant_frozen_zombie" -> ICE_LIVES.get();
            case "mutant_jungle_zombie" -> VINE_LIVES.get();
            default -> 0;
        };
        return Math.max(0,lives-revives);
    }
    @Override protected void dropAllDeathLoot(ServerLevel server,DamageSource src) {
        if(!boss || src.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) super.dropAllDeathLoot(server,src);
        else pendingLoot=true;
    }
    @Override public void die(DamageSource src) {
        if (!(level() instanceof ServerLevel world) || src.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {super.die(src);return;}
        if (remainingRevives()>0) {
            revives++;
            setHealth(1);
            flag(DOWN,true);flag(STORM,false);stormTicks=0;
            phase(revives);
            begin("revive",key.equals("mutant_jungle_zombie")?160:100);
            cue("down");
            return;
        }
        if(dead) return;
        if(getKillCredit() instanceof Player player) killer=player.getUUID();
        else if(src.getEntity() instanceof Player player) killer=player.getUUID();
        super.die(src);
        if(!dead || !isDeadOrDying()) return;
        fatal=src;
        boolean dance=key.equals("mutant_hoglin") && random.nextInt(100)==0;
        begin(dance?"death_dance":"death",switch(key) {
            case "mutant_blaze" -> 215;
            case "mutant_shulker" -> 123;
            case "mutant_hoglin" -> dance?140:100;
            case "mutant_wither_skeleton" -> 5;
            case "mutant_husk","mutant_frozen_zombie","mutant_jungle_zombie" -> 35;
            default -> 20;
        });
        if(key.equals("mutant_blaze")) cue("pre_death");
    }
    @Override protected void tickDeath() {
        if(!action().equals("death") && !action().equals("death_dance")) {super.tickDeath();return;}
        if(level() instanceof ServerLevel) brain.death(deathTime+1,fatal==null?damageSources().generic():fatal);
        if(deathTime+1>=duration()) {
            if(pendingLoot && level() instanceof ServerLevel server) {
                pendingLoot=false;
                if(killer!=null && server.getPlayerByUUID(killer) instanceof ServerPlayer p) {
                    setLastHurtByPlayer(p,1);
                }
                super.dropAllDeathLoot(server,fatal==null?damageSources().generic():fatal);
            }
            deathTime=19;super.tickDeath();
        }
        else deathTime++;
    }
    void begin(String name,int length) {
        entityData.set(ACTION,name);
        entityData.set(START,level().getGameTime());
        entityData.set(TOTAL,length);
        if(getTarget()!=null && (name.equals("grab") || name.equals("whip") || key.equals("sentry_vine") && name.equals("slam")))
            getPersistentData().store("Grabbed",UUIDUtil.CODEC,getTarget().getUUID());
        else getPersistentData().remove("Grabbed");
        hit.clear();
        getNavigation().stop();
        if(getTarget()!=null) face(getTarget());
        if(name.equals("snap") || name.equals("vanish")) cue(name.equals("snap")?"trap":"vanish");
    }
    void face(LivingEntity target) {
        direction=target.position().subtract(position()).multiply(1,0,1).normalize();
    }
    void end(int ticks) {begin("",0); brain.cool("busy",ticks);}
    @Override public boolean canStandOnFluid(net.minecraft.world.level.material.FluidState state) {
        return "mutant_wither_skeleton".equals(key) && Configs.bone.b("walks_on_lava") && state.is(FluidTags.LAVA);
    }
    @Override protected EntityDimensions getDefaultDimensions(Pose pose) {
        if("mutant_shulker".equals(key) && flag(CLOSED)) return EntityDimensions.scalable(1.9f,1.9f).withEyeHeight(1);
        if("mutant_blaze".equals(key) && pose==Pose.CROUCHING) return EntityDimensions.scalable(1.9f,2.4f);
        if("mutant_wither_skeleton".equals(key)) {
            if(action().equals("lunging")) return EntityDimensions.scalable(1.25f,1.25f);
            if(pose==Pose.CROUCHING) return EntityDimensions.scalable(1.25f,2.4f).withEyeHeight(2.3f);
        }
        return super.getDefaultDimensions(pose);
    }
    @Override public void onSyncedDataUpdated(EntityDataAccessor<?> data) {
        super.onSyncedDataUpdated(data);
        if(data==FLAGS && "mutant_shulker".equals(key) || data==ACTION && "mutant_wither_skeleton".equals(key)) refreshDimensions();
    }
    void tickTrap(ServerLevel world) {
        var cfg=Configs.shellGear;
        boolean summoned=owner!=null && !isPet();
        var tag=getPersistentData();
        phase(summoned?1:0);
        if(summoned) {
            if(!onGround()) Shake.send(world,this,.005f,3,3);
            int age=tag.getIntOr("TrapLife",0)+1;
            tag.putInt("TrapLife",age);
            if(cfg.b("trap_turns_to_bullet") && age==cfg.i("trap_turn_to_bullet_time")) begin("vanish",30);
        }
        if(action().equals("vanish")) {
            if(elapsed()>=29) {
                var enemy=getTarget();
                if(enemy==null && owner!=null && world.getEntity(owner) instanceof Mutant parent) enemy=parent.getTarget();
                if(enemy!=null && enemy.isAlive()) {
                    var bullet=Shot.create(world,"custom_shulker_bullet",this);
                    var parent=world.getEntitiesOfClass(Mutant.class,getBoundingBox().inflate(64),
                            e->e.kind().equals("mutant_shulker") && e.isAlive()).stream()
                            .min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
                    if(parent!=null) bullet.setOwner(parent);
                    bullet.target=enemy.getUUID();
                    bullet.damage=power(cfg.d("trap_shulker_bullet_damage")/STATS.get(key).damage());
                    bullet.shoot(0,1,0,.15f,0);
                    world.addFreshEntity(bullet);
                }
                discard();
            }
            return;
        }
        if(action().equals("snap") && elapsed()>=19) {
            if(!cfg.b(summoned?"trap_mutant_shulker_multiuse":"trap_player_multiuse")) { discard();return; }
            end(0);
        }
        boolean impact=action().equals("snap") && elapsed()==4;
        if(!impact && (!action().isEmpty() || tickCount<20 || world.getGameTime()<tag.getLongOr("NextSnap",0))) return;
        var nearby=world.getEntitiesOfClass(LivingEntity.class,getBoundingBox(),v->v!=this && v.isAlive() && !v.isInvulnerable()
                && !v.isSpectator() && !(v instanceof Player player && player.isCreative()) && !v.getUUID().equals(owner)
                && (!isAlliedTo(v) || Configs.general.b("friendly_fire_on")));
        if(!impact) {
            if(nearby.stream().anyMatch(v->!friendly(v) && !v.getType().builtInRegistryHolder().is(TRAP_IGNORE))) {
                begin("snap",20);
                tag.putLong("NextSnap",world.getGameTime()+40);
            }
            return;
        }
        for(var victim:nearby) {
            if(friendly(victim) || victim.getType().builtInRegistryHolder().is(TRAP_IGNORE)) continue;
            Shake.send(world,this,.075f,6,5);
            victim.hurtServer(world,Content.damage("mutant_shulker_trap",this,this),
                    power(cfg.d(summoned?"trap_mutant_shulker_damage":"trap_player_damage")/STATS.get(key).damage()));
            victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,cfg.i("trap_slowness_length"),cfg.i("trap_slowness_level")));
            victim.addEffect(new MobEffectInstance(FATIGUE,cfg.i("trap_slowness_length")));
        }
    }

    @Override protected void customServerAiStep(ServerLevel world) {
        super.customServerAiStep(world);
        var enemy=getTarget();
        if(enemy!=null && (!enemy.isAlive() || enemy.level()!=world || !canAttack(enemy))) {setTarget(null);enemy=null;}
        if(bar!=null) {
            bar.setProgress(getHealth()/getMaxHealth());
            if(tickCount%20==0) bar.setName(getDisplayName());
            entityData.set(FIGHTING,enemy!=null);
            if(hurtClear>0 && --hurtClear==0) Terrain.skill(world,this,getBoundingBox().inflate(1,0,1).expandTowards(0,.1,0),"hurt");
            if(horizontalCollision) Terrain.skill(world,this,getBoundingBox().inflate(.15,0,.15),"walk");
        }
        if(regen>0 && --regen==0 && shields()) {
            entityData.set(GUARD,guard()+1); cue("regenerate_shield");
            if(guard()<2) regen=Math.max(1,Configs.rod.i((isPet()?"tamed_":"hostile_")+"shield_regenerate_speed"));
        }
        if((action().equals("grab") || action().equals("whip") || key.equals("sentry_vine") && action().equals("slam"))
                && getPersistentData().read("Grabbed",UUIDUtil.CODEC).isPresent()) {
            var victim=world.getEntity(getPersistentData().read("Grabbed",UUIDUtil.CODEC).orElseThrow());
            enemy=victim instanceof LivingEntity v && v.isAlive() && canAttack(v)?v:null;
            if(getTarget()!=enemy) setTarget(enemy);
        }
        aim(enemy);
        brain.tick(enemy);
    }

    float power(double scale) { return (float)(getAttributeValue(Attributes.ATTACK_DAMAGE)*scale); }
    void leech(LivingEntity victim,float amount) {
        float before=getHealth();
        heal(amount);
        if(getHealth()>before && level() instanceof ServerLevel world) {
            FollowFx.send(world,"mutant_wither_skeleton_leech",this,victim.getEyePosition());
            Shot.fx(world,"absorb",getBoundingBox().getCenter());
        }
    }
    static boolean hitWithCooldown(LivingEntity victim,DamageSource source,float damage,boolean combo) {
        if (!(victim.level() instanceof ServerLevel world)) return false;
        if (!combo || !BYPASS.get()) return victim.hurtServer(world,source,damage);
        int remaining=victim.invulnerableTime;
        victim.invulnerableTime=0;
        try { return victim.hurtServer(world,source,damage); }
        finally { victim.invulnerableTime=Math.max(remaining,victim.invulnerableTime); }
    }
    List<LivingEntity> nearby(double r) {
        return level().getEntitiesOfClass(LivingEntity.class,getBoundingBox().inflate(r,3,r),
                e->e.isAlive() && !friendly(e) && distanceToSqr(e)<=r*r);
    }
    void launch(String type,LivingEntity target,double scale,float speed) {
        Shot.fire((ServerLevel)level(),type,this,target,power(scale),speed);
    }
    boolean checkerItem(Player player,ItemStack stack,int slot) {
        if(stack.isEmpty() || !ownedRodling(player))return false;
        if(slot==0 && !helmet() && stack.is(item("rodling_helmet"))) {
            entityData.set(HELMET,true);cue("equip_armour");
        } else if(slot==1 && !shields() && stack.is(item("rodling_shields"))) {
            entityData.set(SHIELDS,true);entityData.set(GUARD,2);cue("equip_shields");
        } else if(slot==2 && getHealth()<getMaxHealth() && stack.is(TagKey.create(Registries.ITEM,id("heals_rodlings")))) {
            getPersistentData().putFloat("FoodHealing",getMaxHealth()*Configs.rod.i("tamed_fed_heal_percent")/100f);cue("heal");
        } else if(slot==3 && stack.has(net.minecraft.core.component.DataComponents.DYE))inheritColor(stack.get(net.minecraft.core.component.DataComponents.DYE));
        else if(slot==3 && !skin().isEmpty() && stack.is(TagKey.create(Registries.ITEM,id("removes_dye_from_rodlings"))))entityData.set(SKIN,"");
        else if(slot==3 && stack.is(TagKey.create(Registries.ITEM,id(soul()?"converts_rodlings_to_normal":"converts_rodlings_to_soul")))) {
            entityData.set(SOUL,!soul());cue(soul()?"transform_soul":"transform_blaze");
        } else return false;
        stack.consume(1,player);
        return true;
    }

    @Override protected InteractionResult mobInteract(Player player,InteractionHand hand) {
        var stack=player.getItemInHand(hand);
        if (key.equals("rodling") && stack.is(item("rodling_checker"))) {
            if(!isPet() && player.isCreative()) {
                if(!level().isClientSide()) {
                    adopt(player.getUUID());
                    LOG.debug("Tamed hostile rodling {} with checker",getId());
                }
            } else if(isPet()) {
                if(player instanceof ServerPlayer server && ownedRodling(player)) {
                    LOG.debug("Opening checker for owned rodling {}",getId());
                    RodlingMenu.open(server,this);
                }
            } else return super.mobInteract(player,hand);
            return level().isClientSide()?InteractionResult.SUCCESS:InteractionResult.CONSUME;
        }
        if (!level().isClientSide() && !key.equals("mutant_shulker") && (owner==null || !owner.equals(player.getUUID()))) return super.mobInteract(player,hand);
        if(key.equals("mutant_shulker_trap") && isPet() && player.isShiftKeyDown() && stack.isEmpty()) {
            if(!level().isClientSide()) {
                var recovered=new ItemStack(item(key));
                var dye=DyeColor.byName(skin(),null);
                if(dye!=null) recovered.set(net.minecraft.core.component.DataComponents.DYED_COLOR,
                        new net.minecraft.world.item.component.DyedItemColor(dye.getTextureDiffuseColor()));
                spawnAtLocation((ServerLevel)level(),recovered);discard();
            }
            return level().isClientSide()?InteractionResult.SUCCESS:InteractionResult.CONSUME;
        }
        if(key.equals("rodling") && !soul() && stack.is(TagKey.create(Registries.ITEM,id("converts_rodlings_to_soul")))) {
            entityData.set(SOUL,true);cue("transform_soul");
        } else if (key.equals("rodling") && soul() && stack.is(TagKey.create(Registries.ITEM,id("converts_rodlings_to_normal")))) {
            entityData.set(SOUL,false);cue("transform_blaze");
        } else if(key.equals("rodling") && !skin().isEmpty() && stack.is(TagKey.create(Registries.ITEM,id("removes_dye_from_rodlings")))) {
            entityData.set(SKIN,"");
        } else if (stack.has(net.minecraft.core.component.DataComponents.DYE) && (key.contains("shulker") || key.equals("rodling"))) {
            entityData.set(SKIN,stack.get(net.minecraft.core.component.DataComponents.DYE).getName());
        } else if (key.contains("shulker") && !skin().isEmpty() && stack.is(Items.WATER_BUCKET)) {
            entityData.set(SKIN,"");
            if (!player.isCreative()) player.setItemInHand(hand,new ItemStack(Items.BUCKET));
            return level().isClientSide()?InteractionResult.SUCCESS:InteractionResult.CONSUME;
        } else if (key.equals("rodling") && stack.is(item("rodling_helmet")) && !helmet()) {entityData.set(HELMET,true);cue("equip_armour");}
        else if (key.equals("rodling") && stack.is(item("rodling_shields")) && !shields()) {entityData.set(SHIELDS,true);entityData.set(GUARD,2);cue("equip_shields");}
        else if (getHealth()<getMaxHealth() && (key.equals("rodling") && stack.is(TagKey.create(Registries.ITEM,id("heals_rodlings")))
                || key.equals("sentry_vine") && stack.is(TagKey.create(Registries.ITEM,id("heals_sentry_vine")))
                || key.equals("mutant_shulker_turret") && stack.is(TagKey.create(Registries.ITEM,id("repairs_mutant_shulker_turret"))))) {
            int percent=switch(key) {
                case "sentry_vine" -> Configs.jungleGear.i("vine_repair_heal_percent");
                case "mutant_shulker_turret" -> Configs.shellGear.i("turret_repair_heal_percent");
                default -> Configs.rod.i("tamed_fed_heal_percent");
            };
            if(key.equals("rodling")) getPersistentData().putFloat("FoodHealing",getMaxHealth()*percent/100f);
            else heal(getMaxHealth()*percent/100f);
            cue(key.equals("mutant_shulker_turret")?"repair":"heal");
        }
        else return super.mobInteract(player,hand);
        if(!level().isClientSide()) stack.consume(1,player);
        return level().isClientSide()?InteractionResult.SUCCESS:InteractionResult.CONSUME;
    }

    @Override public void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput n) {
        super.addAdditionalSaveData(n);
        if(owner!=null) n.store("Keeper",UUIDUtil.CODEC,owner);
        if(killer!=null) n.store("Credit",UUIDUtil.CODEC,killer);
        n.putBoolean("PendingLoot",pendingLoot);
        n.putInt("Frame",elapsed());
        n.putLong("SavedClock",level().getGameTime());
        n.putBoolean("SpawnedInStructure",getPersistentData().getBooleanOr("SpawnedInStructure",false));
        n.putLong("MidShot",entityData.get(MID_SHOT));n.putLong("TopShot",entityData.get(TOP_SHOT));
        n.putInt("Incoming",hitCounter); n.putInt("Storm",stormTicks);
        n.putInt("Length",duration());n.putInt("Flags",entityData.get(FLAGS));n.putInt("Round",round());
        n.putString("Action",action()); n.putLong("Start",entityData.get(START)); n.putInt("Stage",phase());
        n.putInt("Revives",revives); n.putInt("Guard",guard());
        n.putInt("Sectors",entityData.get(SECTORS)); n.putInt("Regen",regen);
        n.putBoolean("Pet",isPet()); n.putBoolean("Soul",soul());
        n.putBoolean("Helmet",helmet()); n.putBoolean("Shields",shields()); n.putString("Skin",skin());
        n.putDouble("AimY",direction.y);
        n.putDouble("AimX",direction.x); n.putDouble("AimZ",direction.z);
    }
    @Override public void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput n) {
        super.readAdditionalSaveData(n);
        n.read("Keeper",UUIDUtil.CODEC).ifPresent(value->owner=value);
        n.read("Credit",UUIDUtil.CODEC).ifPresent(value->killer=value);
        pendingLoot=n.getBooleanOr("PendingLoot",false);
        if(n.getBooleanOr("SpawnedInStructure",false)) getPersistentData().putBoolean("SpawnedInStructure",true);
        if(n.getLong("MidShot").isPresent()) {entityData.set(MID_SHOT,n.getLongOr("MidShot",0));entityData.set(TOP_SHOT,n.getLongOr("TopShot",0));}
        hitCounter=n.getIntOr("Incoming",0);stormTicks=n.getIntOr("Storm",0);
        entityData.set(TOTAL,n.getIntOr("Length",0));entityData.set(FLAGS,n.getIntOr("Flags",0));round(n.getIntOr("Round",0));
        entityData.set(ACTION,n.getStringOr("Action","")); entityData.set(START,n.getInt("Frame").isPresent()?level().getGameTime()-n.getIntOr("Frame",0):n.getLongOr("Start",0));
        if(n.getLong("SavedClock").isPresent()) {
            long pause=level().getGameTime()-n.getLongOr("SavedClock",0);
            for(String field:getPersistentData().keySet()) if(field.startsWith("Next_"))
                getPersistentData().putLong(field,getPersistentData().getLongOr(field,0)+pause);
            entityData.set(MID_SHOT,entityData.get(MID_SHOT)+pause);
            entityData.set(TOP_SHOT,entityData.get(TOP_SHOT)+pause);
        }
        if(n.getInt("Stage").isPresent()) phase(n.getIntOr("Stage",0));
        revives=n.getIntOr("Revives",0); entityData.set(GUARD,Math.clamp(n.getIntOr("Guard",0),0,2));
        if(isMultipartEntity()) shieldsMask(n.getInt("Sectors").isPresent()?n.getIntOr("Sectors",0)&127:127); regen=n.getIntOr("Regen",0);
        entityData.set(PET,n.getBooleanOr("Pet",false));entityData.set(SOUL,n.getBooleanOr("Soul",false));
        entityData.set(HELMET,n.getBooleanOr("Helmet",false)); entityData.set(SHIELDS,n.getBooleanOr("Shields",false)); entityData.set(SKIN,n.getStringOr("Skin",""));

        direction=new Vec3(n.getDoubleOr("AimX",0),n.getDoubleOr("AimY",0),n.getDoubleOr("AimZ",0));
    }
}
