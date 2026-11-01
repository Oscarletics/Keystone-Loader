package net.minecraftforge.fml.loading;

import java.nio.file.Path;
import net.minecraftforge.api.distmarker.Dist;
/** Facts about the running game, as NeoForge's FML would report them. */
public class FMLLoader {
    public static Dist getDist() { return "server".equals(System.getProperty("keystone.side")) ? Dist.DEDICATED_SERVER : Dist.CLIENT; }
    public static boolean isProduction() { return true; }
    public static LoadingModList getLoadingModList() { return LoadingModList.get(); }
    public static Path getGamePath() { return FMLPaths.GAMEDIR.get(); }
    public static String launcherHandlerName() { return "keystone"; }
}
