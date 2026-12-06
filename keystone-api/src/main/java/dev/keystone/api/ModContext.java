package dev.keystone.api;

import dev.keystone.api.command.Commands;
import dev.keystone.api.config.ConfigSpec;
import dev.keystone.api.config.ModConfig;
import dev.keystone.api.event.EventBus;
import dev.keystone.api.log.Logger;
import dev.keystone.api.network.Networking;

/** Everything a mod needs, scoped to that mod. Supplied by the loader. */
public interface ModContext {
    /**
     * @return metadata from this mod's manifest
     */
    ModInfo info();
    /**
     * @return a logger prefixed with the mod id
     */
    Logger logger();
    /**
     * @return the global event bus
     */
    EventBus events();
    /**
     * @return the command registrar
     */
    Commands commands();
    /**
     * @return networking for this mod's channel
     */
    Networking network();
    /**
     * Registers (or loads) this mod's config file.
     * @param spec the config description
     * @return live config values
     */
    ModConfig config(ConfigSpec spec);
    /**
     * @return the physical side the game is running on
     */
    Side side();
    /**
     * @return what the running adapter supports
     */
    Features features();
    /**
     * Creates an identifier in this mod's namespace.
     * @param path the path
     * @return {@code modid:path}
     */
    default Identifier id(String path) { return Identifier.of(info().id(), path); }
    /**
     * @return inter-mod messaging for this mod; see {@link Mods}
     */
    default Mods.InterMod interMod() { return Mods.interMod(info().id()); }
}
