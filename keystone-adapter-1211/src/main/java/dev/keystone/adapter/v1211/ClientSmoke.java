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
    /** Set when the client joins a dedicated server ({@code -Pkeystone.clientServer}): checks that need an integrated server are skipped. */
    static final boolean REMOTE = System.getProperty("keystone.clientSmokeServer") != null;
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
            if (titleTicks == 155) {
                String id = System.getProperty("keystone.clientSmokeMod", "glowberries");
                if (dev.keystone.loader.config.ConfigRegistry.get(id) != null)
                    mc.setScreen(new ConfigScreen(mc.screen, id));
            }
            if (titleTicks == 165) {
                String name = screenName(mc);
                check("mods Config opened the config screen (" + name + ")", name.toLowerCase().contains("configscreen"));
                Compat.screenshot(mc);
                KeystoneLoader.log("CLIENT-SMOKE screenshot taken (config screen)");
            }
            if (titleTicks == 185) finish(mc);
            return;
        }
        if (mc.player == null || mc.level == null) return;
        worldTicks++;
        if (worldTicks == 60) {
            KeystoneLoader.log("CLIENT-SMOKE in world as " + mc.player.getName().getString());
            for (String c : withPython(new String[]{"time set noon", "gamemode creative", "clear", "glow", "glow data", "glow mite", "summon glowberries:glow_mite ~2 ~ ~1", "give @s glowberries:glow_mite_spawn_egg",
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
        if (worldTicks == 80) {
            runWorldCommand(mc, "setblock 1 -60 5 glowberries:glow_jar");
            if (hasMod("pythonberries")) runWorldCommand(mc, "setblock 1 -60 7 pythonberries:python_jar");
            if (hasMod("starloom")) runWorldCommand(mc, "setblock 1 -60 9 starloom:star_loom");
            if (hasMod("starloompy")) runWorldCommand(mc, "setblock 1 -60 11 starloompy:star_loom");
            KeystoneLoader.log("CLIENT-SMOKE placed glow_jar at 1,-60,5");
        }
        if (worldTicks == 90) {
            useWorldBlock(mc, 1, -60, 5, false);
        }
        if (worldTicks == 110) {
            String name = (mc.screen == null ? "none" : mc.screen.getClass().getSimpleName());
            if (REMOTE) KeystoneLoader.log("CLIENT-SMOKE SKIP glow_jar container screen: block use needs an integrated server (menu open: " + name + ")");
            else check("glow_jar container screen is open (" + name + ")", name.toLowerCase().contains("keystonecontainer") || name.toLowerCase().contains("container"));
            Compat.screenshot(mc);
            KeystoneLoader.log("CLIENT-SMOKE screenshot taken (glow_jar menu)");
            closeWorldMenu(mc);
            mc.setScreen(null);
        }
        if (worldTicks == 118) {
            runWorldCommand(mc, "glow screen");
        }
        if (worldTicks == 126) {
            String name = (mc.screen == null ? "none" : mc.screen.getClass().getSimpleName());
            check(" /glow screen opened a simple screen (" + name + ")", name.toLowerCase().contains("keystonesimple") || name.toLowerCase().contains("glow"));
            Compat.screenshot(mc);
            KeystoneLoader.log("CLIENT-SMOKE screenshot taken (glow info screen)");
            mc.setScreen(null);
        }
        if (worldTicks == 127) {
            int checks = clientGlowStat("DATA_CHECKS");
            // DATA_CHECKS counts on the server side; on a dedicated server the synced world data (checked next) is the proof.
            if (REMOTE) KeystoneLoader.log("CLIENT-SMOKE SKIP /glow data counter is server-side (DATA_CHECKS=" + checks + ")");
            else check(" /glow data wrote saved data (DATA_CHECKS=" + checks + ")", checks > 0);
            check("client received synced world saved data", ClientData.WORLD.getInt("glowberries:data_checks", 0) > 0 || ClientData.WORLD.contains("glowberries:data_checks"));
            runWorldCommand(mc, "glow config");
        }
        if (worldTicks == 145) {
            String name = screenName(mc);
            check(" /glow config opened the config screen (" + name + ")", name.toLowerCase().contains("configscreen"));
            Compat.screenshot(mc);
            KeystoneLoader.log("CLIENT-SMOKE screenshot taken (glow config screen)");
            mc.setScreen(null);
        }
        if (worldTicks == 146) {
            int frames = clientGlowStat("HUD_FRAMES");
            check("HUD overlay ran (HUD_FRAMES=" + frames + ")", frames > 0);
            pressKey(mc, "G");
        }
        if (worldTicks == 150) {
            int keys = clientGlowStat("KEY_PRESSES");
            check("G key binding ran (KEY_PRESSES=" + keys + ")", keys > 0);
            boolean chimeBound = false, hissBound = false, starBound = false, starPyBound = false;
            for (var km : mc.options.keyMappings) {
                if (km.getName().equals("key.glowberries.chime")) chimeBound = true;
                if (km.getName().equals("key.pythonberries.hiss")) hissBound = true;
                if (km.getName().equals("key.starloom.weave")) starBound = true;
                if (km.getName().equals("key.starloompy.weave")) starPyBound = true;
            }
            check("glow chime is in the Controls key list", chimeBound);
            if (hasMod("pythonberries")) check("python hiss is in the Controls key list", hissBound);
            if (hasMod("starloom")) check("starloom weave is in the Controls key list", starBound);
            if (hasMod("starloompy")) check("starloompy weave is in the Controls key list", starPyBound);
            if (hasMod("starloom")) pressKey(mc, "J");
            if (hasMod("starloompy")) pressKey(mc, "K");

        }

        if (worldTicks == 154) {
            if (hasMod("starloom")) {
                int keys = clientStarloomStat("KEY_PRESSES");
                check("J key binding ran (STARLOOM KEY_PRESSES=" + keys + ")", keys > 0);
            }
            if (hasMod("starloompy")) {
                String raw;
                try { raw = dev.keystone.loader.python.PythonSupport.host(ClientSmoke.class.getClassLoader()).eval("str(__import__('starloompy.main').main.stats.get('key_presses', 0))"); }
                catch (Exception e) { raw = e.toString(); }
                int keys = 0;
                try { keys = Integer.parseInt(raw.trim()); } catch (NumberFormatException ignored) {}
                check("K key binding ran (STARLOOMPY key_presses=" + raw + ")", keys > 0);
            }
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
            check("lang item.glowberries.glow_blade = '" + I18n.get("item.glowberries.glow_blade") + "'", I18n.get("item.glowberries.glow_blade").equals("Glow Blade"));
            check("lang item.glowberries.glow_cap = '" + I18n.get("item.glowberries.glow_cap") + "'", I18n.get("item.glowberries.glow_cap").equals("Glow Cap"));
            check("lang entity.glowberries.glow_mite = '" + I18n.get("entity.glowberries.glow_mite") + "'", I18n.get("entity.glowberries.glow_mite").equals("Glow Mite"));
            check("lang item.glowberries.glow_mite_spawn_egg = '" + I18n.get("item.glowberries.glow_mite_spawn_egg") + "'", I18n.get("item.glowberries.glow_mite_spawn_egg").equals("Glow Mite Spawn Egg"));
            check("lang block.glowberries.glow_lamp = '" + I18n.get("block.glowberries.glow_lamp") + "'", I18n.get("block.glowberries.glow_lamp").equals("Glow Lamp"));
            check("lang block.glowberries.glow_jar = '" + I18n.get("block.glowberries.glow_jar") + "'", I18n.get("block.glowberries.glow_jar").equals("Glow Jar"));
            pythonClientChecks();
            starloomClientChecks();
            stage4ClientChecks(mc);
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
        int end = (CompatProbe.ENABLED ? 760 : 170) + 40;
        if (worldTicks == end - 36) Stage6ClientSmoke.setUp(mc);
        if (worldTicks == end - 4) Stage6ClientSmoke.check(mc);
        if (StarloomClientSmoke.present() && worldTicks > end) StarloomClientSmoke.tick(mc, worldTicks - end);
        int starloomTicks = StarloomClientSmoke.present() ? StarloomClientSmoke.TICKS : 0;
        int fdAt = end + starloomTicks;
        if (FdBreakClientSmoke.ENABLED) {
            boolean fd = hasMod("farmersdelight") || dev.keystone.compat.neoforge.NeoForgeRuntime.isLoaded("farmersdelight");
            if (!fd && worldTicks == fdAt + 8) check("Farmer's Delight is loaded for the break-progress watch", false);
            if (fd && worldTicks == fdAt + 8) FdBreakClientSmoke.setUp(mc);
            if (fd && worldTicks >= fdAt + 16 && worldTicks <= fdAt + 24) FdBreakClientSmoke.showProgress(mc);
            if (fd && worldTicks == fdAt + 22) FdBreakClientSmoke.check(mc);
        }
        int fdTicks = FdBreakClientSmoke.ENABLED ? 30 : 0;
        int finishAt = end + starloomTicks + fdTicks;
        if (worldTicks >= 120) statusPacketChecks(worldTicks, finishAt - 2);
        if (worldTicks == finishAt) finish(mc);
    }

    static void checkPublic(String what, boolean ok) { check(what, ok); }
    static void runWorldCommandPublic(Minecraft mc, String command) { runWorldCommand(mc, command); }
    static int clientGlowStatPublic(String field) { return clientGlowStat(field); }
    static boolean hasModPublic(String id) { return hasMod(id); }

    private static void runWorldCommand(Minecraft mc, String command) {
        MinecraftServer srv = mc.getSingleplayerServer();
        var id = mc.player.getUUID();
        if (srv == null) { mc.player.connection.sendCommand(command); return; }
        srv.execute(() -> {
            var pl = srv.getPlayerList().getPlayer(id);
            if (pl == null) return;
            srv.getCommands().performPrefixedCommand(pl.createCommandSourceStack().withPermission(4), command);
        });
    }

    private static void closeWorldMenu(Minecraft mc) {
        MinecraftServer srv = mc.getSingleplayerServer();
        if (srv == null || mc.player == null) return;
        var id = mc.player.getUUID();
        srv.execute(() -> {
            var pl = srv.getPlayerList().getPlayer(id);
            if (pl != null) pl.closeContainer();
        });
    }

    private static void pressKey(Minecraft mc, String name) {
        try {
            var key = com.mojang.blaze3d.platform.InputConstants.getKey("key.keyboard." + name.toLowerCase(java.util.Locale.ROOT));
            long win = mc.getWindow().getWindow();
            mc.keyboardHandler.keyPress(win, key.getValue(), 0, 1, 0);
            mc.keyboardHandler.keyPress(win, key.getValue(), 0, 0, 0);
            KeystoneLoader.log("CLIENT-SMOKE pressed key " + name + " (" + key.getName() + ")");
        } catch (Throwable t) {
            KeystoneLoader.log("CLIENT-SMOKE pressKey failed: " + t);
        }
    }

    private static void useWorldBlock(Minecraft mc, int x, int y, int z, boolean sneak) {
        MinecraftServer srv = mc.getSingleplayerServer();
        if (srv == null) { KeystoneLoader.log("CLIENT-SMOKE no integrated server to use block"); return; }
        var id = mc.player.getUUID();
        srv.execute(() -> {
            var pl = srv.getPlayerList().getPlayer(id);
            if (pl == null) return;
            var at = pl.blockPosition().offset(1, 0, 0);
            var jar = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("glowberries:glow_jar"));
            pl.level().setBlock(at, jar.defaultBlockState(), 3);
            pl.setShiftKeyDown(sneak);
            var r = pl.gameMode.useItemOn(pl, pl.level(), net.minecraft.world.item.ItemStack.EMPTY, net.minecraft.world.InteractionHand.MAIN_HAND,
                    new net.minecraft.world.phys.BlockHitResult(new net.minecraft.world.phys.Vec3(at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5), net.minecraft.core.Direction.UP, at, false));
            pl.setShiftKeyDown(false);
            KeystoneLoader.log("CLIENT-SMOKE used glow_jar at " + at + " result=" + r + " menu=" + pl.containerMenu.getClass().getName());
        });
    }

    private static int clientGlowStat(String field) {
        try {
            return ((java.util.concurrent.atomic.AtomicInteger) Class.forName("com.example.glowberries.GlowStats", true, ClientSmoke.class.getClassLoader())
                    .getField(field).get(null)).get();
        } catch (ReflectiveOperationException e) { return -1; }
    }

    private static boolean hasMod(String id) { return KeystoneLoader.mods().stream().anyMatch(c -> c.manifest().id().equals(id)); }

    /** Adds the Python example's commands when it is installed. */

    /** Adds the other example mods' kit commands when they are installed. */
    private static String[] withPython(String[] cmds) {
        java.util.List<String> l = new java.util.ArrayList<>(java.util.Arrays.asList(cmds));
        if (hasMod("pythonberries")) {
            l.addAll(java.util.Arrays.asList("pyberries", "pyberries data", "pyberries mite", "summon pythonberries:python_mite ~2 ~ ~-1", "give @s pythonberries:python_mite_spawn_egg", "give @s pythonberries:snake_lamp 4", "setblock ~3 ~2 ~ pythonberries:snake_lamp",
                    "setblock ~3 ~ ~-1 pythonberries:snake_lamp", "setblock ~3 ~1 ~-1 pythonberries:snake_lamp"));
        }
        if (hasMod("starloom")) {
            l.addAll(java.util.Arrays.asList("starloom", "starloom data", "starloom mite", "starloom bolt", "summon starloom:star_mite ~1 ~ ~2", "give @s starloom:star_mite_spawn_egg", "give @s starloom:star_glass 4", "setblock ~4 ~ ~ starloom:star_glass",
                    "setblock ~4 ~1 ~ starloom:star_glass"));
        }
        if (hasMod("starloompy")) {
            l.addAll(java.util.Arrays.asList("pystarloo", "pystarloo data", "pystarloo mite", "pystarloo bolt", "summon starloompy:star_mite ~-1 ~ ~2", "give @s starloompy:star_mite_spawn_egg", "give @s starloompy:star_glass 4", "setblock ~4 ~ ~-1 starloompy:star_glass",
                    "setblock ~4 ~1 ~-1 starloompy:star_glass"));
        }
        return l.toArray(new String[0]);
    }


    private static String[] itemIds() {
        java.util.List<String> ids = new java.util.ArrayList<>(java.util.Arrays.asList(
                "glowberries:glow_pie", "glowberries:glow_lamp", "glowberries:glow_jar", "glowberries:glow_blade", "glowberries:glow_cap", "glowberries:glow_mite_spawn_egg"));
        if (hasMod("pythonberries")) ids.addAll(java.util.Arrays.asList("pythonberries:python_pie", "pythonberries:snake_lamp", "pythonberries:python_jar", "pythonberries:python_fang", "pythonberries:python_hood", "pythonberries:python_mite_spawn_egg"));
        if (hasMod("starloom")) ids.add("starloom:star_mite_spawn_egg");
        if (hasMod("starloompy")) ids.add("starloompy:star_mite_spawn_egg");
        return ids.toArray(new String[0]);
    }

    /** Client-side checks for the pure-Python example (its client entrypoint received a packet from /pyberries). */
    private static void pythonClientChecks() {
        if (!hasMod("pythonberries")) return;
        check("lang item.pythonberries.python_pie = '" + I18n.get("item.pythonberries.python_pie") + "'", I18n.get("item.pythonberries.python_pie").equals("Python Pie"));
        check("lang block.pythonberries.snake_lamp = '" + I18n.get("block.pythonberries.snake_lamp") + "'", I18n.get("block.pythonberries.snake_lamp").equals("Snake Lamp"));
        check("lang entity.pythonberries.python_mite = '" + I18n.get("entity.pythonberries.python_mite") + "'", I18n.get("entity.pythonberries.python_mite").equals("Python Mite"));
        check("lang item.pythonberries.python_mite_spawn_egg = '" + I18n.get("item.pythonberries.python_mite_spawn_egg") + "'", I18n.get("item.pythonberries.python_mite_spawn_egg").equals("Python Mite Spawn Egg"));
        String st;
        try { st = dev.keystone.loader.python.PythonSupport.host(ClientSmoke.class.getClassLoader()).eval("repr(__import__('pythonberries.client').client.last_status)"); }
        catch (Exception e) { st = e.toString(); }
        check("Python client receiver got the server's packet: " + st, st.contains("'msg': 'hello from Python'"));
        check("Python started in " + dev.keystone.loader.python.PythonSupport.startupMillis() + " ms", dev.keystone.loader.python.PythonSupport.startupMillis() >= 0);
    }

    /** Client-side checks for the Starloom showcase (Java and Python twins). */

    private static void stage4ClientChecks(Minecraft mc) {
        checkBakedModel("starloom:star_mite", new String[]{"body", "spike"}, "star_mite");
        checkBakedModel("starloompy:star_mite", new String[]{"body", "spike"}, "starloompy star_mite");
        checkBakedModel("glowberries:glow_mite", new String[]{"body", "leg_fl"}, "glow_mite default");
        try {
            java.nio.file.Path log = java.nio.file.Path.of("logs/latest.log");
            if (!java.nio.file.Files.isRegularFile(log)) {
                check("latest.log present to confirm the data-fixer warning is quiet", false);
            } else {
                boolean bad = false;
                String sample = "";
                for (String line : java.nio.file.Files.readAllLines(log)) {
                    if (line.contains("No data fixer registered")) { bad = true; sample = line.trim(); break; }
                }
                check("no 'No data fixer registered' in latest.log" + (bad ? " (" + sample + ")" : ""), !bad);
            }
        } catch (Exception e) {
            check("could read latest.log for data-fixer warning: " + e, false);
        }
    }

    private static void checkBakedModel(String typeId, String[] required, String label) {
        if (!hasMod(typeId.split(":")[0])) return;
        try {
            var root = net.minecraft.client.Minecraft.getInstance().getEntityModels().bakeLayer(EntityRenderers1211.layer(dev.keystone.api.Identifier.parse(typeId)));
            boolean ok = true;
            String missing = "";
            for (String name : required) {
                if (!root.hasChild(name)) { ok = false; missing = name; break; }
            }
            check(label + " custom model baked" + (missing.isEmpty() ? "" : " (missing " + missing + ")"), ok);
        } catch (Throwable t) {
            check(label + " custom model baked: " + t, false);
        }
    }

    private static boolean statusChecksDone;
    private static int statusChecksDeadline = -1;

    /**
     * The status packets are sent by the server when /starloom and /pystarloo run. On a dedicated server the smoke sends its commands
     * one every two ticks, so the packets can arrive after the fixed check tick: wait (poll every tick) until both arrived, and only
     * fail if they still have not by a deadline. The checks are not weakened, just not raced.
     */
    private static void statusPacketChecks(int worldTicks, int deadline) {
        if (statusChecksDone) return;
        if (statusChecksDeadline < 0) statusChecksDeadline = deadline;
        boolean javaOk = true, pyOk = true;
        String st = null, pst = null;
        if (hasMod("starloom")) {
            try { st = (String) Class.forName("com.example.starloom.StarloomClient", true, ClientSmoke.class.getClassLoader()).getField("lastStatus").get(null); }
            catch (ReflectiveOperationException e) { st = e.toString(); }
            javaOk = "loom ready".equals(st);
        }
        if (hasMod("starloompy")) {
            try { pst = dev.keystone.loader.python.PythonSupport.host(ClientSmoke.class.getClassLoader()).eval("repr(__import__('starloompy.client').client.last_status)"); }
            catch (Exception e) { pst = e.toString(); }
            pyOk = pst.contains("'msg': 'loom ready'");
        }
        if (!(javaOk && pyOk) && worldTicks < statusChecksDeadline) return;
        statusChecksDone = true;
        if (hasMod("starloom")) check("Starloom status packet: '" + st + "'", javaOk);
        if (hasMod("starloompy")) check("Starloom (Python) status packet: " + pst, pyOk);
    }

    private static void starloomClientChecks() {
        if (hasMod("starloom")) {
            check("lang item.starloom.star_shard = '" + I18n.get("item.starloom.star_shard") + "'", I18n.get("item.starloom.star_shard").equals("Star Shard"));
            check("lang block.starloom.star_loom = '" + I18n.get("block.starloom.star_loom") + "'", I18n.get("block.starloom.star_loom").equals("Starloom"));
            check("lang item.starloom.star_needle = '" + I18n.get("item.starloom.star_needle") + "'", I18n.get("item.starloom.star_needle").equals("Star Needle"));
            check("lang entity.starloom.star_mite = '" + I18n.get("entity.starloom.star_mite") + "'", I18n.get("entity.starloom.star_mite").equals("Star Mite"));
            check("lang item.starloom.star_mite_spawn_egg = '" + I18n.get("item.starloom.star_mite_spawn_egg") + "'", I18n.get("item.starloom.star_mite_spawn_egg").equals("Star Mite Spawn Egg"));
            int frames = clientStarloomStat("HUD_FRAMES");
            check("Starloom HUD overlay ran (HUD_FRAMES=" + frames + ")", frames > 0);
        }
        if (hasMod("starloompy")) {
            check("lang item.starloompy.star_shard = '" + I18n.get("item.starloompy.star_shard") + "'", I18n.get("item.starloompy.star_shard").equals("Star Shard"));
            check("lang block.starloompy.star_loom = '" + I18n.get("block.starloompy.star_loom") + "'", I18n.get("block.starloompy.star_loom").equals("Starloom"));
            check("lang entity.starloompy.star_mite = '" + I18n.get("entity.starloompy.star_mite") + "'", I18n.get("entity.starloompy.star_mite").equals("Star Mite"));
            check("lang item.starloompy.star_mite_spawn_egg = '" + I18n.get("item.starloompy.star_mite_spawn_egg") + "'", I18n.get("item.starloompy.star_mite_spawn_egg").equals("Star Mite Spawn Egg"));
        }
    }

    private static int clientStarloomStat(String field) {
        try {
            return ((java.util.concurrent.atomic.AtomicInteger) Class.forName("com.example.starloom.StarloomStats", true, ClientSmoke.class.getClassLoader()).getField(field).get(null)).get();
        } catch (ReflectiveOperationException e) { return -1; }
    }


    private static void finish(Minecraft mc) {
        CompatProbe.finish(mc);
        KeystoneLoader.log("CLIENT-SMOKE result: " + (failures == 0 ? "ALL PASSED" : failures + " FAILURE(S)"));
        if (failures != 0) System.exit(1);
        mc.stop();
    }

    private static String screenName(net.minecraft.client.Minecraft mc) {
        return mc.screen == null ? "none" : mc.screen.getClass().getSimpleName();
    }
}
