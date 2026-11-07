package net.neoforged.neoforge.common;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** A named way of curing mob effects (milk, honey, ...). Interned by name. */
public final class EffectCure {
    private static final Map<String, EffectCure> BY_NAME = new ConcurrentHashMap<>();
    private final String name;
    private EffectCure(String name) { this.name = name; }
    public static EffectCure get(String name) { return BY_NAME.computeIfAbsent(name, EffectCure::new); }
    public String name() { return name; }
    @Override public String toString() { return "EffectCure[" + name + "]"; }
}
