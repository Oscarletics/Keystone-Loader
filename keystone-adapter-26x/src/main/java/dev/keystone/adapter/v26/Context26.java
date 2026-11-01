package dev.keystone.adapter.v26;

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

import java.util.HashMap;
import java.util.Map;

/** Per-mod context on 26.x. */
final class Context26 implements ModContext {
    private final ModManifest m;
    private final org.slf4j.Logger log;
    Context26(ModManifest m) { this.m = m; this.log = LoggerFactory.getLogger(m.name()); }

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
        return (name, ex) -> { Hooks.COMMANDS.put(name, ex); log.info("Command /{} recorded (Brigadier bridge pending)", name); };
    }
    @Override public Networking network() { throw new UnsupportedOperationException("networking not implemented on 26.x yet"); }
    @Override public ModConfig config(ConfigSpec spec) {
        Map<String, Object> values = new HashMap<>();
        for (ConfigSpec.Key<?> k : spec.keys()) values.put(k.path(), k.defaultValue());
        return new ModConfig() {
            @SuppressWarnings("unchecked") public <T> T get(ConfigSpec.Key<T> k) { return (T) values.get(k.path()); }
            public <T> void set(ConfigSpec.Key<T> k, T v) { values.put(k.path(), v); }
        };
    }
    @Override public Side side() { return Side.SERVER; }
    @Override public Features features() {
        return new Features() {
            public boolean has(Feature f) { return true; }
            public String gameVersion() { return SharedConstants.getCurrentVersion().name(); }
            public String apiVersion() { return dev.keystone.loader.KeystoneLoader.API_VERSION; }
        };
    }
}
