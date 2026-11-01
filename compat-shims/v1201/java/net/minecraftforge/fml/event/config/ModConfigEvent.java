package net.minecraftforge.fml.event.config;

import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.IModBusEvent;
public abstract class ModConfigEvent extends Event implements IModBusEvent {
    private final ModConfig config;
    protected ModConfigEvent(ModConfig c) { config = c; }
    public ModConfig getConfig() { return config; }
    public static class Loading extends ModConfigEvent { public Loading(ModConfig c) { super(c); } }
    public static class Reloading extends ModConfigEvent { public Reloading(ModConfig c) { super(c); } }
    public static class Unloading extends ModConfigEvent { public Unloading(ModConfig c) { super(c); } }
}
