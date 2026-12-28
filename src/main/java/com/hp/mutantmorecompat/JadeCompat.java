package com.hp.mutantmorecompat;

import com.mojang.logging.LogUtils;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import snownee.jade.api.*;
import snownee.jade.api.config.IPluginConfig;

@WailaPlugin
public final class JadeCompat implements IWailaPlugin {
    private static final Identifier STATUS_UID=Identifier.fromNamespaceAndPath(MutantmoreCompat.MOD_ID,"mutant_status");
    private static final Identifier SAND_UID=Identifier.fromNamespaceAndPath(MutantmoreCompat.MOD_ID,"quicksand");
    private static final StatusData STATUS_DATA=new StatusData();
    private static final StatusView STATUS_VIEW=new StatusView();
    private static final SandData SAND_DATA=new SandData();
    private static final SandView SAND_VIEW=new SandView();

    // Jade 1.21.6+ 强制分离服务端数据提供器与客户端组件提供器。
    @Override public void register(IWailaCommonRegistration registration) {
        registration.registerEntityDataProvider(STATUS_DATA,Mutant.class);
        registration.registerBlockDataProvider(SAND_DATA,Devices.Tile.class);
        LogUtils.getLogger().debug("Registered Mutant More Jade server data providers");
    }
    @Override public void registerClient(IWailaClientRegistration registration) {
        registration.registerEntityComponent(STATUS_VIEW,Mutant.class);
        registration.registerBlockComponent(SAND_VIEW,Devices.Sand.class);
        LogUtils.getLogger().debug("Registered Mutant More Jade client component providers");
    }

    private static Component text(String key,Object... args) {
        return Component.translatable("jade.mutantmore_compat."+key,args);
    }
    private static final class StatusData implements StreamServerDataProvider<EntityAccessor,CompoundTag> {
        @Override public Identifier getUid() {return STATUS_UID;}
        @Override public StreamCodec<RegistryFriendlyByteBuf,CompoundTag> streamCodec() {
            return ByteBufCodecs.COMPOUND_TAG.cast();
        }
        @Override public CompoundTag streamData(EntityAccessor accessor) {
            if(!(accessor.getEntity() instanceof Mutant mob)) return null;
            var data=new CompoundTag();
            switch(mob.kind()) {
                case "rodling" -> {
                    data.putBoolean("Pet",mob.isPet());
                    data.putBoolean("Soul",mob.soul());
                    data.putBoolean("Helmet",mob.helmet());
                    data.putBoolean("Shields",mob.shields());
                    data.putInt("Guard",mob.guard());
                    data.putInt("Follow",mob.followMode());
                    data.putInt("Attack",mob.attackMode());
                }
                case "mutant_blaze" -> data.putInt("Phase",mob.phase());
                case "mutant_hoglin" -> {
                    data.putInt("Phase",mob.phase());
                    data.putInt("Anger",Math.round(mob.anger()*100));
                }
                case "mutant_husk","mutant_frozen_zombie","mutant_jungle_zombie" -> data.putInt("Lives",mob.remainingRevives());
                case "mutant_shulker_turret","mutant_shulker_trap","sentry_vine" -> {
                    data.putBoolean("Owned",mob.owned());
                    data.putBoolean("Player",mob.isPet());
                }
                default -> {return null;}
            }
            return data;
        }
    }
    private static final class StatusView implements IEntityComponentProvider {
        @Override public Identifier getUid() {return STATUS_UID;}
        @Override public void appendTooltip(ITooltip tooltip,EntityAccessor accessor,IPluginConfig config) {
            if(!(accessor.getEntity() instanceof Mutant mob)) return;
            var data=STATUS_DATA.decodeFromData(accessor).orElse(null);
            if(data==null)return;
            switch(mob.kind()) {
                case "rodling" -> {
                    tooltip.add(text("rodling",text(data.getBooleanOr("Pet",false)?"tamed":"hostile"),
                            text(data.getBooleanOr("Soul",false)?"soul":"normal")));
                    tooltip.add(text("helmet",text(data.getBooleanOr("Helmet",false)?"equipped":"none")));
                    tooltip.add(text("guard",data.getIntOr("Guard",0),2,data.getBooleanOr("Shields",false)?"":text("missing")));
                    if(data.getBooleanOr("Pet",false)) tooltip.add(text("mode",text("follow."+Math.clamp(data.getIntOr("Follow",0),0,2)),
                            text("attack."+Math.clamp(data.getIntOr("Attack",0),0,2))));
                }
                case "mutant_blaze" -> tooltip.add(text("guard",data.getIntOr("Phase",0),7,""));
                case "mutant_hoglin" -> tooltip.add(text("rage",data.getIntOr("Phase",0)).copy().append(" ("+data.getIntOr("Anger",0)+"%)"));
                case "mutant_husk","mutant_frozen_zombie","mutant_jungle_zombie" -> tooltip.add(text("lives",data.getIntOr("Lives",0)));
                case "mutant_shulker_turret","mutant_shulker_trap","sentry_vine" -> tooltip.add(text("owner",
                        text(!data.getBooleanOr("Owned",false)?"unowned":data.getBooleanOr("Player",false)?"player":"summoner")));
            }
        }
    }
    private static final class SandData implements StreamServerDataProvider<BlockAccessor,Boolean> {
        @Override public Identifier getUid() {return SAND_UID;}
        @Override public StreamCodec<RegistryFriendlyByteBuf,Boolean> streamCodec() {
            return ByteBufCodecs.BOOL.cast();
        }
        @Override public Boolean streamData(BlockAccessor accessor) {
            if(accessor.getBlock() instanceof Devices.Sand && accessor.getBlockEntity() instanceof Devices.Tile tile)
                return tile.restore!=null;
            return null;
        }
    }
    private static final class SandView implements IBlockComponentProvider {
        @Override public Identifier getUid() {return SAND_UID;}
        @Override public void appendTooltip(ITooltip tooltip,BlockAccessor accessor,IPluginConfig config) {
            SAND_DATA.decodeFromData(accessor).ifPresent(temporary->tooltip.add(text(temporary?"temporary":"permanent")));
        }
    }
}
