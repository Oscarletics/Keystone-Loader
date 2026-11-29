package dev.keystone.compat.neoforge;

/** Implemented by {@code HudMixin}: posts {@code RegisterGuiLayersEvent} once vanilla HUD layers are registered. */
public interface HudAccess {
    void initModdedOverlays();
}
