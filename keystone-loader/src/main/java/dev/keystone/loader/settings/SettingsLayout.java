package dev.keystone.loader.settings;

import java.util.ArrayList;
import java.util.List;

/**
 * Layout of the in-game Keystone Settings screen, computed from the scaled GUI size so all three version adapters
 * place the same widgets the same way.
 * <p>
 * The screen has three tabs (Privacy &amp; Diagnostics, Compatibility Cache, Mods &amp; Info) in a row under the title,
 * the selected tab's content below them, and Done at the bottom. At Minecraft's smallest scaled size (320x240) all
 * three sections cannot be shown at once without overlap, so tabs keep every section readable at every GUI scale.
 * Text blocks reserve a fixed number of lines ({@link Block#maxLines}); screens clip longer text to that and show
 * the full text in a tooltip on hover.
 */
public final class SettingsLayout {
    private SettingsLayout() {}

    /** Button height. */ public static final int BTN_H = 20;
    /** Height of one text line. */ public static final int LINE = 10;
    /** Number of tabs. */ public static final int TABS = 3;
    /** Tab titles. */ public static final String[] TAB_TITLES = {"Privacy & Diagnostics", "Compatibility Cache", "Mods & Info"};
    /** Top of the tab row. */ public static final int TAB_Y = 24;
    /** Top of the content area. */ public static final int TOP = 52;

    /** A rectangle in scaled GUI pixels. */
    public static final class Rect {
        /** Left. */ public final int x;
        /** Top. */ public final int y;
        /** Width. */ public final int w;
        /** Height. */ public final int h;
        /** @param x left @param y top @param w width @param h height */
        public Rect(int x, int y, int w, int h) { this.x = x; this.y = y; this.w = w; this.h = h; }
        /** @return right edge (exclusive) */ public int right() { return x + w; }
        /** @return bottom edge (exclusive) */ public int bottom() { return y + h; }
        /** @param px x @param py y @return true if the point is inside */
        public boolean contains(double px, double py) { return px >= x && px < right() && py >= y && py < bottom(); }
        /** @param o other rectangle @return true if the rectangles share any pixel */
        public boolean intersects(Rect o) { return x < o.right() && o.x < right() && y < o.bottom() && o.y < bottom(); }
        @Override public String toString() { return "[" + x + "," + y + " " + w + "x" + h + "]"; }
    }

    /** A text area. */
    public static final class Block {
        /** Area. */ public final Rect rect;
        /** Lines reserved. */ public final int maxLines;
        Block(Rect rect, int maxLines) { this.rect = rect; this.maxLines = maxLines; }
    }

    /** Layout of one tab. */
    public static final class Layout {
        /** Tab index. */ public final int tab;
        /** Screen width. */ public final int width;
        /** Screen height. */ public final int height;
        /** Title y (centred). */ public final int titleY = 9;
        /** Tab buttons. */ public final Rect[] tabs;
        /** Action buttons of this tab (not including tabs and Done). */ public final List<Rect> buttons = new ArrayList<Rect>();
        /** Text blocks of this tab. */ public final List<Block> blocks = new ArrayList<Block>();
        /** Done button. */ public final Rect done;

        // Privacy & Diagnostics
        /** Python support toggle (tab 0). */ public Rect pythonToggle;
        /** Python support note (tab 0). */ public Block pythonNote;
        /** Crash reports toggle (tab 0). */ public Rect crashToggle;
        /** Export crash report button (tab 0). */ public Rect exportButton;
        /** Crash reports state (tab 0). */ public Block crashInfo;
        /** Result of the last privacy action (tab 0). */ public Block privacyStatus;
        /** Privacy note (tab 0). */ public Block privacyNote;
        // Compatibility Cache
        /** Explanation (tab 1). */ public Block cacheNote;
        /** Cache stats (tab 1). */ public Block cacheStats;
        /** Clear button (tab 1). */ public Rect clearButton;
        /** Result of the last clear (tab 1). */ public Block cacheStatus;
        // Mods & Info
        /** Info lines (tab 2). */ public Block info;

        Layout(int tab, int width, int height, Rect[] tabs, Rect done) { this.tab = tab; this.width = width; this.height = height; this.tabs = tabs; this.done = done; }

