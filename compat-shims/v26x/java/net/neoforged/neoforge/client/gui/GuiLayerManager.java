package net.neoforged.neoforge.client.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

/** Keystone's implementation of NeoForge's GUI layer manager. Vanilla and mod layers are composited by the Hud mixin. */
public class GuiLayerManager {
    public record NamedLayer(Identifier name, GuiLayer layer) {}

    private final List<NamedLayer> layers = new ArrayList<>();

    public GuiLayerManager add(Identifier id, GuiLayer layer) { layers.add(new NamedLayer(id, layer)); return this; }
    public GuiLayerManager add(Identifier id, Consumer<GuiGraphicsExtractor> c, BooleanSupplier visible) {
        return add(id, (g, t) -> { if (visible.getAsBoolean()) c.accept(g); }, visible);
    }
    public GuiLayerManager add(Identifier id, GuiLayer layer, BooleanSupplier visible) {
        return add(id, (g, t) -> { if (visible.getAsBoolean()) layer.render(g, t); });
    }
    public GuiLayerManager add(GuiLayerManager other, BooleanSupplier visible) {
        return add(Identifier.withDefaultNamespace("keystone_nested_" + other.hashCode()), (g, t) -> { if (visible.getAsBoolean()) other.render(g, t); });
    }
    public List<NamedLayer> layers() { return layers; }

    public void render(GuiGraphicsExtractor g, DeltaTracker t) {
        if (net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.client.event.RenderGuiEvent.Pre(g, t)).isCanceled()) return;
        for (NamedLayer n : layers) {
            if (net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.client.event.RenderGuiLayerEvent.Pre(g, t, n.name(), n.layer())).isCanceled()) continue;
            n.layer().render(g, t);
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.client.event.RenderGuiLayerEvent.Post(g, t, n.name(), n.layer()));
        }
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.client.event.RenderGuiEvent.Post(g, t));
    }

    public void initModdedLayers() {}
    public int getLayerCount() { return layers.size(); }
}
