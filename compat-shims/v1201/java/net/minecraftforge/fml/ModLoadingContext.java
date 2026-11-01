package net.minecraftforge.fml;

import net.minecraftforge.fml.config.*;
/** The mod currently being constructed (deprecated in NeoForge, still used by older mods). */
public class ModLoadingContext {
    private static final ModLoadingContext INSTANCE = new ModLoadingContext();
    private static volatile ModContainer active;
    public static ModLoadingContext get() { return INSTANCE; }
    public static void keystone$setActive(ModContainer c) { active = c; }
    public ModContainer getActiveContainer() { return active; }
    public String getActiveNamespace() { return active == null ? "minecraft" : active.getNamespace(); }
    public void registerConfig(ModConfig.Type t, IConfigSpec s) { active.registerConfig(t, s); }
    public void registerConfig(ModConfig.Type t, IConfigSpec s, String f) { active.registerConfig(t, s, f); }
    public <T extends IExtensionPoint> void registerExtensionPoint(Class<? extends T> p, java.util.function.Supplier<? extends T> e) { active.registerExtensionPoint(p, e); }
}
