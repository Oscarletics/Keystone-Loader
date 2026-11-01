package net.neoforged.neoforge.client.gui;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.fml.ModContainer;
/** Keystone's stand-in: points the player at the config files (no in-game editor yet). */
public class ConfigurationScreen extends Screen {
    private final ModContainer mod; private final Screen parent;
    public ConfigurationScreen(ModContainer mod, Screen parent) { super(Component.literal(mod.getModInfo().getDisplayName())); this.mod = mod; this.parent = parent; }
    @Override protected void init() { addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose()).bounds(width / 2 - 100, height - 40, 200, 20).build()); }
    @Override public void render(net.minecraft.client.gui.GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        g.drawCenteredString(font, title, width / 2, 20, 0xFFFFFF);
        g.drawCenteredString(font, Component.literal("Edit config/" + mod.getModId() + "-*.toml to change this mod's settings."), width / 2, height / 2, 0xAAAAAA);
    }
    @Override public void onClose() { minecraft.setScreen(parent); }
}
