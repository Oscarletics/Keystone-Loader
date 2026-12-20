package dev.keystone.adapter.v26;

import dev.keystone.api.config.ConfigSpec;
import dev.keystone.loader.config.ConfigFile;
import dev.keystone.loader.config.ConfigRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** In-game editor for a registered {@link dev.keystone.api.config.ModConfig}. */
public final class ConfigScreen extends Screen {
    private final Screen parent;
    private final String modId;
    private final List<Row> rows = new ArrayList<>();
    private String error = "";
    private Button done;

    /** @param parent screen to return to @param modId mod whose config to edit */
    public ConfigScreen(Screen parent, String modId) {
        super(Component.literal(titleFor(modId)));
        this.parent = parent;
        this.modId = modId;
    }

    private static String titleFor(String modId) {
        ConfigRegistry.Entry e = ConfigRegistry.get(modId);
        String name = e == null ? modId : heading(modId);
        return name + " config";
    }

    private static String heading(String modId) {
        for (dev.keystone.loader.discovery.ModDiscovery.Candidate c : dev.keystone.loader.KeystoneLoader.mods())
            if (c.manifest().id().equals(modId)) return c.manifest().name();
        return modId;
    }

    boolean editable() {
        ConfigRegistry.Entry e = ConfigRegistry.get(modId);
        if (e == null) return false;
        if (!e.spec.isSynced() || !e.file.syncedFromServer()) return true;
        Minecraft mc = Minecraft.getInstance();
        if (mc.getSingleplayerServer() != null) return true;
        return mc.player != null && mc.player.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER);
    }

    @Override
    protected void init() {
        rows.clear();
        ConfigRegistry.Entry e = ConfigRegistry.get(modId);
        if (e == null) {
            addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose()).bounds(width / 2 - 100, height - 28, 200, 20).build());
            return;
        }
        boolean can = editable();
        int y = 40;
        for (ConfigSpec.Key<?> key : e.spec.keys()) {
            Row row = new Row(key, String.valueOf(effective(e.file, key)));
            rows.add(row);
            if (key.type() == Boolean.class) {
                row.toggle = addRenderableWidget(Button.builder(Component.literal(label(row.value)), b -> {
                    row.value = Boolean.parseBoolean(row.value) ? "false" : "true";
                    b.setMessage(Component.literal(label(row.value)));
                    error = "";
                }).bounds(width / 2 + 20, y, 80, 20).build());
                row.toggle.active = can;
            } else {
                row.box = new EditBox(font, width / 2 + 20, y, 120, 20, Component.literal(key.path()));
                row.box.setMaxLength(key.type() == Integer.class ? 11 : 256);
                row.box.setValue(row.value);
                row.box.setEditable(can);
                row.box.setResponder(s -> { row.value = s; error = validate(); if (done != null) done.active = error.isEmpty() && can; });
                addRenderableWidget(row.box);
            }
            y += 24;
        }
        int by = height - 28;
        addRenderableWidget(Button.builder(Component.literal("Reset"), b -> resetDefaults()).bounds(width / 2 - 154, by, 70, 20).build()).active = can;
        done = addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> applyAndClose()).bounds(width / 2 - 80, by, 80, 20).build());
        done.active = can;
        addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, b -> onClose()).bounds(width / 2 + 4, by, 80, 20).build());
        if (!can) error = e.spec.isSynced() ? "Server config (read only — operators can edit)." : "";
    }

    private static String label(String bool) { return Boolean.parseBoolean(bool) ? "On" : "Off"; }

    private static Object effective(ConfigFile file, ConfigSpec.Key<?> key) { return file.get(key); }

    private void resetDefaults() {
        ConfigRegistry.Entry e = ConfigRegistry.get(modId);
        if (e == null) return;
        for (Row row : rows) {
            row.value = String.valueOf(row.key.defaultValue());
            if (row.box != null) row.box.setValue(row.value);
            if (row.toggle != null) row.toggle.setMessage(Component.literal(label(row.value)));
        }
        error = "";
        if (done != null) done.active = editable();
    }

    private String validate() {
        ConfigRegistry.Entry e = ConfigRegistry.get(modId);
        if (e == null) return "Unknown config";
        for (Row row : rows) {
            String formatted = row.key.type() == String.class ? ConfigFile.format(row.value) : row.value;
            if (ConfigFile.parse(row.key, formatted) == null)
                return row.key.path() + ": invalid value" + (row.key.type() == Integer.class ? " (range " + row.key.min() + "–" + row.key.max() + ")" : "");
        }
        return "";
    }

    private void applyAndClose() {
        String err = validate();
        if (!err.isEmpty()) { error = err; return; }
        ConfigRegistry.Entry e = ConfigRegistry.get(modId);
        if (e == null) { onClose(); return; }
        Map<String, String> formatted = new LinkedHashMap<>();
        for (Row row : rows) {
            String f = row.key.type() == String.class ? ConfigFile.format(row.value) : row.value;
            formatted.put(row.key.path(), f);
        }
        Minecraft mc = Minecraft.getInstance();
        boolean local = !e.spec.isSynced() || !e.file.syncedFromServer() || mc.getSingleplayerServer() != null;
        if (local) {
            ConfigRegistry.applyChange(ConfigRegistry.encodeChange(modId, formatted));
        } else {
            ClientNetBridge.send(new KeystonePayload(Net26.CONFIG_CHANGE, ConfigRegistry.encodeChange(modId, formatted)));
        }
        onClose();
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
        g.centeredText(font, Component.literal(titleFor(modId)), width / 2, 14, 0xFFFFFFFF);
        ConfigRegistry.Entry e = ConfigRegistry.get(modId);
        if (e == null) {
            g.centeredText(font, Component.literal("No config registered for " + modId + "."), width / 2, 40, 0xFFFF5555);
            return;
        }
        int y = 44;
        for (Row row : rows) {
            String label = row.key.path().replace('_', ' ');
            g.text(font, Component.literal(label), width / 2 - 160, y + 6, 0xFFE0E0E0);
            y += 24;
        }
        if (!error.isEmpty()) g.centeredText(font, Component.literal(error), width / 2, height - 44, 0xFFFF5555);
    }

    @Override public void onClose() { ClientGui.setScreen(minecraft, parent); }

    private static final class Row {
        final ConfigSpec.Key<?> key;
        String value;
        EditBox box;
        Button toggle;
        Row(ConfigSpec.Key<?> key, String value) { this.key = key; this.value = value; }
    }
}
