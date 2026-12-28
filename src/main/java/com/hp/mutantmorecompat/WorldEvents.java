package com.hp.mutantmorecompat;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.memory.*;
import net.minecraft.world.entity.npc.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.trading.*;
import net.minecraft.world.level.*;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.*;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import static com.hp.mutantmorecompat.Content.*;

public final class WorldEvents {
    private static final Map<String,Integer> FEAR=Map.of("mutant_husk",20,"mutant_frozen_zombie",30,"mutant_jungle_zombie",25);
    private static final TagKey<EntityType<?>> PIGLINS=TagKey.create(Registries.ENTITY_TYPE,id("piglins_that_attack_mutant_wither_skeleton"));

    public static boolean mutant(LivingEntity entity) { return entity instanceof Mutant; }
    public static boolean holds(ItemStack stack,String name) { return stack.is(item(name)); }
    public static float progress(LivingEntity entity) { return Mutations.progress(entity); }
    public static boolean sentry(ServerLevelAccessor level,BlockPos pos,RandomSource random) {
        return Level.isInSpawnableBounds(pos) && Mutations.sentry(level,pos,random);
    }

    static void register() {
        var bus=NeoForge.EVENT_BUS;
        bus.addListener(Mutations::spawn);
        bus.addListener(WorldEvents::hurt);
        bus.addListener((LivingDamageEvent.Post event)->{
            if(event.getNewDamage()>0 && event.getEntity() instanceof Mutant m && !m.level().isClientSide) m.damageTaken();
        });
        bus.addListener(WorldEvents::living);
        bus.addListener((LivingEvent.LivingJumpEvent event)->{
            var e=event.getEntity();
            if(e.hasEffect(FATIGUE)) e.setDeltaMovement(e.getDeltaMovement().multiply(1,.3,1));
        });
        bus.addListener((EntityJoinLevelEvent event)->{
            if(event.getLevel().isClientSide || !(event.getEntity() instanceof WanderingTrader trader) || !traders.add(trader)) return;
            FEAR.forEach((key,radius)->trader.goalSelector.addGoal(1,new AvoidEntityGoal<>(trader,Mutant.class,
                    e->e instanceof Mutant m && key.equals(m.kind()),radius,.5,.5,e->true)));
        });
        bus.addListener((PlayerInteractEvent.EntityInteract event)->{
            if(event.getTarget() instanceof WanderingTrader trader && trader.level() instanceof ServerLevel && trader.isAlive()
                    && !trader.getPersistentData().getBoolean("LabMapChecked")) {
                trader.getPersistentData().putBoolean("LabMapChecked",true);
                var listing=new VillagerTrades.TreasureMapForEmeralds(20,TagKey.create(Registries.STRUCTURE,id("on_suspicious_entrance_maps")),
                        "filled_map.derelict_laboratory",LAB_MARKER,1,0);
                var map=listing.getOffer(trader,trader.getRandom());
                if(map!=null) {
                    CustomData.update(net.minecraft.core.component.DataComponents.CUSTOM_DATA,map.getResult(),t->t.putBoolean("LeadsToDerelictLaboratory",true));
                    trader.getOffers().add(new MerchantOffer(new ItemCost(Items.EMERALD,20),Optional.of(new ItemCost(Items.COMPASS)),map.getResult(),1,0,1f));
                }
            }
        });
    }

    private static final Set<WanderingTrader> traders=Collections.newSetFromMap(new WeakHashMap<>());
    private static void living(EntityTickEvent.Post event) {
        if(!(event.getEntity() instanceof LivingEntity e) || !(e.level() instanceof ServerLevel level)) return;
        if(e instanceof net.minecraft.server.level.ServerPlayer player) Gear.shieldTick(player);
        var freezing=e.getEffect(FREEZE);
        if(freezing!=null) Heat.freeze(e,freezing.getAmplifier()+1,Configs.freeze.i("max_freezing_amount"));
        if((e.tickCount+e.getId())%5!=0) return;
        if(e instanceof Villager villager) {
            var threats=level.getEntitiesOfClass(Mutant.class,e.getBoundingBox().inflate(30),m->m.isAlive()
                    && e.distanceTo(m)<FEAR.getOrDefault(m.kind(),0) && villager.hasLineOfSight(m));
            threats.stream().min(Comparator.comparingDouble(e::distanceToSqr)).ifPresent(m->
                    villager.getBrain().setMemoryWithExpiry(MemoryModuleType.NEAREST_HOSTILE,m,7));
        } else if(e.getType().is(PIGLINS)) {
            var brain=e.getBrain();
            if(!brain.hasMemoryValue(MemoryModuleType.NEAREST_VISIBLE_LIVING_ENTITIES)) return;
            brain.getMemory(MemoryModuleType.NEAREST_VISIBLE_LIVING_ENTITIES)
                    .flatMap(visible->visible.findClosest(v->v instanceof Mutant m && m.kind().equals("mutant_wither_skeleton")))
                    .ifPresent(m->brain.setMemoryWithExpiry(MemoryModuleType.NEAREST_VISIBLE_NEMESIS,(Mob)m,6));
        }
    }

    private static void hurt(LivingIncomingDamageEvent event) {
        var e=event.getEntity();
        if(!(e.level() instanceof ServerLevel level) || event.getAmount()<=0) return;
        var source=event.getSource();
        if(e.getTags().contains("mutantmore.flame_guard") && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                && !source.is(DamageTypeTags.BYPASSES_ARMOR) && !source.is(DamageTypeTags.IS_FIRE)) {
            var tag=e.getPersistentData();
            if(tag.getInt("FlameGuard")>0 && tag.hasUUID("GuardSource") && level.getEntity(tag.getUUID("GuardSource")) instanceof Shot shield
                    && shield.getOwner()==e && shield.kind.equals("mutant_blaze_shields")) {
                tag.putInt("FlameGuard",tag.getInt("FlameGuard")-1);
                Content.play(e,"entity.mutant_blaze.shieldbreak");
                Shot.fx(level,"broken_mutant_blaze_shield",e.getEyePosition());
                event.setCanceled(true);
                return;
            }
        }
        var cfg=Configs.hogGear;
        if(e.getItemBySlot(EquipmentSlot.HEAD).is(item("hog_helm"))) {
            var old=e.getEffect(RAGE);
            int duration=old==null?cfg.i("helmet_initial_rage_duration_increase"):old.getDuration()+cfg.i("helmet_rage_duration_increase");
            int amp=old==null?0:Math.min(old.getAmplifier()+1,cfg.i("helmet_max_rage_level"));
            e.addEffect(new MobEffectInstance(RAGE,Math.min(duration,cfg.i("helmet_max_rage_duration")),amp));
        }
        if(source.getEntity() instanceof LivingEntity attacker && attacker.hasEffect(RAGE) && !(attacker instanceof Mutant m && m.kind().equals("mutant_hoglin"))) {
            var rage=attacker.getEffect(RAGE);
            int amp=rage.getAmplifier();
            event.setAmount(event.getAmount()*(1+amp*cfg.f("helmet_rage_damage_multiplier")));
            attacker.removeEffect(RAGE);
            attacker.addEffect(new MobEffectInstance(RAGE,rage.getDuration(),Math.max(0,amp-1)));
        }
    }
}
