package net.fabricmc.fabric.api.resource;
/** How a built-in pack is enabled. */
public enum ResourcePackActivationType { NORMAL, DEFAULT_ENABLED, ALWAYS_ENABLED; public boolean isEnabledByDefault() { return this != NORMAL; } }
