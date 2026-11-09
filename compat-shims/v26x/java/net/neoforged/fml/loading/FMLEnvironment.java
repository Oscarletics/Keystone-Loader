package net.neoforged.fml.loading;

import net.neoforged.api.distmarker.Dist;

/** FML 12 (NeoForge 26.x): static shortcuts to the current loader. */
public final class FMLEnvironment {
    private FMLEnvironment() {}
    public static Dist getDist() { return FMLLoader.getCurrent().getDist(); }
    public static boolean isProduction() { return true; }
}
