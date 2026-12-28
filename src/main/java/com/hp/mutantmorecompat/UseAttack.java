package com.hp.mutantmorecompat;

import net.minecraft.network.codec.*;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

record UseAttack() implements CustomPacketPayload {
    private static final Type<UseAttack> TYPE=new Type<>(Identifier.fromNamespaceAndPath(MutantmoreCompat.MOD_ID,"use_attack"));
    private static final UseAttack INSTANCE=new UseAttack();
    private record ShieldMotion(int entity,int ticks) implements CustomPacketPayload {
        private static final Type<ShieldMotion> ID=new Type<>(Identifier.fromNamespaceAndPath(MutantmoreCompat.MOD_ID,"shield_motion"));
        @Override public Type<ShieldMotion> type() { return ID; }
    }
    private record GripMotion(int entity) implements CustomPacketPayload {
        private static final Type<GripMotion> ID=new Type<>(Identifier.fromNamespaceAndPath(MutantmoreCompat.MOD_ID,"grip_motion"));
        @Override public Type<GripMotion> type() {return ID;}
    }
    static void grip(ServerPlayer player) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player,new GripMotion(player.getId()));
    }
    static void shield(ServerPlayer player,int ticks) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player,new ShieldMotion(player.getId(),ticks));
    }
    static int shieldTicks(Player player) {
        var tag=player.getPersistentData();
        return player.level().isClientSide()?Math.clamp(tag.getLongOr("ShieldEnd",0)-player.level().getGameTime(),0,24):tag.getIntOr("ShieldTimer",0);
    }
    static void register(IEventBus bus) {
        bus.addListener((RegisterPayloadHandlersEvent event)->event.registrar("1").playToClient(GripMotion.ID,
                StreamCodec.composite(ByteBufCodecs.VAR_INT,GripMotion::entity,GripMotion::new),
                (msg,ctx)->{
                    var level=ctx.player().level();
                    if(level.getEntity(msg.entity()) instanceof Player p)
                        p.getPersistentData().putLong("StrangleUntil",level.getGameTime()+3);
                }));
        bus.addListener((RegisterPayloadHandlersEvent event)->event.registrar("1").playToClient(ShieldMotion.ID,
                StreamCodec.composite(ByteBufCodecs.VAR_INT,ShieldMotion::entity,ByteBufCodecs.VAR_INT,ShieldMotion::ticks,ShieldMotion::new),
                (msg,ctx)->{
                    var level=ctx.player().level();
                    if(level.getEntity(msg.entity()) instanceof Player p)
                        p.getPersistentData().putLong("ShieldEnd",level.getGameTime()+msg.ticks());
                }));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.StartTracking e)->{
            if(e.getEntity() instanceof ServerPlayer observer && e.getTarget() instanceof ServerPlayer target && shieldTicks(target)>0)
                PacketDistributor.sendToPlayer(observer,new ShieldMotion(target.getId(),shieldTicks(target)));
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.Clone e)->{
            if(e.isWasDeath()) e.getEntity().getPersistentData().putInt("ShieldTimer",shieldTicks(e.getOriginal()));
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerRespawnEvent e)->{
            if(e.getEntity() instanceof ServerPlayer player && shieldTicks(player)>0) shield(player,shieldTicks(player));
        });
        bus.addListener((RegisterPayloadHandlersEvent event)->event.registrar("1").playToServer(TYPE,
                StreamCodec.unit(INSTANCE),(message,context)->{
                    if(context.player() instanceof ServerPlayer player) Gear.attackWhileUsing(player);
                }));
    }
    @Override public Type<UseAttack> type() {return TYPE;}
    // 第二波由客户端入口绑定发往服务端的发送器，菜单改名共用此通道。
    static java.util.function.Consumer<CustomPacketPayload> sender;
    static void send() {sender.accept(INSTANCE);}
}
