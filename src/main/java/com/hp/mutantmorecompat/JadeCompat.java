package com.hp.mutantmorecompat;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.*;
import snownee.jade.api.config.IPluginConfig;

@WailaPlugin
public final class JadeCompat implements IWailaPlugin {
    @Override public void register(IWailaCommonRegistration registration) {
        registration.registerEntityDataProvider(new Status(),Mutant.class);
        registration.registerBlockDataProvider(new Sand(),Devices.Tile.class);
    }
    @Override public void registerClient(IWailaClientRegistration registration) {
        registration.registerEntityComponent(new Status(),Mutant.class);
        registration.registerBlockComponent(new Sand(),Devices.Sand.class);
    }

    private static Component text(String key,Object... args) {
        return Component.translatable("jade.mutantmore_compat."+key,args);
    }
    private static final class Status implements IServerDataProvider<EntityAccessor>,IEntityComponentProvider {
        @Override public ResourceLocation getUid() {
            return ResourceLocation.fromNamespaceAndPath(MutantmoreCompat.MOD_ID,"mutant_status");
        }
        @Override public void appendServerData(CompoundTag tag,EntityAccessor accessor) {
            if(!(accessor.getEntity() instanceof Mutant mob)) return;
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
                default -> {return;}
            }
            tag.put("MutantMoreStatus",data);
        }
        @Override public void appendTooltip(ITooltip tooltip,EntityAccessor accessor,IPluginConfig config) {
            if(!(accessor.getEntity() instanceof Mutant mob) || !accessor.getServerData().contains("MutantMoreStatus")) return;
            var data=accessor.getServerData().getCompound("MutantMoreStatus");
            switch(mob.kind()) {
                case "rodling" -> {
                    tooltip.add(text("rodling",text(data.getBoolean("Pet")?"tamed":"hostile"),
                            text(data.getBoolean("Soul")?"soul":"normal")));
                    tooltip.add(text("helmet",text(data.getBoolean("Helmet")?"equipped":"none")));
                    tooltip.add(text("guard",data.getInt("Guard"),2,data.getBoolean("Shields")?"":text("missing")));
                    if(data.getBoolean("Pet")) tooltip.add(text("mode",text("follow."+Math.clamp(data.getInt("Follow"),0,2)),
                            text("attack."+Math.clamp(data.getInt("Attack"),0,2))));
                }
                case "mutant_blaze" -> tooltip.add(text("guard",data.getInt("Phase"),7,""));
                case "mutant_hoglin" -> tooltip.add(text("rage",data.getInt("Phase")).copy().append(" ("+data.getInt("Anger")+"%)"));
                case "mutant_husk","mutant_frozen_zombie","mutant_jungle_zombie" -> tooltip.add(text("lives",data.getInt("Lives")));
                case "mutant_shulker_turret","mutant_shulker_trap","sentry_vine" -> tooltip.add(text("owner",
                        text(!data.getBoolean("Owned")?"unowned":data.getBoolean("Player")?"player":"summoner")));
            }
        }
    }
    private static final class Sand implements IServerDataProvider<BlockAccessor>,IBlockComponentProvider {
        @Override public ResourceLocation getUid() {
            return ResourceLocation.fromNamespaceAndPath(MutantmoreCompat.MOD_ID,"quicksand");
        }
        @Override public void appendServerData(CompoundTag tag,BlockAccessor accessor) {
            if(accessor.getBlock() instanceof Devices.Sand && accessor.getBlockEntity() instanceof Devices.Tile tile)
                tag.putBoolean("MutantMoreTemporary",tile.restore!=null);
        }
        @Override public void appendTooltip(ITooltip tooltip,BlockAccessor accessor,IPluginConfig config) {
            var data=accessor.getServerData();
            if(data.contains("MutantMoreTemporary")) tooltip.add(text(data.getBoolean("MutantMoreTemporary")?"temporary":"permanent"));
        }
    }
}
