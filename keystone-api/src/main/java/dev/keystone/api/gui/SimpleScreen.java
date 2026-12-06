package dev.keystone.api.gui;

import dev.keystone.api.text.Text;

/** A custom, texture-less screen with no container slots. */
public interface SimpleScreen {
    /**
     * @return the screen title
     */
    Text title();
    /**
     * Called once when the screen is opened.
     * @param ctx drawing surface
     */
    default void init(ScreenContext ctx) {}
    /**
     * @param ctx drawing surface
     */
    void render(ScreenContext ctx);
    /**
     * @param ctx drawing surface
     * @param x mouse x
     * @param y mouse y
     * @param button mouse button
     * @return whether the click was handled
     */
    default boolean mouseClicked(ScreenContext ctx, int x, int y, int button) { return false; }
    /**
     * @param ctx drawing surface
     * @param key key code
     * @param scancode scancode
     * @param modifiers modifier bits
     * @return whether the key was handled
     */
    default boolean keyPressed(ScreenContext ctx, int key, int scancode, int modifiers) { return false; }

    /**
     * A small centred panel with a title and lines of text. A click closes the screen.
     * @param title title
     * @param lines body lines
     * @return a screen
     */
    static SimpleScreen panel(Text title, Text... lines) {
        Text[] body = lines == null ? new Text[0] : lines;
        return new SimpleScreen() {
            @Override public Text title() { return title; }
            @Override public void render(ScreenContext ctx) {
                int w = 240, h = 48 + body.length * 12;
                int x = (ctx.width() - w) / 2, y = (ctx.height() - h) / 2;
                ctx.fill(x, y, x + w, y + h, 0xE0101018);
                ctx.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xE0303038);
                ctx.centeredText(ctx.width() / 2, y + 10, title, 0xFFFFFF55);
                int ly = y + 28;
                for (Text line : body) {
                    ctx.text(x + 12, ly, line, 0xFFE0E0E0);
                    ly += 12;
                }
            }
            @Override public boolean mouseClicked(ScreenContext ctx, int x, int y, int button) {
                ctx.close();
                return true;
            }
        };
    }
}
