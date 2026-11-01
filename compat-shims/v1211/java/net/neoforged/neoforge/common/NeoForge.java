package net.neoforged.neoforge.common;

import net.neoforged.bus.api.IEventBus;
/** The game event bus. */
public class NeoForge {
    public static final IEventBus EVENT_BUS = new dev.keystone.compat.neoforge.Bus("NeoForge.EVENT_BUS");
}
