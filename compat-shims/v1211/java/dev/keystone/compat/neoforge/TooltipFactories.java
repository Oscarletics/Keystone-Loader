package dev.keystone.compat.neoforge;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.world.inventory.tooltip.TooltipComponent;

/** Client tooltip component factories registered by NeoForge mods (RegisterClientTooltipComponentFactoriesEvent). */
public final class TooltipFactories {
    private TooltipFactories() {}
    private static final Map<Class<?>, Function<TooltipComponent, ClientTooltipComponent>> BY_TYPE = new ConcurrentHashMap<>();

    @SuppressWarnings("unchecked")
    public static <T extends TooltipComponent> void register(Class<T> type, Function<? super T, ? extends ClientTooltipComponent> f) {
        if (BY_TYPE.putIfAbsent(type, (Function<TooltipComponent, ClientTooltipComponent>) (Function<?, ?>) f) != null)
            throw new IllegalStateException("Duplicate tooltip component factory for " + type.getName());
    }

    /** The mod factory for this component's class, else vanilla's (which rejects unknown types, as NeoForge does). */
    public static ClientTooltipComponent create(TooltipComponent c) {
        for (Class<?> k = c.getClass(); k != null && k != Object.class; k = k.getSuperclass()) {
            Function<TooltipComponent, ClientTooltipComponent> f = BY_TYPE.get(k);
            if (f != null) return f.apply(c);
        }
        return ClientTooltipComponent.create(c);
    }
}
