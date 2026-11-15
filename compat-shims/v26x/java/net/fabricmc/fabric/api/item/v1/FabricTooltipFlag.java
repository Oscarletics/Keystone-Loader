package net.fabricmc.fabric.api.item.v1;

/** Fabric's extension of TooltipFlag (Keystone: the default only; vanilla TooltipFlag does not implement it). */
public interface FabricTooltipFlag {
    default boolean shouldDisplayAllInformation() { return true; }
}
