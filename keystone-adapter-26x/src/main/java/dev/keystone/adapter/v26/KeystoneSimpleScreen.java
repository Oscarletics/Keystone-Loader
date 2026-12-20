package dev.keystone.adapter.v26;

import dev.keystone.api.gui.ScreenContext;
import dev.keystone.api.gui.SimpleScreen;
import dev.keystone.api.text.Text;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Wraps a Keystone {@link SimpleScreen} on 26.x (extractor-based rendering). */
public final class KeystoneSimpleScreen extends Screen {
    private final SimpleScreen api;
    private int mx = -1, my = -1;

    public KeystoneSimpleScreen(SimpleScreen api) {
        super(Wrappers.text(api.title()));
        this.api = api;
    }

    @Override
    protected void init() {
        api.init(ctx(-1, -1, null));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
        super.extractRenderState(g, mouseX, mouseY, partial);
        this.mx = mouseX;
        this.my = mouseY;
        api.render(ctx(mouseX, mouseY, g));
    }

    public void extractRenderState(GuiGraphicsExtractor g) {
        ClientGui.superExtractRenderState(java.lang.invoke.MethodHandles.lookup(), this, g);
        int mouseX = ClientGui.mouseX(g), mouseY = ClientGui.mouseY(g);
        this.mx = mouseX;
        this.my = mouseY;
        api.render(ctx(mouseX, mouseY, g));
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubled) {
        if (api.mouseClicked(ctx((int) e.x(), (int) e.y(), null), (int) e.x(), (int) e.y(), e.button())) return true;
        return super.mouseClicked(e, doubled);
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        if (api.keyPressed(ctx(-1, -1, null), e.key(), e.keycode(), e.modifiers())) return true;
        return super.keyPressed(e);
    }

    private ScreenContext ctx(int mouseX, int mouseY, GuiGraphicsExtractor g) {
        return new ScreenContext() {
            @Override public int width() { return KeystoneSimpleScreen.this.width; }
            @Override public int height() { return KeystoneSimpleScreen.this.height; }
            @Override public int mouseX() { return mouseX; }
            @Override public int mouseY() { return mouseY; }
            @Override public void fill(int x1, int y1, int x2, int y2, int argb) { if (g != null) g.fill(x1, y1, x2, y2, argb); }
            @Override public void text(int x, int y, Text text) { text(x, y, text, 0xFFFFFFFF); }
            @Override public void text(int x, int y, Text text, int argb) {
                if (g != null) g.text(font, Wrappers.text(text), x, y, argb);
            }
            @Override public void centeredText(int x, int y, Text text) { centeredText(x, y, text, 0xFFFFFFFF); }
            @Override public void centeredText(int x, int y, Text text, int argb) {
                if (g != null) g.centeredText(font, Wrappers.text(text), x, y, argb);
            }
            @Override public void close() { ClientGui.setScreen(minecraft, null); }
        };
    }
}
