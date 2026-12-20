package dev.keystone.adapter.v1201;

import dev.keystone.loader.KeystoneLoader;
import dev.keystone.loader.discovery.ModDiscovery;
import dev.keystone.manifest.ModManifest;
import dev.keystone.loader.compat.CompatSupport;
import dev.keystone.loader.compat.ConvertedMod;
import net.minecraft.SharedConstants;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

/** The in-game mod list: Keystone, every loaded mod, and any that failed. */
public final class ModsScreen extends Screen {
    record Entry(String id, String name, String version, String description, List<String> authors, String license, ResourceLocation icon, String problem, String compat) {}

    private static final int LIST_W = 150, ROW = 22, TOP = 34;
    private final Screen parent;
    private final List<Entry> entries = new ArrayList<>();
    private int selected, page;
    private String crashStatus;

    /** @param parent screen to return to */
    public ModsScreen(Screen parent) {
        super(Component.literal("Mods"));
        this.parent = parent;
        entries.add(new Entry("keystone", "Keystone", KeystoneLoader.VERSION,
                "The Keystone mod loader. Minecraft " + SharedConstants.getCurrentVersion().getName() + ", Keystone API " + KeystoneLoader.API_VERSION
                        + ". Mods written against the Keystone API run on every supported game version.",
                List.of("Oscar (Oscarletics)", "Grok Bot"), "LGPL-3.0", null, null, compatSummary()));
        for (ModDiscovery.Candidate c : KeystoneLoader.mods()) {
            ModManifest m = c.manifest();
            String problem = null;
            for (KeystoneLoader.Failure f : KeystoneLoader.failures()) if (f.modId().equals(m.id())) problem = f.reason();
            ConvertedMod cm = converted(m.id());
            entries.add(new Entry(m.id(), m.name(), m.version(), m.description(), m.authors(), m.license(), icon(m), problem, cm == null ? null : compatLine(cm)));
        }
        for (KeystoneLoader.Failure f : KeystoneLoader.failures())
            if (f.modId().isEmpty()) entries.add(new Entry("", "Not loaded", "", f.reason(), List.of(), null, null, f.reason(), null));
        for (ConvertedMod cm : CompatSupport.all())
            if (cm.status == ConvertedMod.Status.BLOCKED)
                entries.add(new Entry(cm.id == null ? "" : cm.id, cm.name == null ? cm.source.getName() : cm.name, cm.version == null ? "" : cm.version, null, List.of(), null, null,
                        "not loaded: " + cm.reason, compatLine(cm)));
        if (entries.size() > 1) selected = 1;
    }

    /** @param modId mod to show */
    public void select(String modId) { for (int i = 0; i < entries.size(); i++) if (entries.get(i).id().equals(modId)) selected = i; }

    private static ConvertedMod converted(String id) {
        for (ConvertedMod cm : CompatSupport.all()) if (id.equals(cm.id)) return cm;
        return null;
    }

    private static String compatLine(ConvertedMod cm) {
        String loader = cm.loader.equals("neoforge") ? "NeoForge" : cm.loader.equals("forge") ? "Forge" : cm.loader.equals("fabric") ? "Fabric" : cm.loader;
        int w = cm.warnings.size() + cm.unmappable.size();
        String st = switch (cm.status) { case CONVERTED -> "works (converted cleanly)"; case WARNINGS -> "partial (" + w + " warning(s), see logs/keystone-compat.txt)"; case SKIPPED -> "skipped on this side"; default -> "not supported"; };
        return "Compatibility: " + loader + " mod" + (cm.builtFor.isEmpty() ? "" : " built for " + cm.builtFor) + ", " + st + (cm.library ? ", bundled in another jar" : "");
    }

    private static String compatSummary() {
        int ok = 0, warn = 0, bad = 0;
        for (ConvertedMod cm : CompatSupport.all()) switch (cm.status) { case CONVERTED -> ok++; case WARNINGS -> warn++; default -> bad++; }
        return ok + warn + bad == 0 ? null : "Compatibility report: " + (ok + warn + bad) + " Fabric/NeoForge/Forge mod(s) converted - " + ok + " clean, " + warn + " with warnings, " + bad + " not loaded. Full details: logs/keystone-compat.txt";
    }

    private static ResourceLocation icon(ModManifest m) {
        String prefix = "assets/" + m.id() + "/";
        if (m.icon() == null || !m.icon().startsWith(prefix)) return null;
        return new ResourceLocation(m.id(), m.icon().substring(prefix.length()));
    }

    private int perPage() { return Math.max(1, (height - TOP - 40) / ROW); }

