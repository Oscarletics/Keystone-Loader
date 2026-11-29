package net.neoforged.neoforge.client.event;

import java.util.List;
import java.util.function.UnaryOperator;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;
import net.neoforged.neoforge.client.gui.GuiLayer;
import net.neoforged.neoforge.client.gui.GuiLayerManager;

/** Keystone draws every mod layer over the vanilla HUD, in registration order (above/below hints are kept relative to other mod layers only). */
public class RegisterGuiLayersEvent extends Event implements IModBusEvent {
    private final List<GuiLayerManager.NamedLayer> layers;
    public RegisterGuiLayersEvent(List<GuiLayerManager.NamedLayer> layers) { this.layers = layers; }
    public void registerBelowAll(Identifier id, GuiLayer l) { layers.add(0, new GuiLayerManager.NamedLayer(id, l)); }
    public void registerAboveAll(Identifier id, GuiLayer l) { layers.add(new GuiLayerManager.NamedLayer(id, l)); }
    public void registerBelow(Identifier other, Identifier id, GuiLayer l) { insert(other, id, l, true); }
    public void registerAbove(Identifier other, Identifier id, GuiLayer l) { insert(other, id, l, false); }
    public void replaceLayer(Identifier id, GuiLayer l) {
        for (int i = 0; i < layers.size(); i++)
            if (layers.get(i).name().equals(id)) { layers.set(i, new GuiLayerManager.NamedLayer(id, l)); return; }
        registerAboveAll(id, l);
    }
    public void wrapLayer(Identifier id, UnaryOperator<GuiLayer> w) {
        for (int i = 0; i < layers.size(); i++)
            if (layers.get(i).name().equals(id)) { layers.set(i, new GuiLayerManager.NamedLayer(id, w.apply(layers.get(i).layer()))); return; }
    }
    private void insert(Identifier other, Identifier id, GuiLayer l, boolean below) {
        for (int i = 0; i < layers.size(); i++)
            if (layers.get(i).name().equals(other)) { layers.add(below ? i : i + 1, new GuiLayerManager.NamedLayer(id, l)); return; }
        registerAboveAll(id, l);
    }
}
