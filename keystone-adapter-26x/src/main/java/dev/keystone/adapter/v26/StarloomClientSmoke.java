package dev.keystone.adapter.v26;

import dev.keystone.loader.KeystoneLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;

/**
 * Starloom client showcase: builds a small workshop, takes four screenshots (loom renderer, close-up, ore with the
 * HUD, mite name tag), then checks every rendering hook ran in both the Java and the Python mod.
 */
final class StarloomClientSmoke {
    private StarloomClientSmoke() {}

    /** Ticks this phase needs after the stage 6 phase ends. */
    static final int TICKS = 210;

    static boolean present() { return ClientSmoke.hasModPublic("starloom") || ClientSmoke.hasModPublic("starloompy"); }

    private static void cmd(Minecraft mc, String c) { KeystoneLoader.log("CLIENT-SMOKE /" + c); ClientSmoke.runWorldCommandPublic(mc, c); }

    /** The HUD flag moved between 26.1 (Options.hideGui) and 26.3 (Gui.hud), so go through reflection. */
    private static void hideGui(Minecraft mc, boolean hide) {
        try {
            mc.options.getClass().getField("hideGui").setBoolean(mc.options, hide);
        } catch (ReflectiveOperationException noField) {
            try {
                Object hud = mc.gui.getClass().getField("hud").get(mc.gui);
                boolean hidden = (Boolean) hud.getClass().getMethod("isHidden").invoke(hud);
                if (hidden != hide) hud.getClass().getMethod("toggle").invoke(hud);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }
    }

    private static void shot(Minecraft mc, String label) {
        ClientGui.grab(mc);
        KeystoneLoader.log("CLIENT-SMOKE screenshot taken (starloom: " + label + ")");
    }

    static void tick(Minecraft mc, int rel) {
        if (rel == 1) {
            ClientGui.setScreen(mc, null);
            String[] cmds = {"time set noon", "effect give @s minecraft:night_vision 200 0 true", "clear @s",
                    "fill -7 -60 -3 9 -54 12 minecraft:air", "fill -7 -61 -3 9 -61 12 minecraft:polished_deepslate", "fill -7 -60 11 9 -54 11 minecraft:deepslate_bricks",
                    "fill -7 -60 -3 -7 -54 12 minecraft:deepslate_bricks", "fill 9 -60 -3 9 -54 12 minecraft:deepslate_bricks", "fill -7 -53 -3 9 -53 12 minecraft:polished_deepslate"};
            for (String c : cmds) cmd(mc, c);
            if (ClientSmoke.hasModPublic("starloom")) for (String c : new String[]{"setblock 0 -60 5 starloom:star_loom[lit=true]", "setblock -2 -60 5 starloom:star_glass",
                    "setblock -1 -60 8 starloom:star_ore", "setblock 0 -60 8 starloom:star_ore", "setblock -2 -60 8 starloom:star_ore", "setblock -1 -59 8 starloom:star_ore",
                    "summon starloom:star_mite -1.5 -60 2.5 {NoAI:1b}", "starloom tour"}) cmd(mc, c);
            if (ClientSmoke.hasModPublic("starloompy")) for (String c : new String[]{"setblock 3 -60 5 starloompy:star_loom[lit=true]", "setblock 5 -60 5 starloompy:star_glass",
                    "setblock 3 -60 8 starloompy:star_ore", "setblock 4 -60 8 starloompy:star_ore", "setblock 5 -60 8 starloompy:star_ore", "setblock 4 -59 8 starloompy:star_ore",
                    "summon starloompy:star_mite 3.5 -60 2.5 {NoAI:1b}", "pystarloo tour"}) cmd(mc, c);
            cmd(mc, "tp @s 1.5 -60 -1.5 0 8");
        }
        if (rel == 37) hideGui(mc, true);
        if (rel == 40) shot(mc, "workshop: both looms, glass, ore and mites");
        if (rel == 42) cmd(mc, "tp @s 0.5 -60 2.2 0 -14");
        if (rel == 69) hideGui(mc, true);
        if (rel == 72) shot(mc, "close-up: the loom's floating shard and label");
        if (rel == 74) cmd(mc, "tp @s -0.5 -60 4.5 0 6");
        if (rel == 101) hideGui(mc, false);
        if (rel == 104) shot(mc, "ore, held enchanted needle and the HUD");
        if (rel == 106) cmd(mc, "tp @s -1.5 -59.6 0.4 0 14");
        if (rel == 123) hideGui(mc, true);
        if (rel == 126) shot(mc, "star mite name tag");
        if (rel == 128) hideGui(mc, false);
        // Rendering hooks can be late (chunk still loading, slow frames): poll from tick 140 and only give up at 200.
        if (rel >= 140 && !renderChecked) {
            renderChecked = renderHooksSeen() || rel >= 200;
            if (renderChecked) check(mc);
        }
    }

    private static int stat(String field) {
        try { return ((java.util.concurrent.atomic.AtomicInteger) Class.forName("com.example.starloom.StarloomStats", true, StarloomClientSmoke.class.getClassLoader()).getField(field).get(null)).get(); }
        catch (ReflectiveOperationException e) { return -1; }
    }

    private static boolean renderChecked;

    /** @return whether every Starloom rendering hook (Java and Python) has run at least once */
    private static boolean renderHooksSeen() {
        if (ClientSmoke.hasModPublic("starloom")) {
            for (String f : new String[]{"BER_FRAMES", "ENTITY_HOOK_FRAMES", "PROPERTY_CALLS", "TINT_CALLS", "BLOCK_TINT_CALLS"}) if (stat(f) <= 0) return false;
        }
        if (ClientSmoke.hasModPublic("starloompy")) {
            String raw;
            try { raw = dev.keystone.loader.python.PythonSupport.host(StarloomClientSmoke.class.getClassLoader()).eval("repr(__import__('starloompy.client').client.render_stats)"); }
            catch (Exception e) { return false; }
            if (!raw.contains("'ber'") || raw.matches(".*': 0[,}].*")) return false;
        }
        return true;
    }

    private static void check(Minecraft mc) {
        if (ClientSmoke.hasModPublic("starloom")) {
            int ber = stat("BER_FRAMES"), ent = stat("ENTITY_HOOK_FRAMES"), prop = stat("PROPERTY_CALLS"), tint = stat("TINT_CALLS"), btint = stat("BLOCK_TINT_CALLS");
            ClientSmoke.checkPublic("star_loom block entity renderer ran (BER_FRAMES=" + ber + ")", ber > 0);
            ClientSmoke.checkPublic("star_mite entity render hook ran (ENTITY_HOOK_FRAMES=" + ent + ")", ent > 0);
            ClientSmoke.checkPublic("star_needle item property read (PROPERTY_CALLS=" + prop + ")", prop > 0);
            ClientSmoke.checkPublic("star_circlet item tint read (TINT_CALLS=" + tint + ")", tint > 0);
            ClientSmoke.checkPublic("star_ore block tint read (BLOCK_TINT_CALLS=" + btint + ")", btint > 0);
            lang("starloom");
            models("starloom");
        }
        if (ClientSmoke.hasModPublic("starloompy")) {
            String raw;
            try {
                raw = dev.keystone.loader.python.PythonSupport.host(StarloomClientSmoke.class.getClassLoader()).eval("repr(__import__('starloompy.client').client.render_stats)");
            } catch (Exception e) { raw = e.toString(); }
            ClientSmoke.checkPublic("Starloom (Python) render hooks ran: " + raw, raw.contains("'ber'") && !raw.matches(".*': 0[,}].*"));
            lang("starloompy");
            models("starloompy");
        }
    }

    private static void lang(String n) {
        ClientSmoke.checkPublic("lang enchantment." + n + ".star_edge = '" + I18n.get("enchantment." + n + ".star_edge") + "'", I18n.get("enchantment." + n + ".star_edge").equals("Star Edge"));
        ClientSmoke.checkPublic("lang block." + n + ".star_ore = '" + I18n.get("block." + n + ".star_ore") + "'", I18n.get("block." + n + ".star_ore").equals("Star Ore"));
    }

    private static void models(String n) {
        Minecraft mc = Minecraft.getInstance();
        for (String m : new String[]{n + ":star_ore", n + ":star_needle", n + ":star_circlet"})
            ClientSmoke.checkPublic("item model " + m + " is not the missing model", !(mc.getModelManager().getItemModel(net.minecraft.resources.Identifier.parse(m)) instanceof net.minecraft.client.renderer.item.MissingItemModel));
    }
}
