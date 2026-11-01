package net.fabricmc.fabric.api.client.rendering.v1;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphics;

/** Draw on the HUD after vanilla. */
@FunctionalInterface
public interface HudRenderCallback {
    Event<HudRenderCallback> EVENT = EventFactory.createArrayBacked(HudRenderCallback.class, cs -> (g, t) -> { for (HudRenderCallback c : cs) c.onHudRender(g, t); });
    void onHudRender(GuiGraphics drawContext, DeltaTracker tickCounter);
}
