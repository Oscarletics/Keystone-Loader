package net.neoforged.fml.loading;

import java.nio.file.Path;
import net.neoforged.api.distmarker.Dist;

/** FML 12 (NeoForge 26.x) loader facts: one current instance instead of static getters. */
public final class FMLLoader implements AutoCloseable {
    private static final FMLLoader CURRENT = new FMLLoader();
    private FMLLoader() {}
    public static FMLLoader getCurrent() { return CURRENT; }
    public static FMLLoader getCurrentOrNull() { return CURRENT; }
    public Dist getDist() { return "server".equals(System.getProperty("keystone.side")) ? Dist.DEDICATED_SERVER : Dist.CLIENT; }
    public boolean isProduction() { return true; }
    public LoadingModList getLoadingModList() { return LoadingModList.get(); }
    public Path getGameDir() { return FMLPaths.GAMEDIR.get(); }
    public VersionInfo getVersionInfo() { String mc = dev.keystone.loader.KeystoneLoader.gameVersion(); return new VersionInfo(dev.keystone.compat.neoforge.NeoForgeRuntime.NEOFORGE_VERSION, mc, mc); }
    public ClassLoader getCurrentClassLoader() { return FMLLoader.class.getClassLoader(); }
    public void addCloseCallback(AutoCloseable c) {}
    @Override public void close() {}
}
