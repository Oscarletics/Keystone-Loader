package dev.keystone.adapter.v26;

import dev.keystone.loader.KeystoneLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Shown once on the title screen when mods failed to load: which mod, why, and where the report is. */
public final class KeystoneErrorScreen extends Screen {
    private final Screen parent;
    private String crashStatus;

    /** @param parent screen to continue to */
    public KeystoneErrorScreen(Screen parent) {
        super(Component.literal("Some mods could not be loaded"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(Component.literal("Export crash report"), b -> {
            crashStatus = dev.keystone.loader.crash.LocalCrashReports.exportLatest().message;
        }).bounds(width / 2 - 80, height - 52, 160, 20).build());
        int y = height - 28;
        addRenderableWidget(Button.builder(Component.literal("Continue without them"), b -> onClose()).bounds(width / 2 - 154, y, 150, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Mods"), b -> ClientGui.setScreen(minecraft, new ModsScreen(this))).bounds(width / 2 + 4, y, 70, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Quit Game"), b -> minecraft.stop()).bounds(width / 2 + 80, y, 74, 20).build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
        super.extractRenderState(g, mouseX, mouseY, partial);
        drawBody(g);
    }

    public void extractRenderState(GuiGraphicsExtractor g) {
        ClientGui.superExtractRenderState(java.lang.invoke.MethodHandles.lookup(), this, g);
        drawBody(g);
    }

    private void drawBody(GuiGraphicsExtractor g) {
        int n = KeystoneLoader.failures().size();
        g.centeredText(font, Component.literal("Keystone: " + n + " problem" + (n == 1 ? "" : "s") + " while loading mods"), width / 2, 16, 0xFFFF5555);
        int x = Math.max(20, width / 2 - 200), w = Math.min(400, width - 40), y = 40;
        for (KeystoneLoader.Failure f : KeystoneLoader.failures()) {
            if (y > height - 92) break;
            g.text(font, Component.literal(f.modName() + (f.modId().isEmpty() ? "" : " (" + f.modId() + ")")), x, y, 0xFFFFFFFF);
            y += 12;
            y += wrap(g, Component.literal(f.reason()), x + 8, y, w - 8, 0xFFE0A0A0) + 8;
        }
        java.io.File r = KeystoneLoader.lastReport();
        if (r != null) g.centeredText(font, Component.literal("Full details: " + r.getPath()), width / 2, height - 90, 0xFFA0A0A0);
        if (crashStatus != null) wrapStatus(g);
    }

    private void wrapStatus(GuiGraphicsExtractor g) {
        int x = Math.max(20, width / 2 - 200), w = Math.min(400, width - 40);
        wrap(g, Component.literal(crashStatus), x, height - 78, w, 0xFFFFFF55);
    }

    @Override public boolean shouldCloseOnEsc() { return false; }
    @Override public void onClose() { ClientGui.setScreen(minecraft, parent); }

    private int wrap(GuiGraphicsExtractor g, Component c, int x, int y, int w, int color) {
        ClientGui.textWithWordWrap(g, font, c, x, y, w, color);
        return font.split(c, w).size() * font.lineHeight;
    }
}
