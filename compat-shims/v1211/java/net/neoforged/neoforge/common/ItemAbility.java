package net.neoforged.neoforge.common;

import com.mojang.serialization.Codec;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** NeoForge's named tool action ("axe_strip", "shears_harvest", ...). Keystone answers them from vanilla tool classes. */
public final class ItemAbility {
    private static final Map<String, ItemAbility> ALL = new ConcurrentHashMap<>();
    public static final Codec<ItemAbility> CODEC = Codec.STRING.xmap(ItemAbility::get, ItemAbility::name);
    private final String name;
    private ItemAbility(String name) { this.name = name; }
    public static ItemAbility get(String name) { return ALL.computeIfAbsent(name, ItemAbility::new); }
    public static java.util.Collection<ItemAbility> getActions() { return ALL.values(); }
    public String name() { return name; }
    @Override public String toString() { return "ItemAbility[" + name + "]"; }
}
