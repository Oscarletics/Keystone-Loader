package dev.keystone.api.text;

/** RGB text colour. */
public final class Color {
    /** */ public static final Color WHITE = rgb(0xFFFFFF);
    /** */ public static final Color GOLD = rgb(0xFFAA00);
    /** */ public static final Color RED = rgb(0xFF5555);
    /** */ public static final Color GREEN = rgb(0x55FF55);
    private final int rgb;
    private Color(int rgb) { this.rgb = rgb & 0xFFFFFF; }
    /**
     * @param rgb 0xRRGGBB (pre-1.16 adapters snap to the nearest legacy colour)
     * @return colour
     */
    public static Color rgb(int rgb) { return new Color(rgb); }
    /**
     * @return 0xRRGGBB
     */ public int rgb() { return rgb; }
    @Override public boolean equals(Object o) { return o instanceof Color && ((Color) o).rgb == rgb; }
    @Override public int hashCode() { return rgb; }
}
