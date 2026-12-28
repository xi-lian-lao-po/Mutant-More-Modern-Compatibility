package com.hp.mutantmorecompat;

import net.minecraft.network.codec.*;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.*;
import net.minecraft.world.damagesource.DamageSource;
import static com.hp.mutantmorecompat.Content.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

record Heat(double amount) implements CustomPacketPayload {
    static java.util.function.DoubleConsumer receiver=value->{};
    static final Type<Heat> TYPE=new Type<>(Identifier.fromNamespaceAndPath(MutantmoreCompat.MOD_ID,"heat"));
    static void register(IEventBus bus) {
        NeoForge.EVENT_BUS.addListener(Heat::cool);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e)->sync(e));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerRespawnEvent e)->sync(e));
        bus.addListener((RegisterPayloadHandlersEvent e)->e.registrar("2").playToClient(TYPE,
                StreamCodec.composite(ByteBufCodecs.DOUBLE,Heat::amount,Heat::new),(msg,ctx)->receiver.accept(msg.amount)));
    }
    @Override public Type<Heat> type() { return TYPE; }
    private static final TagKey<EntityType<?>> IMMUNE=TagKey.create(Registries.ENTITY_TYPE,id("cant_be_heated"));
    private static final String VALUE="MutantMoreHeat", DELAY="MutantMoreCoolDelay";
    private static double amount(LivingEntity entity) {
        var data=entity.getPersistentData();
        return data.get(VALUE) instanceof net.minecraft.nbt.IntTag?data.getIntOr(VALUE,0)/20d:data.getDoubleOr(VALUE,0);
    }
    private static void sync(PlayerEvent event) {
        if(event.getEntity() instanceof ServerPlayer player) send(player,amount(player));
    }
    private static void update(LivingEntity e,double next) {
        double old=amount(e);
        next=Math.clamp(next,0,1);
        if(next==old) return;
        if(next==0) e.getPersistentData().remove(VALUE);
        else e.getPersistentData().putDouble(VALUE,next);
        if(e instanceof ServerPlayer player) send(player,next);
    }
    private static void cool(EntityTickEvent.Post event) {
        if(!(event.getEntity() instanceof LivingEntity e) || !(e.level() instanceof ServerLevel level)) return;
        double value=amount(e);
        if(value<=0) return;
        var data=e.getPersistentData();
        var cfg=Configs.heat;
        int delay=data.getIntOr(DELAY,0);
        if(delay>0) data.putInt(DELAY,delay-1);
        else value-=cfg.d("cool_down_speed");
        if(value>0) {
            e.setTicksFrozen(Math.max(0,e.getTicksFrozen()-2));
            if(e.isInWaterOrRain()) value-=2*cfg.d("cool_down_speed");
        }
        update(e,value);
        if(value>=1 && !e.isInvulnerable() && e.tickCount%Math.max(1,cfg.i("damage_interval"))==0) {
            var type=level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE)
                    .getOrThrow(ResourceKey.create(Registries.DAMAGE_TYPE,id("heat")));
            e.hurtServer(level,new DamageSource(type),cfg.f("damage"));
        }
    }
    static void area(ServerLevel world,net.minecraft.world.phys.AABB bounds,Mutant source,Configs.Group cfg,String prefix,TagKey<EntityType<?>> excluded) {
        double r=cfg.d(prefix+"heat_range");
        if(r<=0) return;
        var area=bounds.inflate(r,cfg.d(prefix+"heat_range_y"),r);
        double rate=cfg.d(prefix+"heat_speed");
        for(var e:world.getEntitiesOfClass(LivingEntity.class,area,LivingEntity::isAlive)) {
            if(e==source || source!=null && source.isAlliedTo(e) && !Configs.general.b("friendly_fire_on") || e.isSpectator() || e instanceof net.minecraft.world.entity.player.Player p && p.isCreative()
                    || e.getType().builtInRegistryHolder().is(IMMUNE) || e.getType().builtInRegistryHolder().is(excluded)
                    || e.fireImmune() && !cfg.b(prefix+"heats_fire_immune_mobs")) continue;
            update(e,amount(e)+rate);
            e.getPersistentData().putInt(DELAY,Configs.heat.i("cool_down_delay"));
        }
    }
    static void freeze(LivingEntity e,int speed,int maximum) {
        e.setIsInPowderSnow(true);
        if(e.getTicksFrozen()<=maximum) e.setTicksFrozen(Math.min(maximum,e.getTicksFrozen()+2+speed));
    }
    static void send(ServerPlayer player,double amount) { PacketDistributor.sendToPlayer(player,new Heat(amount)); }
}
