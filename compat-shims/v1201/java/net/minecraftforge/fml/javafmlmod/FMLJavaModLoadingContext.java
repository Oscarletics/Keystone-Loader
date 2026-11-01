package net.minecraftforge.fml.javafmlmod;

import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
/** The mod being constructed and its mod bus. */
public class FMLJavaModLoadingContext {
    private static final FMLJavaModLoadingContext INSTANCE = new FMLJavaModLoadingContext();
    public static FMLJavaModLoadingContext get() { return INSTANCE; }
    public IEventBus getModEventBus() { return ModLoadingContext.get().getActiveContainer().getEventBus(); }
    public net.minecraftforge.fml.ModContainer getContainer() { return ModLoadingContext.get().getActiveContainer(); }
    public void registerConfig(net.minecraftforge.fml.config.ModConfig.Type t, net.minecraftforge.fml.config.IConfigSpec s) { ModLoadingContext.get().registerConfig(t, s); }
}