        /** @return every widget rectangle: tabs, this tab's buttons and Done */
        public List<Rect> widgets() {
            List<Rect> r = new ArrayList<Rect>();
            for (Rect t : tabs) r.add(t);
            r.addAll(buttons);
            r.add(done);
            return r;
        }

        /** @return true if everything is inside the screen and nothing overlaps */
        public boolean fits() {
            List<Rect> all = widgets();
            for (Block b : blocks) all.add(b.rect);
            for (Rect r : all) {
                if (r.w <= 0 || r.h <= 0 || r.x < 0 || r.y < 0 || r.right() > width || r.bottom() > height) return false;
            }
            for (int i = 0; i < all.size(); i++) for (int j = i + 1; j < all.size(); j++) if (all.get(i).intersects(all.get(j))) return false;
            return true;
        }
    }

    /** @param width scaled width @param height scaled height @return the tab buttons */
    public static Rect[] tabButtons(int width, int height) {
        int margin = 6, gap = 4;
        int total = Math.min(width - 2 * margin, 3 * 150 + 2 * gap);
        int bw = (total - 2 * gap) / 3;
        int left = (width - (3 * bw + 2 * gap)) / 2;
        Rect[] t = new Rect[TABS];
        for (int i = 0; i < TABS; i++) t[i] = new Rect(left + i * (bw + gap), TAB_Y, bw, BTN_H);
        return t;
    }

    /**
     * @param width scaled GUI width
     * @param height scaled GUI height
     * @param tab selected tab (0..2)
     * @return the layout of that tab
     */
    public static Layout compute(int width, int height, int tab) {
        Rect[] tabs = tabButtons(width, height);
        Rect done = new Rect(width / 2 - 100, height - 26, 200, BTN_H);
        Layout l = new Layout(tab, width, height, tabs, done);
        int margin = 10;
        int colW = Math.min(width - 2 * margin, 420);
        int left = (width - colW) / 2;
        int contentBottom = height - 30;
        int avail = contentBottom - TOP;
        boolean roomy = avail >= 150;
        int y = TOP + (roomy ? 6 : 0);
        int g = roomy ? 6 : 3;

        if (tab == 0) {
            // Three buttons plus two notes have to fit the 320x240 minimum, so this tab stays tight
            // (no extra top padding). The restart sentence lives in pythonNote, always on screen.
            int y0 = TOP;
            int g0 = 3;
            int bw = Math.min(200, colW);
            l.pythonToggle = new Rect(left, y0, bw, BTN_H); l.buttons.add(l.pythonToggle); y0 += BTN_H + 2;
            l.crashToggle = new Rect(left, y0, bw, BTN_H); l.buttons.add(l.crashToggle); y0 += BTN_H + 2;
            l.exportButton = new Rect(left, y0, bw, BTN_H); l.buttons.add(l.exportButton); y0 += BTN_H + g0 + 1;
            l.pythonNote = add(l, left, y0, colW, 2); y0 += 2 * LINE + g0;
            l.crashInfo = add(l, left, y0, colW, 2); y0 += 2 * LINE + g0;
            int noteLines = 2;
            int statusLines = Math.max(2, Math.min(4, (contentBottom - y0 - g0 - noteLines * LINE) / LINE));
            l.privacyStatus = add(l, left, y0, colW, statusLines); y0 += statusLines * LINE + g0;
            l.privacyNote = add(l, left, y0, colW, noteLines);
        } else if (tab == 1) {
            l.cacheNote = add(l, left, y, colW, 3); y += 3 * LINE + g;
            l.cacheStats = add(l, left, y, colW, 3); y += 3 * LINE + g + 1;
            l.clearButton = new Rect(left, y, Math.min(200, colW), BTN_H); l.buttons.add(l.clearButton); y += BTN_H + g + 1;
            int statusLines = Math.max(2, Math.min(4, (contentBottom - y) / LINE));
            l.cacheStatus = add(l, left, y, colW, statusLines);
        } else {
            int lines = Math.max(1, avail / LINE);
            l.info = add(l, left, TOP + (roomy ? 4 : 0), colW, lines);
        }
        return l;
    }

    private static Block add(Layout l, int x, int y, int w, int lines) {
        Block b = new Block(new Rect(x, y, w, lines * LINE), lines);
        l.blocks.add(b);
        return b;
    }
}
