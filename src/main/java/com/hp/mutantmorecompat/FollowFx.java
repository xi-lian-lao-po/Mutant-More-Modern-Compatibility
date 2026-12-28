package com.hp.mutantmorecompat;

import net.minecraft.network.codec.*;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

record FollowFx(String key,int target,double x,double y,double z) implements CustomPacketPayload {
    static final Type<FollowFx> ID=new Type<>(ResourceLocation.fromNamespaceAndPath(MutantmoreCompat.MOD_ID,"follow_fx"));
    static java.util.function.Consumer<FollowFx> receiver=msg->{};
    static void register(IEventBus bus) {
        bus.addListener((RegisterPayloadHandlersEvent e)->e.registrar("1").playToClient(ID,
                StreamCodec.composite(ByteBufCodecs.STRING_UTF8,FollowFx::key,ByteBufCodecs.VAR_INT,FollowFx::target,
                        ByteBufCodecs.DOUBLE,FollowFx::x,ByteBufCodecs.DOUBLE,FollowFx::y,ByteBufCodecs.DOUBLE,FollowFx::z,FollowFx::new),
                (msg,ctx)->receiver.accept(msg)));
    }
    @Override public Type<FollowFx> type() {return ID;}
    static void send(ServerLevel world,String key,Entity entity,Vec3 pos) {
        PacketDistributor.sendToPlayersNear(world,null,pos.x,pos.y,pos.z,32,new FollowFx(key,entity.getId(),pos.x,pos.y,pos.z));
    }
}