    @Override
    protected void init() {
        int per = perPage(), from = page * per;
        for (int i = from; i < Math.min(entries.size(), from + per); i++) {
            final int idx = i;
            Entry e = entries.get(i);
            String label = (e.problem() != null ? "\u00a7c" : "") + e.name();
            addRenderableWidget(Button.builder(Component.literal(label), b -> { selected = idx; rebuildWidgets(); })
                    .bounds(10, TOP + (i - from) * ROW, LIST_W, 20).build()).active = idx != selected;
        }
        if (entries.size() > per) {
            addRenderableWidget(Button.builder(Component.literal("<"), b -> { page--; rebuildWidgets(); }).bounds(10, height - 52, 20, 20).build()).active = page > 0;
            addRenderableWidget(Button.builder(Component.literal(">"), b -> { page++; rebuildWidgets(); }).bounds(LIST_W - 10, height - 52, 20, 20).build()).active = (page + 1) * per < entries.size();
        }
        if (entries.get(selected).id().equals("keystone")) {
            // Local crash reports (opt-in, local only): toggle and export the latest report.
            addRenderableWidget(Button.builder(Component.literal(dev.keystone.loader.crash.LocalCrashReports.toggleLabel()), b -> {
                crashStatus = dev.keystone.loader.crash.LocalCrashReports.toggle().message; rebuildWidgets();
            }).bounds(LIST_W + 24, height - 52, 170, 20).build());
            addRenderableWidget(Button.builder(Component.literal("Export crash report"), b -> {
                crashStatus = dev.keystone.loader.crash.LocalCrashReports.exportLatest().message;
            }).bounds(LIST_W + 198, height - 52, 140, 20).build());
        }
        boolean hasConfig = dev.keystone.loader.config.ConfigRegistry.get(entries.get(selected).id()) != null;
        if (hasConfig) {
            addRenderableWidget(Button.builder(Component.literal("Config"), b -> minecraft.setScreen(new ConfigScreen(this, entries.get(selected).id())))
                    .bounds(width / 2 - 100, height - 28, 98, 20).build());
            addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose()).bounds(width / 2 + 2, height - 28, 98, 20).build());
        } else {
            addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose()).bounds(width / 2 - 100, height - 28, 200, 20).build());
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderBackground(g); // 1.20.1: Screen.render does not draw it
        super.render(g, mouseX, mouseY, partial);
        g.drawCenteredString(font, Component.literal("Mods (" + (entries.size() - 1) + ")"), width / 2, 14, 0xFFFFFFFF);
        Entry e = entries.get(selected);
        int x = LIST_W + 24, y = TOP;
        if (e.icon() != null) g.blit(e.icon(), x, y, 0f, 0f, 32, 32, 32, 32);
        else {
            g.fill(x, y, x + 32, y + 32, e.id().equals("keystone") ? 0xFF3D6FB6 : 0xFF555555);
            g.drawCenteredString(font, e.name().isEmpty() ? "?" : e.name().substring(0, 1), x + 16, y + 12, 0xFFFFFFFF);
        }
        g.drawString(font, Component.literal(e.name()), x + 40, y + 4, 0xFFFFFFFF);
        g.drawString(font, Component.literal((e.version().isEmpty() ? "" : "v" + e.version() + "  ") + (e.id().isEmpty() ? "" : "(" + e.id() + ")")), x + 40, y + 18, 0xFFA0A0A0);
        y += 44;
        int w = width - x - 12;
        if (e.problem() != null) y += wrap(g, Component.literal("Problem: " + e.problem()), x, y, w, 0xFFFF5555) + 6;
        if (e.compat() != null) y += wrap(g, Component.literal(e.compat()), x, y, w, e.problem() != null ? 0xFFFFAA55 : 0xFF77DD77) + 6;
        if (e.description() != null) y += wrap(g, Component.literal(e.description()), x, y, w, 0xFFE0E0E0) + 8;
        if (e.id().equals("keystone")) {
            y += wrap(g, Component.literal("Local crash reports: " + (dev.keystone.loader.crash.LocalCrashReports.enabled() ? "on" : "off (default)")
                    + ". When on, Keystone saves a report in keystone/crash-reports/ whenever the game crashes. Reports stay on this computer; nothing is uploaded."), x, y, w, 0xFFA0A0A0) + 6;
            if (crashStatus != null) y += wrap(g, Component.literal(crashStatus), x, y, w, 0xFFFFFF55) + 6;
        }
        if (!e.authors().isEmpty()) { g.drawString(font, Component.literal("Authors: " + String.join(", ", e.authors())), x, y, 0xFFA0A0A0); y += 12; }
        if (e.license() != null) g.drawString(font, Component.literal("License: " + e.license()), x, y, 0xFFA0A0A0);
    }

    @Override public void onClose() { minecraft.setScreen(parent); }

    private int wrap(GuiGraphics g, Component c, int x, int y, int w, int color) {
        g.drawWordWrap(font, c, x, y, w, color);
        return font.split(c, w).size() * font.lineHeight;
    }
}
