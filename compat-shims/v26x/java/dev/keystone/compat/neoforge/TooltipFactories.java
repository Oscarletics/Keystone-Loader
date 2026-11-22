package dev.keystone.compat.neoforge;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.world.inventory.tooltip.TooltipComponent;

/** Client tooltip component factories registered by NeoForge mods (RegisterClientTooltipComponentFactoriesEvent). */
public final class TooltipFactories {
    private TooltipFactories() {}
    public static final Map<Class<? extends TooltipComponent>, Function<TooltipComponent, ClientTooltipComponent>> MAP = new ConcurrentHashMap<>();

    @SuppressWarnings("unchecked")
    public static <T extends TooltipComponent> void register(Class<T> type, Function<? super T, ? extends ClientTooltipComponent> f) {
        if (MAP.putIfAbsent(type, (Function<TooltipComponent, ClientTooltipComponent>) (Function<?, ?>) f) != null)
            throw new IllegalStateException("Duplicate tooltip component factory for " + type.getName());
    }

    public static ClientTooltipComponent create(TooltipComponent c) {
        for (Class<?> k = c.getClass(); k != null && k != Object.class; k = k.getSuperclass()) {
            Function<TooltipComponent, ClientTooltipComponent> f = MAP.get(k);
            if (f != null) return f.apply(c);
        }
        return ClientTooltipComponent.create(c);
    }
}
