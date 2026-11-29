package dev.keystone.compat.fabric;

import dev.keystone.loader.compat.CompatRuntime;
import dev.keystone.loader.compat.ConvertedMod;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.DedicatedServerModInitializer;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;

/** Starts converted Fabric mods: preLaunch + main with Keystone's mod init, client and server when those sides start. */
public final class FabricRuntime implements CompatRuntime {
    @Override public String loader() { return "fabric"; }

    @Override public void init(ConvertedMod mod, String phase) throws Throwable {
        FabricLoaderImpl l = FabricLoaderImpl.INSTANCE;
        if (phase.equals("main")) {
            for (String e : mod.entry("preLaunch")) ((PreLaunchEntrypoint) l.create(e, PreLaunchEntrypoint.class)).onPreLaunch();
            for (String e : mod.entry("main")) ((ModInitializer) l.create(e, ModInitializer.class)).onInitialize();
        } else if (phase.equals("client")) {
            for (String e : mod.entry("client")) ((ClientModInitializer) l.create(e, ClientModInitializer.class)).onInitializeClient();
        } else if (phase.equals("server")) {
            for (String e : mod.entry("server")) ((DedicatedServerModInitializer) l.create(e, DedicatedServerModInitializer.class)).onInitializeServer();
        }
    }

    // CLIENT_STARTED fires when the client's main loop starts (MinecraftClientMixin.run), like Fabric API, not here:
    // client entrypoints run early in the constructor, before options, resources and the window exist
}
