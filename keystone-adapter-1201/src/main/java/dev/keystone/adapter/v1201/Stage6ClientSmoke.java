package dev.keystone.adapter.v1201;

import dev.keystone.loader.KeystoneLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;

/** Client smoke checks for stage 6 rendering hooks (block entity, entity, item property, item tint, block tint). */
final class Stage6ClientSmoke {
    private Stage6ClientSmoke() {}

    static void setUp(Minecraft mc) {
        mc.setScreen(null);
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
        ClientSmoke.checkPublic("recorded render ops replayed (" + RenderHooks1201.OPS_REPLAYED.get() + ")", RenderHooks1201.OPS_REPLAYED.get() > 0);
        ClientSmoke.checkPublic("lang enchantment.glowberries.glowing_edge = '" + I18n.get("enchantment.glowberries.glowing_edge") + "'",
                I18n.get("enchantment.glowberries.glowing_edge").equals("Glowing Edge"));
        ClientSmoke.checkPublic("lang block.glowberries.glow_ore = '" + I18n.get("block.glowberries.glow_ore") + "'", I18n.get("block.glowberries.glow_ore").equals("Glow Ore"));
        for (String m : new String[]{"glowberries:glow_ore", "glowberries:glow_blade", "pythonberries:python_ore", "pythonberries:python_fang"}) {
            Object model = mc.getItemRenderer().getItemModelShaper().getItemModel(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.tryParse(m)));
            ClientSmoke.checkPublic("item model " + m + " = " + model.getClass().getSimpleName(), model != mc.getModelManager().getMissingModel());
        }
        ClientSmoke.checkPublic("glow_jar render layer (blockLayer CUTOUT) = " + Render1201.layerOf(dev.keystone.api.Identifier.parse("glowberries:glow_jar")),
                Render1201.layerOf(dev.keystone.api.Identifier.parse("glowberries:glow_jar")).contains("cutout"));
        ClientSmoke.checkPublic("snake_lamp render layer (GLASS default) = " + Render1201.layerOf(dev.keystone.api.Identifier.parse("pythonberries:snake_lamp")),
                Render1201.layerOf(dev.keystone.api.Identifier.parse("pythonberries:snake_lamp")).contains("cutout"));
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
        Compat.screenshot(mc);
        KeystoneLoader.log("CLIENT-SMOKE screenshot taken (stage 6 rendering)");
    }
}
