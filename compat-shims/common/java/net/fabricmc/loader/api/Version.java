package net.fabricmc.loader.api;

/** A mod version. */
public interface Version extends Comparable<Version> {
    String getFriendlyString();
    static Version parse(String s) throws VersionParsingException { return dev.keystone.compat.fabric.SimpleVersion.of(s); }
}
