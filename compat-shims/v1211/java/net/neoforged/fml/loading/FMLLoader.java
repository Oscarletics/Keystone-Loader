package net.neoforged.fml.loading;

import java.nio.file.Path;
import net.neoforged.api.distmarker.Dist;
/** Facts about the running game, as NeoForge's FML would report them. */
public class FMLLoader {
    public static Dist getDist() { return "server".equals(System.getProperty("keystone.side")) ? Dist.DEDICATED_SERVER : Dist.CLIENT; }
    public static boolean isProduction() { return true; }
    public static VersionInfo versionInfo() { String mc = dev.keystone.loader.KeystoneLoader.gameVersion(); return new VersionInfo(dev.keystone.compat.neoforge.NeoForgeRuntime.NEOFORGE_VERSION, "4.0.0", mc, mc); }
    public static LoadingModList getLoadingModList() { return LoadingModList.get(); }
    public static Path getGamePath() { return FMLPaths.GAMEDIR.get(); }
    public static String launcherHandlerName() { return "keystone"; }
}
