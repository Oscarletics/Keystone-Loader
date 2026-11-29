package dev.keystone.adapter.v1201;

import dev.keystone.api.*;
import dev.keystone.api.command.Commands;
import dev.keystone.api.config.ConfigSpec;
import dev.keystone.api.config.ModConfig;
import dev.keystone.api.event.EventBus;
import dev.keystone.api.log.Logger;
import dev.keystone.api.network.Networking;
import dev.keystone.manifest.ModManifest;
import net.minecraft.SharedConstants;
import org.slf4j.LoggerFactory;


/** Per-mod context on 1201. */
final class Context1201 implements ModContext {
    private final ModManifest m;
    private final org.slf4j.Logger log;
    Context1201(ModManifest m) { this.m = m; this.log = LoggerFactory.getLogger(m.name()); }

    @Override public ModInfo info() {
        return new ModInfo() {
            public String id() { return m.id(); }
            public String version() { return m.version(); }
            public String name() { return m.name(); }
        };
    }
    @Override public Logger logger() {
        return new Logger() {
            public void info(String s, Object... a) { log.info(s, a); }
            public void warn(String s, Object... a) { log.warn(s, a); }
            public void error(String s, Object... a) { log.error(s, a); }
            public void debug(String s, Object... a) { log.debug(s, a); }
        };
    }
    @Override public EventBus events() { return Hooks.EVENTS; }
    @Override public Commands commands() {
        return (name, ex) -> { Hooks.COMMANDS.put(name, ex); log.info("Command /{} will be registered with Brigadier", name); };
    }
    @Override public Networking network() { return Net1201.forMod(m.id()); }
    @Override public ModConfig config(ConfigSpec spec) {
        java.nio.file.Path f = java.nio.file.Paths.get(System.getProperty("keystone.configDir", "config"), m.id() + ".toml");
        try {
            dev.keystone.loader.config.ConfigFile c = dev.keystone.loader.config.ConfigFile.load(f, spec);
            for (String w : c.warnings()) log.warn("{}: {}", f, w);
            log.info("Config loaded from {}", f.toAbsolutePath());
            return c;
        } catch (java.io.IOException e) { throw new java.io.UncheckedIOException("Cannot load " + f, e); }
    }
    /** Physical side: CLIENT when the game client classes are present (Prism/launcher), else SERVER. */
    static final Side SIDE = Context1201.class.getClassLoader().getResource("net/minecraft/client/Minecraft.class") != null ? Side.CLIENT : Side.SERVER;
    @Override public Side side() { return SIDE; }
    @Override public Features features() {
        return new Features() {
            public boolean has(Feature f) {
                switch (f) {
                    case GUI_MENUS:
                    case HUD:
                    case EQUIPMENT:
                    case SOUNDS:
                    case PARTICLES:
                    case MOB_EFFECTS:
                    case KEY_INPUT:
                        return false;
                    default:
                        return true;
                }
            }
            public String gameVersion() { return SharedConstants.getCurrentVersion().getName(); }
            public String apiVersion() { return dev.keystone.loader.KeystoneLoader.API_VERSION; }
        };
    }
}
