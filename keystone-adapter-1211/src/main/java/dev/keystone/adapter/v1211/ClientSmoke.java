package dev.keystone.adapter.v1211;

import dev.keystone.loader.KeystoneLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * Client smoke test ({@code -Dkeystone.clientSmokeTest=true}): screenshots the title screen, or, with
 * {@code --quickPlaySingleplayer}, runs commands in a world, checks mod assets/data, screenshots and quits.
 */
final class ClientSmoke {
    static final boolean ENABLED = Boolean.getBoolean("keystone.clientSmokeTest");
    private static final java.util.List<String> REMOTE_COMMANDS = new java.util.ArrayList<>();
    private static int otherTicks, allTicks, titleTicks, worldTicks, failures;

    private static int onboardingTicks; private static boolean onboardingSeen;
    private ClientSmoke() {}

    static void check(String what, boolean ok) { if (!ok) failures++; KeystoneLoader.log("CLIENT-SMOKE " + (ok ? "PASS " : "FAIL ") + what); }

    static void tick(Minecraft mc) {
        if (!onboardingSeen) { // first-boot screen (mods' mixins into its widgets must not crash)
            if (mc.screen instanceof net.minecraft.client.gui.screens.AccessibilityOnboardingScreen) {
                if (++onboardingTicks == 40) { onboardingSeen = true; check("accessibility onboarding screen opened and rendered", true); mc.screen.onClose(); }
                return;
            }
            if (mc.screen instanceof TitleScreen) { onboardingSeen = true; if (Boolean.getBoolean("keystone.clientSmokeOnboarding")) check("accessibility onboarding screen opened", false); }
        }
        if (++allTicks % 200 == 1) KeystoneLoader.log("CLIENT-SMOKE tick " + allTicks + " screen=" + (mc.screen == null ? "none" : mc.screen.getClass().getSimpleName()));
        if (mc.screen instanceof net.minecraft.client.gui.screens.DisconnectedScreen ds) {
            if (++otherTicks == 40) {
                KeystoneLoader.log("CLIENT-SMOKE disconnect screen: " + ds.getTitle().getString() + " / " + mc.screen.getNarrationMessage().getString().replace('\n', ' '));
                Compat.screenshot(mc);
                KeystoneLoader.log("CLIENT-SMOKE screenshot taken (disconnect)");
                if (worldTicks > 0) check("stayed connected to the world (disconnected at world tick " + worldTicks + ")", false);
            }
            if (otherTicks == 60) finish(mc);
            return;
        }
        if (mc.screen instanceof net.minecraft.client.gui.screens.DatapackLoadFailureScreen) { // the world's data cannot load: report instead of waiting forever
            if (++otherTicks == 40) { check("world data packs load", false); finish(mc); }
            return;
        }
        if (otherTicks >= 70 && mc.screen instanceof ModsScreen) {
            if (++otherTicks == 110) { Compat.screenshot(mc); KeystoneLoader.log("CLIENT-SMOKE screenshot taken (mods screen, failed mod)"); }
            if (otherTicks == 130) finish(mc);
            return;
        }
        if (mc.screen instanceof KeystoneErrorScreen es) {
            if (++otherTicks == 60) { Compat.screenshot(mc); KeystoneLoader.log("CLIENT-SMOKE screenshot taken (error screen): " + KeystoneLoader.failures().get(0).reason()); }
            if (otherTicks == 70) { ModsScreen ms = new ModsScreen(es); for (KeystoneLoader.Failure f : KeystoneLoader.failures()) ms.select(f.modId()); mc.setScreen(ms); }
            return;
        }
        if (mc.player == null && !Boolean.getBoolean("keystone.clientSmokeWorld") && (titleTicks > 0 || mc.screen instanceof TitleScreen)) {
            if (++titleTicks == 100) {
                check("title screen reached; lang item.glowberries.glow_pie = '" + I18n.get("item.glowberries.glow_pie") + "'",
                        I18n.get("item.glowberries.glow_pie").equals("Glow Pie"));
                Compat.screenshot(mc);
                KeystoneLoader.log("CLIENT-SMOKE screenshot taken (title)");
            }
            if (titleTicks == 110) {
                ModsScreen ms = new ModsScreen(mc.screen);
                ms.select(System.getProperty("keystone.clientSmokeMod", "glowberries"));
                mc.setScreen(ms);
            }
            if (titleTicks == 150) { Compat.screenshot(mc); KeystoneLoader.log("CLIENT-SMOKE screenshot taken (mods screen)"); }
            if (titleTicks == 170) finish(mc);
            return;
        }
        if (mc.player == null || mc.level == null) return;
        worldTicks++;
        if (worldTicks == 60) {
            KeystoneLoader.log("CLIENT-SMOKE in world as " + mc.player.getName().getString());
            for (String c : withPython(new String[]{"time set noon", "gamemode creative", "clear", "glow",
                    "give @s glowberries:glow_lamp 16", "give @s minecraft:glow_berries 8",
                    "tp @s ~ ~ ~ -90 15", "setblock ~3 ~ ~ glowberries:glow_lamp", "setblock ~3 ~1 ~ glowberries:glow_lamp",
                    "setblock ~3 ~ ~1 glowberries:glow_lamp"})) {
                KeystoneLoader.log("CLIENT-SMOKE /" + c);
                MinecraftServer srv = mc.getSingleplayerServer();
                var id = mc.player.getUUID();
                if (srv == null) { REMOTE_COMMANDS.add(c); continue; } // dedicated server: sent as the (op) player, one per tick
                // run server-side as the player (sending many chat commands at once races the client command tree)
                srv.execute(() -> srv.getCommands().performPrefixedCommand(srv.getPlayerList().getPlayer(id).createCommandSourceStack().withPermission(4), c));
            }
        }
        if (worldTicks > 60 && worldTicks % 2 == 0 && !REMOTE_COMMANDS.isEmpty()) mc.player.connection.sendCommand(REMOTE_COMMANDS.remove(0));
        if (worldTicks == 70) {
            try {
                Class.forName("com.example.glowberries.GlowBerriesClient", true, ClientSmoke.class.getClassLoader()).getMethod("ping", String.class).invoke(null, "hello from the client");
                KeystoneLoader.log("CLIENT-SMOKE sent glowberries:ping");
            } catch (ReflectiveOperationException e) { check("ping sent: " + e, false); }
        }
        if (worldTicks == 120) {
            if (mc.getSingleplayerServer() == null) check("answered the dedicated server's Keystone handshake and stayed connected", ClientNet1211.ANSWERED.get() > 0 && mc.getConnection() != null && mc.getConnection().getConnection().isConnected());
            else check("Keystone handshake passed (integrated server)", Net1211.HANDSHAKES_PASSED.get() > 0);
            String st = null;
            try { st = (String) Class.forName("com.example.glowberries.GlowBerriesClient", true, ClientSmoke.class.getClassLoader()).getField("lastStatus").get(null); }
            catch (ReflectiveOperationException e) { st = e.toString(); }
            check("network round trip ping -> status: '" + st + "'", "pong: hello from the client".equals(st));
            check("client brand is '" + net.minecraft.client.ClientBrandRetriever.getClientModName() + "'", "keystone".equals(net.minecraft.client.ClientBrandRetriever.getClientModName()));
            check("lang item.glowberries.glow_pie = '" + I18n.get("item.glowberries.glow_pie") + "'", I18n.get("item.glowberries.glow_pie").equals("Glow Pie"));
            check("lang block.glowberries.glow_lamp = '" + I18n.get("block.glowberries.glow_lamp") + "'", I18n.get("block.glowberries.glow_lamp").equals("Glow Lamp"));
            check("lang block.glowberries.glow_jar = '" + I18n.get("block.glowberries.glow_jar") + "'", I18n.get("block.glowberries.glow_jar").equals("Glow Jar"));
            pythonClientChecks();
            for (String m : itemIds()) {
                Object model = mc.getItemRenderer().getItemModelShaper().getItemModel(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(ResourceLocation.parse(m)));
                check("item model " + m + " = " + model.getClass().getSimpleName(), model != mc.getModelManager().getMissingModel());
            }
            check("player holds " + mc.player.getMainHandItem(), mc.player.getMainHandItem().getItem().toString().contains("glow"));
            MinecraftServer server = mc.getSingleplayerServer();
            if (server != null) {
                server.execute(() -> {
                    LootTable lt = server.reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.parse("glowberries:blocks/glow_lamp")));
                    check("loot table glowberries:blocks/glow_lamp loaded", lt != LootTable.EMPTY);
                    for (String r : new String[]{"glowberries:glow_pie", "glowberries:glow_lamp"})
                        check("recipe " + r + " loaded", server.getRecipeManager().byKey(ResourceLocation.parse(r)).isPresent());
                });
            }
            Compat.screenshot(mc);
            KeystoneLoader.log("CLIENT-SMOKE screenshot taken (world)");
        }
        CompatProbe.tick(mc, worldTicks);
        if (worldTicks == (CompatProbe.ENABLED ? 760 : 160)) finish(mc);
    }

    private static boolean hasMod(String id) { return KeystoneLoader.mods().stream().anyMatch(c -> c.manifest().id().equals(id)); }

    /** Adds the Python example's commands when it is installed. */
    private static String[] withPython(String[] cmds) {
        if (!hasMod("pythonberries")) return cmds;
        java.util.List<String> l = new java.util.ArrayList<>(java.util.Arrays.asList(cmds));
        l.addAll(java.util.List.of("pyberries", "give @s pythonberries:snake_lamp 4", "setblock ~3 ~2 ~ pythonberries:snake_lamp",
                "setblock ~3 ~ ~-1 pythonberries:snake_lamp", "setblock ~3 ~1 ~-1 pythonberries:snake_lamp"));
        return l.toArray(new String[0]);
    }

    private static String[] itemIds() {
        return hasMod("pythonberries") ? new String[]{"glowberries:glow_pie", "glowberries:glow_lamp", "glowberries:glow_jar", "pythonberries:python_pie", "pythonberries:snake_lamp", "pythonberries:python_jar"}
                : new String[]{"glowberries:glow_pie", "glowberries:glow_lamp", "glowberries:glow_jar"};
    }

    /** Client-side checks for the pure-Python example (its client entrypoint received a packet from /pyberries). */
    private static void pythonClientChecks() {
        if (!hasMod("pythonberries")) return;
        check("lang item.pythonberries.python_pie = '" + I18n.get("item.pythonberries.python_pie") + "'", I18n.get("item.pythonberries.python_pie").equals("Python Pie"));
        check("lang block.pythonberries.snake_lamp = '" + I18n.get("block.pythonberries.snake_lamp") + "'", I18n.get("block.pythonberries.snake_lamp").equals("Snake Lamp"));
        String st;
        try { st = dev.keystone.loader.python.PythonSupport.host(ClientSmoke.class.getClassLoader()).eval("repr(__import__('pythonberries.client').client.last_status)"); }
        catch (Exception e) { st = e.toString(); }
        check("Python client receiver got the server's packet: " + st, st.contains("'msg': 'hello from Python'"));
        check("Python started in " + dev.keystone.loader.python.PythonSupport.startupMillis() + " ms", dev.keystone.loader.python.PythonSupport.startupMillis() >= 0);
    }

    private static void finish(Minecraft mc) {
        CompatProbe.finish(mc);
        KeystoneLoader.log("CLIENT-SMOKE result: " + (failures == 0 ? "ALL PASSED" : failures + " FAILURE(S)"));
        mc.stop();
    }
}
