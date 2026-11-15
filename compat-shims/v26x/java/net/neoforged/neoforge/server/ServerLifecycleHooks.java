package net.neoforged.neoforge.server;

import java.util.List;
import net.minecraft.server.MinecraftServer;

/** NeoForge's server lifecycle helpers: the running server. The other members are stubs. */
@dev.keystone.compat.StubRest
public class ServerLifecycleHooks {
    /** @return the running server, or null */
    public static MinecraftServer getCurrentServer() { return dev.keystone.compat.GameHooks.server(); }

    /**
     * Collects the server's biome modifiers (NeoForge applies them here). Kept with NeoForge's shape so mods that add
     * modifiers by mixin into this method (Lithostitched modifies the list) load; Keystone does not apply NeoForge biome
     * modifiers on 26.x yet, so nothing calls it.
     */
    private static void runModifiers(MinecraftServer server) {
        List<Object> modifiers = server.registryAccess().lookup(net.neoforged.neoforge.registries.NeoForgeRegistries.Keys.BIOME_MODIFIERS)
                .map(r -> r.stream().map(o -> (Object) o).toList()).orElse(List.of());
        if (!modifiers.isEmpty()) dev.keystone.loader.KeystoneLoader.log(modifiers.size() + " NeoForge biome modifier(s) not applied (not supported on 26.x)");
    }
}
