package dev.keystone.adapter.v1201;

import dev.keystone.loader.settings.KeystoneSettings;
import dev.keystone.loader.settings.SettingsLayout;
import dev.keystone.loader.settings.SettingsLayout.Block;
import dev.keystone.loader.settings.SettingsLayout.Layout;
import dev.keystone.loader.settings.SettingsLayout.Rect;
import net.minecraft.SharedConstants;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;

/**
 * Keystone Settings (alpha roadmap): Privacy &amp; Diagnostics (local crash reports toggle and export),
 * Compatibility Cache (stats and clear) and Mods &amp; Info. Strictly local; nothing is uploaded.
 * Opened from the "Keystone Settings" button on the Mods screen.
 */
public final class KeystoneSettingsScreen extends Screen {
    private final Screen parent;
    private int tab;
    private String privacyStatus, cacheStatus;
    private boolean privacyOk = true, cacheOk = true;
    private Layout layout;
    private final List<Tip> tips = new ArrayList<>();

    private record Tip(Rect rect, String text) {}

    /** @param parent screen to return to */
    public KeystoneSettingsScreen(Screen parent) {
        super(Component.literal("Keystone Settings"));
        this.parent = parent;
    }

    private String mcVersion() { return SharedConstants.getCurrentVersion().getName(); }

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
            Rect a = layout.crashToggle, e = layout.exportButton;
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
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderBackground(g);
        super.render(g, mouseX, mouseY, partial);
        tips.clear();
        g.drawCenteredString(font, title, width / 2, layout.titleY, 0xFFFFFFFF);
        if (tab == 0) {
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
        for (Tip t : tips) if (t.rect().contains(mouseX, mouseY)) { tooltip(g, t.text(), mouseX, mouseY); break; }
    }

    /** Draws wrapped text clipped to the block; clipped blocks get a hover tooltip with the full text. */
    private void text(GuiGraphics g, Block b, String s, int color) {
        List<String> l = new ArrayList<>();
        l.add(s);
        lines(g, b, l, color);
    }

    private void lines(GuiGraphics g, Block b, List<String> src, int color) {
        List<FormattedCharSequence> all = new ArrayList<>();
        for (String s : src) {
            if (s.isEmpty()) { all.add(FormattedCharSequence.EMPTY); continue; }
            all.addAll(font.split(Component.literal(s), b.rect.w));
        }
        int n = Math.min(all.size(), b.maxLines);
        for (int i = 0; i < n; i++) g.drawString(font, all.get(i), b.rect.x, b.rect.y + i * SettingsLayout.LINE, color);
        if (all.size() > n) {
            // mark the cut and offer the full text on hover
            g.drawString(font, "...", b.rect.right() - font.width("..."), b.rect.y + (n - 1) * SettingsLayout.LINE, color);
            StringBuilder sb = new StringBuilder();
            for (String s : src) { if (sb.length() > 0) sb.append('\n'); sb.append(s); }
            tips.add(new Tip(b.rect, sb.toString()));
        }
    }

    private void tooltip(GuiGraphics g, String s, int mx, int my) {
        List<Component> c = new ArrayList<>();
        for (String part : s.split("\n")) if (!part.isEmpty()) c.add(Component.literal(part));
        g.renderComponentTooltip(font, c, mx, my);
    }

    @Override public void onClose() { minecraft.setScreen(parent); }
}
