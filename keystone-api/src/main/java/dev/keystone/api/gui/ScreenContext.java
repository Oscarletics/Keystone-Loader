package dev.keystone.api.gui;

import dev.keystone.api.text.Text;

/** Drawing and input surface for a {@link SimpleScreen}. */
public interface ScreenContext {
    /**
     * @return GUI width
     */
    int width();
    /**
     * @return GUI height
     */
    int height();
    /**
     * @return mouse x during render or click, or -1
     */
    int mouseX();
    /**
     * @return mouse y during render or click, or -1
     */
    int mouseY();
    /**
     * @param x1 left
     * @param y1 top
     * @param x2 right
     * @param y2 bottom
     * @param argb colour including alpha
     */
    void fill(int x1, int y1, int x2, int y2, int argb);
    /**
     * @param x left
     * @param y top
     * @param text text
     */
    void text(int x, int y, Text text);
    /**
     * @param x left
     * @param y top
     * @param text text
     * @param argb colour including alpha
     */
    void text(int x, int y, Text text, int argb);
    /**
     * @param x centre x
     * @param y top
     * @param text text
     */
    void centeredText(int x, int y, Text text);
    /**
     * @param x centre x
     * @param y top
     * @param text text
     * @param argb colour including alpha
     */
    void centeredText(int x, int y, Text text, int argb);
    /** Closes this screen. */
    void close();
}
