package dev.keystone.compat.forge;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.*;
import net.minecraftforge.common.MinecraftForge;
/** Client half of the Forge runtime: registered overlays and RenderGuiOverlayEvent, each turned off if it throws. */
public final class ForgeClientHooks {
    private ForgeClientHooks() {}
    private static final List<IGuiOverlay> overlays = new ArrayList<>();
    private static boolean eventsBroken;
    private static final VanillaGuiOverlay[] FIRED = {VanillaGuiOverlay.PLAYER_HEALTH, VanillaGuiOverlay.ARMOR_LEVEL, VanillaGuiOverlay.FOOD_LEVEL, VanillaGuiOverlay.AIR_LEVEL, VanillaGuiOverlay.EXPERIENCE_BAR, VanillaGuiOverlay.HOTBAR};
    public static void overlay(IGuiOverlay o) { overlays.add(o); }
    static void install() {
        dev.keystone.compat.ClientVersionHooks.loaderHud = (g, pt) -> {
            Minecraft mc = Minecraft.getInstance();
            int w = g.guiWidth(), h = g.guiHeight();
            for (Iterator<IGuiOverlay> it = overlays.iterator(); it.hasNext(); ) {
                IGuiOverlay o = it.next();
                try { o.render(mc.gui instanceof ForgeGui fg ? fg : null, g, pt, w, h); } catch (Throwable e) { dev.keystone.loader.failure.HandlerGuard.rethrowIfFatal(e); it.remove(); fail(e); }
            }
            if (eventsBroken) return;
            try {
                for (VanillaGuiOverlay v : FIRED) MinecraftForge.EVENT_BUS.post(new RenderGuiOverlayEvent.Post(mc.getWindow(), g, pt, v.type()));
            } catch (Throwable e) { dev.keystone.loader.failure.HandlerGuard.rethrowIfFatal(e); eventsBroken = true; fail(e); }
        };
    }
    private static void fail(Throwable e) { org.apache.logging.log4j.LogManager.getLogger("Keystone").error("HUD code of a converted Forge mod failed and was turned off", e); }
}
