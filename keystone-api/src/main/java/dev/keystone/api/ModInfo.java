package dev.keystone.api;

/** Read-only view of a loaded mod's manifest. */
public interface ModInfo {
    /**
     * @return the mod id
     */
    String id();
    /**
     * @return the mod's version string
     */
    String version();
    /**
     * @return the display name
     */
    String name();
}
