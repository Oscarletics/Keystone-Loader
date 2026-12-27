package dev.keystone.adapter.v26;

import dev.keystone.loader.settings.KeystoneSettings;
import dev.keystone.loader.settings.SettingsLayout;
import dev.keystone.loader.settings.SettingsLayout.Block;
import dev.keystone.loader.settings.SettingsLayout.Layout;
import dev.keystone.loader.settings.SettingsLayout.Rect;
import net.minecraft.SharedConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;

/**
 * Keystone Settings (alpha roadmap): Privacy &amp; Diagnostics (Python support, local crash reports toggle and export),
 * Compatibility Cache (stats and clear) and Mods &amp; Info. Strictly local; nothing is uploaded.
 * Opened from the "Keystone Settings" button on the Mods screen.
 */
public final class KeystoneSettingsScreen extends Screen {
    private final Screen parent;
    private int tab;
    private String privacyStatus, cacheStatus;
    private boolean privacyOk = true, cacheOk = true;
    private Layout layout;
    /** Text that did not fit its block, shown in full at the bottom of the content area while hovered. */
    private final List<Tip> tips = new ArrayList<>();

    private record Tip(Rect rect, List<String> lines) {}

    /** @param parent screen to return to */
    public KeystoneSettingsScreen(Screen parent) {
        super(Component.literal("Keystone Settings"));
        this.parent = parent;
    }

    private String mcVersion() { return SharedConstants.getCurrentVersion().name(); }

