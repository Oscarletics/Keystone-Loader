package dev.keystone.api.gui;

/** A callback drawn every client frame on the in-game HUD. */
@FunctionalInterface
public interface HudOverlay {
    /**
     * @param ctx drawing surface
     */
    void render(HudContext ctx);
}
