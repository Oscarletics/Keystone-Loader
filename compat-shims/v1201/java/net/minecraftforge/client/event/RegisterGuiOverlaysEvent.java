package net.minecraftforge.client.event;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;
/** HUD overlays registered here are drawn by Keystone after the vanilla HUD. */
public class RegisterGuiOverlaysEvent extends Event implements IModBusEvent {
    public void registerAboveAll(String id, IGuiOverlay o) { dev.keystone.compat.forge.ForgeClientHooks.overlay(o); }
    public void registerBelowAll(String id, IGuiOverlay o) { dev.keystone.compat.forge.ForgeClientHooks.overlay(o); }
    public void registerAbove(ResourceLocation other, String id, IGuiOverlay o) { dev.keystone.compat.forge.ForgeClientHooks.overlay(o); }
    public void registerBelow(ResourceLocation other, String id, IGuiOverlay o) { dev.keystone.compat.forge.ForgeClientHooks.overlay(o); }
}
