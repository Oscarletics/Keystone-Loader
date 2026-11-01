package net.neoforged.neoforge.client.event;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.world.inventory.*;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;
public class RegisterMenuScreensEvent extends Event implements IModBusEvent {
    public <M extends AbstractContainerMenu, U extends Screen & MenuAccess<M>> void register(MenuType<? extends M> type, MenuScreens.ScreenConstructor<M, U> factory) {
        try { MenuScreens.register(type, factory); }
        catch (IllegalStateException dup) { dev.keystone.loader.KeystoneLoader.log("Compat: " + dup.getMessage() + " (screen already registered; keeping the first)"); }
    }
}
