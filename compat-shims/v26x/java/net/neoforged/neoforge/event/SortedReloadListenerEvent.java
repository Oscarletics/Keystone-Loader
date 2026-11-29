package net.neoforged.neoforge.event;

import java.util.*;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.neoforged.bus.api.Event;

/**
 * NeoForge's named, ordered reload listener registration. Mod listeners run after vanilla's, in an order that honours
 * the dependencies mods declare between their own listeners (dependencies on vanilla listeners are met by running after them).
 */
@dev.keystone.compat.StubRest
public abstract class SortedReloadListenerEvent extends Event {
    private final Map<Identifier, PreparableReloadListener> registry = new LinkedHashMap<>();
    private final Map<Identifier, Set<Identifier>> after = new HashMap<>(); // listener -> listeners that must run before it

    protected SortedReloadListenerEvent() {}

    /** Adds a listener under a unique name. */
    public void addListener(Identifier key, PreparableReloadListener listener) {
        if (registry.containsKey(key)) throw new IllegalArgumentException("Attempted to register two reload listeners under the same key: " + key);
        if (registry.containsValue(listener)) throw new IllegalArgumentException("Attempted to register the same reload listener twice: " + key);
        registry.put(key, listener);
    }

    /** Declares that {@code first} must run before {@code second}. */
    public void addDependency(Identifier first, Identifier second) { after.computeIfAbsent(second, k -> new LinkedHashSet<>()).add(first); }

    public Map<Identifier, PreparableReloadListener> getRegistry() { return Collections.unmodifiableMap(registry); }

    /** The added listeners in dependency order (registration order where free); a cycle falls back to registration order. */
    public List<PreparableReloadListener> keystone$sorted() {
        List<PreparableReloadListener> out = new ArrayList<>();
        Set<Identifier> done = new HashSet<>(), visiting = new HashSet<>();
        for (Identifier id : registry.keySet()) visit(id, done, visiting, out);
        return out;
    }
    private void visit(Identifier id, Set<Identifier> done, Set<Identifier> visiting, List<PreparableReloadListener> out) {
        if (done.contains(id) || !registry.containsKey(id)) return;
        if (!visiting.add(id)) return; // cycle: leave the rest in registration order
        for (Identifier dep : after.getOrDefault(id, Set.of())) visit(dep, done, visiting, out);
        visiting.remove(id);
        if (done.add(id)) out.add(registry.get(id));
    }
}
