package net.neoforged.neoforge.client.event;

import java.util.function.Function;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;

/** Registers client renderers for mod tooltip components (used by vanilla and JEI tooltips). */
public class RegisterClientTooltipComponentFactoriesEvent extends Event implements IModBusEvent {
    public <T extends TooltipComponent> void register(Class<T> type, Function<? super T, ? extends ClientTooltipComponent> f) {
        dev.keystone.compat.neoforge.TooltipFactories.register(type, f);
    }
}
