package dev.keystone.compat.neoforge;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.gui.GuiLayer;
import net.neoforged.neoforge.client.gui.GuiLayerManager;

/** Client half of the NeoForge runtime: GUI layers registered through RegisterGuiLayersEvent. */
public final class NeoClientHooks {
    private NeoClientHooks() {}
    private static final List<GuiLayerManager.NamedLayer> LAYERS = new ArrayList<>();

    public static List<GuiLayerManager.NamedLayer> pending() { return LAYERS; }

    public static void layer(Identifier id, GuiLayer l, boolean low) {
        if (low) LAYERS.add(0, new GuiLayerManager.NamedLayer(id, l));
        else LAYERS.add(new GuiLayerManager.NamedLayer(id, l));
    }

    private static void draw(GuiGraphicsExtractor g, net.minecraft.client.DeltaTracker t) {
        for (Iterator<GuiLayerManager.NamedLayer> it = LAYERS.iterator(); it.hasNext(); ) {
            GuiLayerManager.NamedLayer n = it.next();
            try { n.layer().render(g, t); }
            catch (Throwable e) {
                dev.keystone.loader.failure.HandlerGuard.rethrowIfFatal(e);
                it.remove();
                org.apache.logging.log4j.LogManager.getLogger("Keystone").error("HUD layer of a converted mod failed and was turned off", e);
            }
        }
    }

    static void install() {
        dev.keystone.compat.ClientVersionHooks.loaderHud = (g, pt) -> {
            if (LAYERS.isEmpty()) return;
            draw(g, Minecraft.getInstance().getDeltaTracker());
        };
        // RegisterRenderers / RegisterLayerDefinitions run at the end of Minecraft.<init>, while the first resource
        // reload is usually still loading models in the background. Rebuilding then fails (vanilla renderers such as
        // the enchanting table or chests bake model layers that are not loaded yet). Wait for that reload: its own
        // BlockEntityRenderDispatcher / EntityRenderDispatcher pass already sees the new providers, and rebuilding once
        // it is done also covers a dispatcher that ran before RegisterRenderers.
        Minecraft mc = Minecraft.getInstance();
        if (mc == null) return;
        if (mc.gui != null && mc.gui.overlay() instanceof dev.keystone.compat.mixin.neo.LoadingOverlayAccessor lo && lo.keystone$reload() != null
                && !lo.keystone$reload().isDone()) {
            lo.keystone$reload().done().whenComplete((r, err) -> mc.execute(() -> rebuildRenderers(mc, "after the startup resource reload")));
        } else {
            rebuildRenderers(mc, "after RegisterRenderers");
        }
    }

    private static void rebuildRenderers(Minecraft mc, String when) {
        try {
            if (mc.getResourceManager() != null) {
                var rm = mc.getResourceManager();
                mc.getBlockEntityRenderDispatcher().onResourceManagerReload(rm);
                mc.getEntityRenderDispatcher().onResourceManagerReload(rm);
                dev.keystone.loader.KeystoneLoader.log("Compat: rebuilt entity and block-entity renderers " + when);
            }
        } catch (Throwable t) {
            dev.keystone.loader.failure.HandlerGuard.rethrowIfFatal(t);
            dev.keystone.loader.KeystoneLoader.logError("Compat: failed to rebuild renderers " + when + ": " + t);
        }
    }
}
