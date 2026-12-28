package com.hp.mutantmorecompat;

import net.minecraft.network.codec.*;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

record Shake(float strength,int ticks,net.minecraft.core.BlockPos center,int range) implements CustomPacketPayload {
    static java.util.function.Consumer<Shake> receiver=value->{};
    static final Type<Shake> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath(MutantmoreCompat.MOD_ID,"shake"));
    static void register(IEventBus bus) {
        bus.addListener((RegisterPayloadHandlersEvent e)->e.registrar("2").playToClient(TYPE,
                StreamCodec.composite(ByteBufCodecs.FLOAT,Shake::strength,ByteBufCodecs.VAR_INT,Shake::ticks,
                        net.minecraft.core.BlockPos.STREAM_CODEC,Shake::center,ByteBufCodecs.VAR_INT,Shake::range,Shake::new),
                (msg,ctx)->receiver.accept(msg)));
    }
    @Override public Type<Shake> type() { return TYPE; }
    static void send(ServerLevel level,Entity source,float strength,int duration,int range) {
        if (strength>0 && duration>0 && range>0) PacketDistributor.sendToPlayersNear(level,null,source.getX(),source.getY(),source.getZ(),
                range,new Shake(strength,duration,source.blockPosition(),range));
    }
}
