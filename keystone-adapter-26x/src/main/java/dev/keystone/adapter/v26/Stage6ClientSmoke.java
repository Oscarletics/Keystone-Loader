package dev.keystone.adapter.v26;

import dev.keystone.loader.KeystoneLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;

/** Client smoke checks for stage 6 rendering hooks (block entity, entity, item property, item tint, block tint). */
final class Stage6ClientSmoke {
    private Stage6ClientSmoke() {}

    static void setUp(Minecraft mc) {
        ClientGui.setScreen(mc, null);
        // A lit open room so the screenshot shows the rendering (the smoke world may be a normal world, deep underground at y -60).
        String[] cmds = {"time set noon", "fill -5 -60 -2 5 -55 9 minecraft:air", "fill -5 -61 -2 5 -61 9 minecraft:smooth_stone",
                "effect give @s minecraft:night_vision 120 0 true", "tp @s 0.5 -60 0.5 0 30", "setblock 0 -60 3 glowberries:glow_jar", "setblock 1 -60 3 glowberries:glow_ore",
                "setblock -1 -60 3 glowberries:glow_ore", "setblock 1 -59 4 glowberries:glow_ore", "summon glowberries:glow_mite 0.5 -60 5 {NoAI:1b}", "glow",
                "item replace entity @s hotbar.5 with glowberries:glow_cap", "item replace entity @s hotbar.4 with glowberries:glow_blade"};
        for (String c : cmds) { KeystoneLoader.log("CLIENT-SMOKE /" + c); ClientSmoke.runWorldCommandPublic(mc, c); }
        if (ClientSmoke.hasModPublic("pythonberries")) {
            String[] py = {"setblock -2 -60 4 pythonberries:python_jar", "setblock 2 -60 4 pythonberries:python_ore", "setblock -2 -59 4 pythonberries:python_ore",
                    "summon pythonberries:python_mite -1 -60 6 {NoAI:1b}", "pyberries",
                    "item replace entity @s hotbar.6 with pythonberries:python_hood", "item replace entity @s hotbar.7 with pythonberries:python_fang"};
            for (String c : py) { KeystoneLoader.log("CLIENT-SMOKE /" + c); ClientSmoke.runWorldCommandPublic(mc, c); }
        }
    }

    static void check(Minecraft mc) {
        int ber = ClientSmoke.clientGlowStatPublic("BER_FRAMES"), ent = ClientSmoke.clientGlowStatPublic("ENTITY_HOOK_FRAMES"),
                prop = ClientSmoke.clientGlowStatPublic("PROPERTY_CALLS"), tint = ClientSmoke.clientGlowStatPublic("TINT_CALLS"),
                btint = ClientSmoke.clientGlowStatPublic("BLOCK_TINT_CALLS");
        ClientSmoke.checkPublic("glow_jar block entity renderer ran (BER_FRAMES=" + ber + ")", ber > 0);
        ClientSmoke.checkPublic("glow_mite entity render hook ran (ENTITY_HOOK_FRAMES=" + ent + ")", ent > 0);
        ClientSmoke.checkPublic("glow_blade item property read (PROPERTY_CALLS=" + prop + ")", prop > 0);
        ClientSmoke.checkPublic("glow_cap item tint read (TINT_CALLS=" + tint + ")", tint > 0);
        ClientSmoke.checkPublic("glow_ore block tint read (BLOCK_TINT_CALLS=" + btint + ")", btint > 0);
        ClientSmoke.checkPublic("recorded render ops replayed (" + RenderHooks26.OPS_REPLAYED.get() + ")", RenderHooks26.OPS_REPLAYED.get() > 0);
        ClientSmoke.checkPublic("lang enchantment.glowberries.glowing_edge = '" + I18n.get("enchantment.glowberries.glowing_edge") + "'",
                I18n.get("enchantment.glowberries.glowing_edge").equals("Glowing Edge"));
        ClientSmoke.checkPublic("lang block.glowberries.glow_ore = '" + I18n.get("block.glowberries.glow_ore") + "'", I18n.get("block.glowberries.glow_ore").equals("Glow Ore"));
        var model = mc.getModelManager().getItemModel(net.minecraft.resources.Identifier.parse("glowberries:glow_ore"));
        ClientSmoke.checkPublic("item model glowberries:glow_ore = " + model.getClass().getSimpleName(), !(model instanceof net.minecraft.client.renderer.item.MissingItemModel));
        if (ClientSmoke.hasModPublic("pythonberries")) {
            String raw;
            try {
                raw = dev.keystone.loader.python.PythonSupport.host(Stage6ClientSmoke.class.getClassLoader())
                        .eval("repr(__import__('pythonberries.client').client.render_stats)");
            } catch (Exception e) { raw = e.toString(); }
            ClientSmoke.checkPublic("Python render hooks ran: " + raw, raw.contains("'ber'") && !raw.matches(".*': 0[,}].*"));
            ClientSmoke.checkPublic("lang enchantment.pythonberries.venom_bite = '" + I18n.get("enchantment.pythonberries.venom_bite") + "'",
                    I18n.get("enchantment.pythonberries.venom_bite").equals("Venom Bite"));
        }
        ClientGui.grab(mc);
        KeystoneLoader.log("CLIENT-SMOKE screenshot taken (stage 6 rendering)");
    }
}
