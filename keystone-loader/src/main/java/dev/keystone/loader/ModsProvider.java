package dev.keystone.loader;

import dev.keystone.api.ModInfo;
import dev.keystone.api.Mods;
import dev.keystone.loader.compat.CompatSupport;
import dev.keystone.loader.compat.ConvertedMod;
import dev.keystone.loader.discovery.ModDiscovery;
import dev.keystone.manifest.VersionRange;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** {@link Mods} data: Minecraft, Keystone itself, every Keystone mod and every converted Fabric/NeoForge mod. */
final class ModsProvider implements Mods.Provider {
    static ModInfo info(final String id, final String version, final String name) {
        return new ModInfo() {
            public String id() { return id; }
            public String version() { return version; }
            public String name() { return name; }
            @Override public String toString() { return id + " " + version; }
        };
    }

    @Override public List<ModInfo> all() {
        List<ModInfo> r = new ArrayList<ModInfo>();
        Set<String> seen = new LinkedHashSet<String>();
        r.add(info("minecraft", String.valueOf(KeystoneLoader.gameVersion()), "Minecraft")); seen.add("minecraft");
        r.add(info("keystone", KeystoneLoader.VERSION, "Keystone")); seen.add("keystone");
        for (ModDiscovery.Candidate c : KeystoneLoader.mods())
            if (seen.add(c.manifest().id())) r.add(info(c.manifest().id(), c.manifest().version(), c.manifest().name()));
        for (ConvertedMod m : CompatSupport.loaded())
            if (m.id != null && seen.add(m.id)) r.add(info(m.id, m.version == null ? "0" : m.version, m.name == null ? m.id : m.name));
        return r;
    }

    @Override public boolean matches(String version, String range) {
        try { return VersionRange.parse(range).contains(version); }
        catch (RuntimeException e) { return false; }
    }
}
