package dev.keystone.loader.compat;

import java.util.ArrayList;
import java.util.List;

/**
 * Specialist per-mod compatibility patches, keyed on loader, mod id and version (see COMPAT.md, "Compat patches").
 * Generic fixes belong in the compatibility layers; this table is for popular mods that need something of their own:
 * a clean refusal with an explanation, a warning, or a fix that only makes sense for that mod.
 */
public final class CompatPatches {
    /** What a patch does to the mod. */
    public enum Action { BLOCK, WARN }

    /** One entry; {@code versionPrefix} "" matches every version. */
    public static final class Patch {
        public final String loader, modId, versionPrefix, message; public final Action action;
        Patch(String loader, String modId, String versionPrefix, Action action, String message) {
            this.loader = loader; this.modId = modId; this.versionPrefix = versionPrefix; this.action = action; this.message = message;
        }
        boolean matches(ConvertedMod m) { return (loader.equals("*") || loader.equals(m.loader)) && modId.equals(m.originalId) && (m.version == null ? versionPrefix.isEmpty() : m.version.startsWith(versionPrefix)); }
    }

    private static final List<Patch> PATCHES = new ArrayList<Patch>();
    static {
        PATCHES.add(new Patch("neoforge", "ferritecore", "", Action.BLOCK,
            "its NeoForge build replaces block-state property maps through NeoForge's patched StateHolder, which crashes on vanilla's (use the Fabric build of FerriteCore instead; it works)"));
        PATCHES.add(new Patch("neoforge", "lithium", "", Action.BLOCK,
            "its NeoForge build reads chunk and block-update fields that only NeoForge's patched game has (e.g. ChunkHolder.currentlyLoading); try the Fabric build of Lithium instead"));
        PATCHES.add(new Patch("fabric", "sodium", "", Action.WARN,
            "Sodium support is experimental (specialist patch); report rendering problems with Sodium removed first"));
        for (String l : new String[] {"neoforge", "forge"}) PATCHES.add(new Patch(l, "sodium", "", Action.BLOCK,
            "the NeoForge/Forge build of Sodium relies on loader-patched rendering hooks Keystone does not provide; use the Fabric build of Sodium instead (experimental)"));
    }
    private CompatPatches() {}

    /** @return patches for a mod (read-only list) */
    public static List<Patch> all() { return java.util.Collections.unmodifiableList(PATCHES); }

    /** Applies matching patches; may set the mod BLOCKED. */
    static void apply(ConvertedMod m) {
        for (Patch p : PATCHES) {
            if (!p.matches(m)) continue;
            if (p.action == Action.BLOCK) { m.status = ConvertedMod.Status.BLOCKED; m.reason = "Compat patch: " + p.message; return; }
            m.warnings.add("Compat patch: " + p.message);
        }
    }
}
