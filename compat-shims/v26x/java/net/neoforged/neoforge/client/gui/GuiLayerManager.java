package net.neoforged.neoforge.client.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

/** Keystone's stand-in for NeoForge's GUI layer manager. Layers are drawn by {@link dev.keystone.compat.neoforge.NeoClientHooks}. */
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
    public void render(GuiGraphicsExtractor g, DeltaTracker t) { for (NamedLayer n : layers) n.layer().render(g, t); }
    public void initModdedLayers() {}
    public int getLayerCount() { return layers.size(); }
}