    @Override
    protected void init() {
        layout = SettingsLayout.compute(width, height, tab);
        for (int i = 0; i < SettingsLayout.TABS; i++) {
            final int t = i;
            Rect r = layout.tabs[i];
            Button b = addRenderableWidget(Button.builder(Component.literal(SettingsLayout.TAB_TITLES[i]), x -> { tab = t; rebuildWidgets(); })
                    .bounds(r.x, r.y, r.w, r.h).build());
            b.active = t != tab;
        }
        if (tab == 0) {
            Rect py = layout.pythonToggle, a = layout.crashToggle, e = layout.exportButton;
            addRenderableWidget(Button.builder(Component.literal(KeystoneSettings.pythonToggleLabel()), b -> {
                KeystoneSettings.Result r = KeystoneSettings.togglePython();
                privacyStatus = r.message; privacyOk = r.ok; rebuildWidgets();
            }).bounds(py.x, py.y, py.w, py.h).build());
            addRenderableWidget(Button.builder(Component.literal(KeystoneSettings.crashToggleLabel()), b -> {
                KeystoneSettings.Result r = KeystoneSettings.toggleCrashReports();
                privacyStatus = r.message; privacyOk = r.ok; rebuildWidgets();
            }).bounds(a.x, a.y, a.w, a.h).build());
            addRenderableWidget(Button.builder(Component.literal("Export crash report"), b -> {
                KeystoneSettings.Result r = KeystoneSettings.exportCrashReport();
                privacyStatus = r.message; privacyOk = r.ok;
            }).bounds(e.x, e.y, e.w, e.h).build());
        } else if (tab == 1) {
            Rect c = layout.clearButton;
            addRenderableWidget(Button.builder(Component.literal("Clear compatibility cache"), b -> {
                KeystoneSettings.Result r = KeystoneSettings.clearCache();
                cacheStatus = r.message; cacheOk = r.ok;
            }).bounds(c.x, c.y, c.w, c.h).build());
        }
        Rect d = layout.done;
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose()).bounds(d.x, d.y, d.w, d.h).build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
        super.extractRenderState(g, mouseX, mouseY, partial);
        drawBody(g, mouseX, mouseY);
    }

    /** 26.4+ calls the single-argument overload; the mouse position comes from the extractor. */
    public void extractRenderState(GuiGraphicsExtractor g) {
        ClientGui.superExtractRenderState(java.lang.invoke.MethodHandles.lookup(), this, g);
        drawBody(g, ClientGui.mouseX(g), ClientGui.mouseY(g));
    }

    private void drawBody(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        tips.clear();
        g.centeredText(font, title, width / 2, layout.titleY, 0xFFFFFFFF);
        if (tab == 0) {
            text(g, layout.pythonNote, KeystoneSettings.pythonNote(), 0xFFA0A0A0);
            text(g, layout.crashInfo, "Local crash reports: " + KeystoneSettings.crashStatusLine()
                    + ". When on, Keystone saves a report whenever the game crashes.", 0xFFE0E0E0);
            if (privacyStatus != null) text(g, layout.privacyStatus, privacyStatus, privacyOk ? 0xFFFFFF55 : 0xFFFF5555);
            text(g, layout.privacyNote, KeystoneSettings.privacyNote(), 0xFFA0A0A0);
        } else if (tab == 1) {
            text(g, layout.cacheNote, "Converted Fabric/Forge/NeoForge mods are cached so later launches start faster. "
                    + "Clearing is safe: they are converted again on the next launch.", 0xFFA0A0A0);
            text(g, layout.cacheStats, KeystoneSettings.cacheSummary(), 0xFFE0E0E0);
            if (cacheStatus != null) text(g, layout.cacheStatus, cacheStatus, cacheOk ? 0xFFFFFF55 : 0xFFFF5555);
        } else {
            List<String> lines = new ArrayList<>();
            for (String s : KeystoneSettings.infoLines(mcVersion())) { lines.add(s); lines.add(""); }
            if (!lines.isEmpty()) lines.remove(lines.size() - 1);
            lines(g, layout.info, lines, 0xFFE0E0E0);
        }
        for (Tip t : tips) if (t.rect().contains(mouseX, mouseY)) { hoverBox(g, t.lines()); break; }
    }

    /** Draws wrapped text clipped to the block; clipped blocks get a hover box with the full text. */
    private void text(GuiGraphicsExtractor g, Block b, String s, int color) {
        List<String> l = new ArrayList<>();
        l.add(s);
        lines(g, b, l, color);
    }

    private void lines(GuiGraphicsExtractor g, Block b, List<String> src, int color) {
        List<FormattedCharSequence> all = new ArrayList<>();
        for (String s : src) {
            if (s.isEmpty()) { all.add(FormattedCharSequence.EMPTY); continue; }
            all.addAll(font.split(Component.literal(s), b.rect.w));
        }
        int n = Math.min(all.size(), b.maxLines);
        boolean clipped = all.size() > n;
        for (int i = 0; i < n; i++) {
            FormattedCharSequence line = all.get(i);
            if (clipped && i == n - 1) line = ellipsis(g, line, b, b.rect.y + i * SettingsLayout.LINE, color);
            g.text(font, line, b.rect.x, b.rect.y + i * SettingsLayout.LINE, color);
        }
        if (clipped) {
            List<String> full = new ArrayList<>();
            for (String s : src) if (!s.isEmpty()) for (FormattedCharSequence f : font.split(Component.literal(s), Math.min(width - 24, 400))) full.add(seqToString(f));
            tips.add(new Tip(b.rect, full));
        }
    }

    /** Marks a clipped block: "..." after the end of the last visible line (not on top of its last character). */
    private FormattedCharSequence ellipsis(GuiGraphicsExtractor g, FormattedCharSequence last, Block b, int y, int color) {
        int gap = 3, dots = font.width("...");
        String s = seqToString(last);
        while (!s.isEmpty() && font.width(s) + gap + dots > b.rect.w) s = s.substring(0, s.offsetByCodePoints(s.length(), -1));
        s = s.stripTrailing();
        g.text(font, "...", b.rect.x + font.width(s) + gap, y, color);
        return Component.literal(s).getVisualOrderText();
    }

    private static String seqToString(FormattedCharSequence f) {
        StringBuilder sb = new StringBuilder();
        f.accept((index, style, cp) -> { sb.appendCodePoint(cp); return true; });
        return sb.toString();
    }

    /** Full text of a clipped block, in a box just above the Done button. */
    private void hoverBox(GuiGraphicsExtractor g, List<String> lines) {
        int w = 0;
        for (String s : lines) w = Math.max(w, font.width(s));
        w = Math.min(w, width - 16) + 8;
        int h = lines.size() * SettingsLayout.LINE + 6;
        int x = (width - w) / 2, y = layout.done.y - 4 - h;
        g.fill(x, y, x + w, y + h, 0xF0100010);
        g.fill(x, y, x + w, y + 1, 0xFF5000FF);
        g.fill(x, y + h - 1, x + w, y + h, 0xFF28007F);
        for (int i = 0; i < lines.size(); i++) g.text(font, lines.get(i), x + 4, y + 3 + i * SettingsLayout.LINE, 0xFFFFFFFF);
    }

    @Override public void onClose() { ClientGui.setScreen(minecraft, parent); }
}
