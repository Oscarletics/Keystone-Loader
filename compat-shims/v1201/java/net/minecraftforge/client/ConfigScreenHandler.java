package net.minecraftforge.client;

import java.util.function.BiFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraftforge.fml.IExtensionPoint;
/** Accepted; Keystone does not show mod config screens yet (configs are TOML files under config/). */
public class ConfigScreenHandler {
    public record ConfigScreenFactory(BiFunction<Minecraft, Screen, Screen> screenFunction) implements IExtensionPoint<ConfigScreenFactory> {}
}
