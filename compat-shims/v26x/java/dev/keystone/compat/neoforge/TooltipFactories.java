package dev.keystone.compat.neoforge;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import org.slf4j.LoggerFactory;

/** Client tooltip component factories registered by NeoForge mods (RegisterClientTooltipComponentFactoriesEvent). */
public final class TooltipFactories {
    private TooltipFactories() {}
    public static final Map<Class<? extends TooltipComponent>, Function<TooltipComponent, ClientTooltipComponent>> MAP = new ConcurrentHashMap<>();
    private static final Set<Class<?>> UNKNOWN = ConcurrentHashMap.newKeySet();

    /** A zero-size stand-in used when a component has no factory, so an unknown type does not crash the client. */
    public static final ClientTooltipComponent EMPTY = new ClientTooltipComponent() {
        @Override public int getHeight(Font font) { return 0; }
        @Override public int getWidth(Font font) { return 0; }
    };

    @SuppressWarnings("unchecked")
    public static <T extends TooltipComponent> void register(Class<T> type, Function<? super T, ? extends ClientTooltipComponent> f) {
        if (MAP.putIfAbsent(type, (Function<TooltipComponent, ClientTooltipComponent>) (Function<?, ?>) f) != null)
            throw new IllegalStateException("Duplicate tooltip component factory for " + type.getName());
    }

    /** The factory registered for {@code c}'s class (or a superclass), or {@code null} if none. */
    public static ClientTooltipComponent lookup(TooltipComponent c) {
        if (c == null) return null;
        for (Class<?> k = c.getClass(); k != null && k != Object.class; k = k.getSuperclass()) {
            Function<TooltipComponent, ClientTooltipComponent> f = MAP.get(k);
            if (f != null) return f.apply(c);
        }
        return null;
    }

    /**
     * The mod factory for this component, else vanilla's path when the component itself is already a
     * {@link ClientTooltipComponent}, else a zero-size stand-in (unknown types are logged once, not thrown).
     */
    public static ClientTooltipComponent create(TooltipComponent c) {
        if (c == null) return EMPTY;
        ClientTooltipComponent made = lookup(c);
        if (made != null) return made;
        if (c instanceof ClientTooltipComponent existing) return existing;
        return unknown(c);
    }

    public static ClientTooltipComponent unknown(TooltipComponent c) {
        if (UNKNOWN.add(c.getClass()))
            LoggerFactory.getLogger("Keystone").warn("Unknown TooltipComponent {} (no RegisterClientTooltipComponentFactoriesEvent factory); skipping it", c.getClass().getName());
        return EMPTY;
    }
}
