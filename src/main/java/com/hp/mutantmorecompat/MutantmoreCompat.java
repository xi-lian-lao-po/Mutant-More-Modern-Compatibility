package com.hp.mutantmorecompat;

import com.mojang.logging.LogUtils;
import java.io.IOException;
import net.minecraft.server.packs.PackType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.event.AddPackFindersEvent;

@Mod(MutantmoreCompat.MOD_ID)
public final class MutantmoreCompat {
    public static final String MOD_ID = "mutantmore_compat";
    public static final String NS = "mutantmore";

    public MutantmoreCompat(IEventBus bus, ModContainer container) {
        if (ModList.get().isLoaded(NS)) throw new IllegalStateException("Mutant More is already active. Exclude mutantmore from other loaders.");
        boolean client = FMLEnvironment.getDist().isClient();
        ArchiveData packs;
        try {
            packs = new ArchiveData(client);
        } catch (IOException e) {
            throw new IllegalStateException("Install one original mods/mutantmore-1.20.1-early_access-2.0.0.jar (CurseForge file 7404733) on both sides", e);
        }
        bus.addListener((AddPackFindersEvent event) ->
            LocalPack.install(event, event.getPackType() == PackType.SERVER_DATA ? packs.data : packs.assets));
        Content.register(bus, packs);
        container.registerConfig(ModConfig.Type.SERVER, Content.CONFIG);
        container.registerConfig(ModConfig.Type.CLIENT,Configs.CLIENT);
        Mutations.register(bus,packs);
        WorldEvents.register();
        Shake.register(bus);
        FollowFx.register(bus);
        Heat.register(bus);
        UseAttack.register(bus);
        RodlingMenu.register(bus);
        if (client) ClientViews.register(bus);
        LogUtils.getLogger().info("Verified Mutant More 7404733, {} server entries, {} client entries, {} sounds",
                packs.data.values().stream().mapToInt(java.util.Map::size).sum(),
                packs.assets.values().stream().mapToInt(java.util.Map::size).sum(), packs.sounds.size());
    }
}


