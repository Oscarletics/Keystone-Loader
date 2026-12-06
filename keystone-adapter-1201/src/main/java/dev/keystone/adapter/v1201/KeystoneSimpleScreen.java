package dev.keystone.adapter.v1201;

import dev.keystone.api.gui.ScreenContext;
import dev.keystone.api.gui.SimpleScreen;
import dev.keystone.api.text.Text;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Wraps a Keystone {@link SimpleScreen} using {@code GuiGraphics}. */
public final class KeystoneSimpleScreen extends Screen {
    private final SimpleScreen api;

    public KeystoneSimpleScreen(SimpleScreen api) {
        super(Wrappers.text(api.title()));
        this.api = api;
    }

    @Override
    protected void init() {
        api.init(ctx(-1, -1, null));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        api.render(ctx(mouseX, mouseY, g));
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (api.mouseClicked(ctx((int) x, (int) y, null), (int) x, (int) y, button)) return true;
        return super.mouseClicked(x, y, button);
    }

    @Override
    public boolean keyPressed(int key, int scancode, int modifiers) {
        if (api.keyPressed(ctx(-1, -1, null), key, scancode, modifiers)) return true;
        return super.keyPressed(key, scancode, modifiers);
    }

    private ScreenContext ctx(int mouseX, int mouseY, GuiGraphics g) {
        return new ScreenContext() {
            @Override public int width() { return KeystoneSimpleScreen.this.width; }
            @Override public int height() { return KeystoneSimpleScreen.this.height; }
            @Override public int mouseX() { return mouseX; }
            @Override public int mouseY() { return mouseY; }
            @Override public void fill(int x1, int y1, int x2, int y2, int argb) { if (g != null) g.fill(x1, y1, x2, y2, argb); }
            @Override public void text(int x, int y, Text text) { text(x, y, text, 0xFFFFFFFF); }
            @Override public void text(int x, int y, Text text, int argb) {
                if (g != null) g.drawString(font, Wrappers.text(text), x, y, argb);
            }
            @Override public void centeredText(int x, int y, Text text) { centeredText(x, y, text, 0xFFFFFFFF); }
            @Override public void centeredText(int x, int y, Text text, int argb) {
                if (g != null) g.drawCenteredString(font, Wrappers.text(text), x, y, argb);
            }
            @Override public void close() { minecraft.setScreen(null); }
        };
    }
}
