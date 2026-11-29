package net.fabricmc.fabric.api.resource.v1.pack;

/** How a mod's built-in pack is activated. */
public enum PackActivationType {
    NORMAL, DEFAULT_ENABLED, ALWAYS_ENABLED;
    public boolean isEnabledByDefault() { return this != NORMAL; }
}
