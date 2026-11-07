package net.neoforged.neoforge.common.extensions;

/** NeoForge's TooltipFlag additions (modifier-key state for tooltips). Keystone answers false off the client. */
public interface TooltipFlagExtension {
    default boolean hasShiftDown() { return false; }
    default boolean hasControlDown() { return false; }
    default boolean hasAltDown() { return false; }
}
