package net.minecraftforge.fml.loading;

import net.minecraftforge.api.distmarker.Dist;
public class FMLEnvironment {
    public static final Dist dist = FMLLoader.getDist();
    public static final boolean production = true;
    public static final boolean secureJarsEnabled = false;
}
