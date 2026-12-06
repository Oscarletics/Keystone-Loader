package dev.keystone.api.gui;

import dev.keystone.api.text.Text;

/** Drawing surface for a HUD overlay, in scaled GUI coordinates. */
public interface HudContext {
    /**
     * @return GUI width
     */
    int width();
    /**
     * @return GUI height
     */
    int height();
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
}
