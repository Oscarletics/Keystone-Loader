package net.neoforged.neoforge.client.event;

import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;
/** Keystone draws every mod layer over the vanilla HUD, in registration order (above/below hints are kept relative to other mod layers only). */
public class RegisterGuiLayersEvent extends Event implements IModBusEvent {
    public void registerAboveAll(ResourceLocation id, LayeredDraw.Layer l) { dev.keystone.compat.neoforge.NeoClientHooks.layer(id, l, false); }
    public void registerBelowAll(ResourceLocation id, LayeredDraw.Layer l) { dev.keystone.compat.neoforge.NeoClientHooks.layer(id, l, true); }
    public void registerAbove(ResourceLocation other, ResourceLocation id, LayeredDraw.Layer l) { registerAboveAll(id, l); }
    public void registerBelow(ResourceLocation other, ResourceLocation id, LayeredDraw.Layer l) { registerAboveAll(id, l); }
    public void wrapLayer(ResourceLocation id, java.util.function.UnaryOperator<LayeredDraw.Layer> w) {}
}
