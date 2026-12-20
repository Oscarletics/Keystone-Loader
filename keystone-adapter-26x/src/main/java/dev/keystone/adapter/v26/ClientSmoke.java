package dev.keystone.adapter.v26;

import dev.keystone.loader.KeystoneLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.renderer.item.MissingItemModel;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * Client smoke test ({@code -Dkeystone.clientSmokeTest=true}): screenshots the title screen, or, with
 * {@code --quickPlaySingleplayer}, runs commands in a world, checks mod assets/data, screenshots and quits.
 */
final class ClientSmoke {
    static final boolean ENABLED = Boolean.getBoolean("keystone.clientSmokeTest");
    static final boolean REMOTE = System.getProperty("keystone.clientSmokeServer") != null;
    private static int otherTicks, allTicks, titleTicks, worldTicks, failures;
    private static int hoverScanIdx = -1, jeiHoverAt = -1, backpackHoverAt = -1;
    private static String jeiHovered, backpackHovered;
    private static boolean clientGiveSent, tooltipPathChecked, commandTreeChecked;

    private static int onboardingTicks; private static boolean onboardingSeen;
    private ClientSmoke() {}

    private static void check(String what, boolean ok) { if (!ok) failures++; KeystoneLoader.log("CLIENT-SMOKE " + (ok ? "PASS " : "FAIL ") + what); }

    static void tick(Minecraft mc) {
        if (!onboardingSeen) { // first-boot screen (mods' mixins into its widgets must not crash)
            if (ClientGui.screen(mc) instanceof net.minecraft.client.gui.screens.AccessibilityOnboardingScreen) {
                if (++onboardingTicks == 40) { onboardingSeen = true; check("accessibility onboarding screen opened and rendered", true); ClientGui.screen(mc).onClose(); }
                return;
            }
            if (ClientGui.screen(mc) instanceof TitleScreen) { onboardingSeen = true; if (Boolean.getBoolean("keystone.clientSmokeOnboarding")) check("accessibility onboarding screen opened", false); }
        }
        if (++allTicks % 200 == 1) KeystoneLoader.log("CLIENT-SMOKE tick " + allTicks + " screen=" + (ClientGui.screen(mc) == null ? "none" : ClientGui.screen(mc).getClass().getSimpleName()));
        if (ClientGui.screen(mc) instanceof net.minecraft.client.gui.screens.DisconnectedScreen ds) {
            if (++otherTicks == 40) {
                KeystoneLoader.log("CLIENT-SMOKE disconnect screen: " + ds.getTitle().getString() + " / " + ClientGui.screen(mc).getNarrationMessage().getString().replace('\n', ' '));
                ClientGui.grab(mc);
                KeystoneLoader.log("CLIENT-SMOKE screenshot taken (disconnect)");
                check("player stayed connected (no disconnect)", false);
            }
            if (otherTicks == 60) finish(mc);
            return;
        }
        if (otherTicks >= 70 && ClientGui.screen(mc) instanceof ModsScreen) {
            if (++otherTicks == 110) { ClientGui.grab(mc); KeystoneLoader.log("CLIENT-SMOKE screenshot taken (mods screen, failed mod)"); }
            if (otherTicks == 130) finish(mc);
            return;
        }
        if (ClientGui.screen(mc) instanceof KeystoneErrorScreen es) {
            if (++otherTicks == 60) { ClientGui.grab(mc); KeystoneLoader.log("CLIENT-SMOKE screenshot taken (error screen): " + KeystoneLoader.failures().get(0).reason()); }
            if (otherTicks == 70) { ModsScreen ms = new ModsScreen(es); for (KeystoneLoader.Failure f : KeystoneLoader.failures()) ms.select(f.modId()); ClientGui.setScreen(mc, ms); }
            return;
        }
        if (mc.player == null && !Boolean.getBoolean("keystone.clientSmokeWorld") && (titleTicks > 0 || ClientGui.screen(mc) instanceof TitleScreen)) {
            if (++titleTicks == 100) {
                check("title screen reached; lang item.glowberries.glow_pie = '" + I18n.get("item.glowberries.glow_pie") + "'",
                        I18n.get("item.glowberries.glow_pie").equals("Glow Pie"));
                ClientGui.grab(mc);
                KeystoneLoader.log("CLIENT-SMOKE screenshot taken (title)");
            }
            if (titleTicks == 110) {
                ModsScreen ms = new ModsScreen(ClientGui.screen(mc));
                ms.select(System.getProperty("keystone.clientSmokeMod", "glowberries"));
                ClientGui.setScreen(mc, ms);
            }
            if (titleTicks == 150) { ClientGui.grab(mc); KeystoneLoader.log("CLIENT-SMOKE screenshot taken (mods screen)"); }
            if (titleTicks == 155) {
                String id = System.getProperty("keystone.clientSmokeMod", "glowberries");
                if (dev.keystone.loader.config.ConfigRegistry.get(id) != null)
                    ClientGui.setScreen(mc, new ConfigScreen(ClientGui.screen(mc), id));
            }
            if (titleTicks == 165) {
                String name = screenName(mc);
                check("mods Config opened the config screen (" + name + ")", name.toLowerCase().contains("configscreen"));
                ClientGui.grab(mc);
                KeystoneLoader.log("CLIENT-SMOKE screenshot taken (config screen)");
            }
            if (titleTicks == 185) finish(mc);
            return;
        }
        if (mc.player == null || mc.level == null) {
            // World smoke joins through vanilla --quickPlaySingleplayer, not by clicking the title screen.
            // If resource reload fails, vanilla drops the player on TitleScreen and this used to hang forever.
            if (Boolean.getBoolean("keystone.clientSmokeWorld") && ClientGui.screen(mc) instanceof TitleScreen) {
                if (++titleTicks == 100) {
                    KeystoneLoader.log("CLIENT-SMOKE Quick Play did not join a world (still on TitleScreen after resource load)");
                    ClientGui.grab(mc);
                    KeystoneLoader.log("CLIENT-SMOKE screenshot taken (title, join failed)");
                    check((REMOTE ? "multiplayer" : "singleplayer") + " world joined (Quick Play)", false);
                }
                if (titleTicks == 120) finish(mc);
            }
            return;
        }
        worldTicks++;
        if (worldTicks == 60) {
            KeystoneLoader.log("CLIENT-SMOKE in world as " + mc.player.getName().getString());
            ensureIntegratedOps(mc);
            for (String c : withPython(new String[]{"time set noon", "gamemode creative", "clear", "glow", "glow data", "glow mite", "summon glowberries:glow_mite ~2 ~ ~1", "give @s glowberries:glow_mite_spawn_egg",
                    "give @s glowberries:glow_lamp 16", "give @s minecraft:glow_berries 8",
                    "give @s sophisticatedbackpacks:backpack", "give @s travelersbackpack:standard",
                    "tp @s ~ ~ ~ -90 15", "setblock ~3 ~ ~ glowberries:glow_lamp", "setblock ~3 ~1 ~ glowberries:glow_lamp",
                    "setblock ~3 ~ ~1 glowberries:glow_lamp",
                    "setblock 3 -60 2 travelersbackpack:standard",
                    "setblock 6 -60 2 sophisticatedbackpacks:backpack"})) {
                KeystoneLoader.log("CLIENT-SMOKE /" + c);
                runWorldCommand(mc, c);
            }
        }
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
            String name = screenName(mc);
            if (REMOTE) KeystoneLoader.log("CLIENT-SMOKE SKIP glow_jar container screen: block use needs an integrated server (menu open: " + name + ")");
            else check("glow_jar container screen is open (" + name + ")", name.toLowerCase().contains("keystonecontainer") || name.toLowerCase().contains("container"));
            ClientGui.grab(mc);
            KeystoneLoader.log("CLIENT-SMOKE screenshot taken (glow_jar menu)");
            closeWorldMenu(mc);
            ClientGui.setScreen(mc, null);
        }
        if (worldTicks == 118) {
            runWorldCommand(mc, "glow screen");
        }
        if (worldTicks == 126) {
            String name = screenName(mc);
            check(" /glow screen opened a simple screen (" + name + ")", name.toLowerCase().contains("keystonesimple") || name.toLowerCase().contains("glow"));
            ClientGui.grab(mc);
            KeystoneLoader.log("CLIENT-SMOKE screenshot taken (glow info screen)");
            ClientGui.setScreen(mc, null);
        }
        if (worldTicks == 127) {
            int checks = clientGlowStat("DATA_CHECKS");
            // DATA_CHECKS counts on the server side; on a dedicated server the synced world data (checked next) is the proof.
            if (REMOTE) KeystoneLoader.log("CLIENT-SMOKE SKIP /glow data counter is server-side (DATA_CHECKS=" + checks + ")");
            else check(" /glow data wrote saved data (DATA_CHECKS=" + checks + ")", checks > 0);
            boolean worldOk = !ClientData.WORLD.isEmpty() || ClientData.WORLD.getInt("glowberries:data_checks", 0) > 0;
            check("client received synced world saved data", ClientData.WORLD.getInt("glowberries:data_checks", 0) > 0 || ClientData.WORLD.contains("glowberries:data_checks"));
            runWorldCommand(mc, "glow config");
        }
        if (worldTicks == 145) {
            String name = screenName(mc);
            check(" /glow config opened the config screen (" + name + ")", name.toLowerCase().contains("configscreen"));
            ClientGui.grab(mc);
            KeystoneLoader.log("CLIENT-SMOKE screenshot taken (glow config screen)");
            ClientGui.setScreen(mc, null);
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
            if (!REMOTE) check("Keystone handshake passed (integrated server)", Net26.HANDSHAKES_PASSED.get() > 0);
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
                Object model = mc.getModelManager().getItemModel(Identifier.parse(m));
                check("item model " + m + " = " + model.getClass().getSimpleName(), !(model instanceof MissingItemModel));
            }
            check("player holds " + mc.player.getMainHandItem(), mc.player.getMainHandItem().getItem().toString().contains("glow"));
            MinecraftServer server = mc.getSingleplayerServer();
            if (server != null) {
                server.execute(() -> {
                    LootTable lt = server.reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, Identifier.parse("glowberries:blocks/glow_lamp")));
                    check("loot table glowberries:blocks/glow_lamp loaded", lt != LootTable.EMPTY);
                    for (String r : new String[]{"glowberries:glow_pie", "glowberries:glow_lamp"})
                        check("recipe " + r + " loaded", server.getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE, Identifier.parse(r))).isPresent());
                });
            }
            ClientGui.grab(mc);
            KeystoneLoader.log("CLIENT-SMOKE screenshot taken (world)");
        }
        if (worldTicks == 125) {
            runWorldCommand(mc, "tp @s 4.5 -59 8 180 25");
            KeystoneLoader.log("CLIENT-SMOKE looking at placed backpacks at 3,-60,2 and 6,-60,2");
        }
        if (worldTicks == 135) {
            ClientGui.grab(mc);
            KeystoneLoader.log("CLIENT-SMOKE screenshot taken (placed backpacks)");
        }
        if (worldTicks == 160) {
            ClientGui.setScreen(mc, new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player));
            KeystoneLoader.log("CLIENT-SMOKE opened inventory");
        }
        if (worldTicks == 170) {
            boolean inv = ClientGui.screen(mc) instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
            check("inventory screen is open (" + screenName(mc) + ")", inv);
            ClientGui.grab(mc);
            KeystoneLoader.log("CLIENT-SMOKE screenshot taken (inventory)");
            jeiChecks(mc, false);
            if (!tooltipPathChecked) { tooltipPathChecked = true; tooltipPathChecks(mc); }
            if (!commandTreeChecked) { commandTreeChecked = true; commandTreeChecks(mc); }
        }
        if (worldTicks >= 171 && worldTicks <= 189) hoverJeiIngredient(mc, worldTicks);
        if (worldTicks >= 190 && worldTicks <= 209) hoverBackpackInInventory(mc, worldTicks);
        if (worldTicks == 215) {
            if (clientGiveSent) {
                boolean got = countItem(mc, "minecraft:diamond") > 0;
                check("client /give diamond arrived in inventory", got);
            }
            check("no ERROR / ERR OR overlay on the current screen", !errorOverlayVisible(mc));
        }
        if (worldTicks == 220) jeiChecks(mc, true);
        if (worldTicks == 240) {
            ClientGui.grab(mc);
            KeystoneLoader.log("CLIENT-SMOKE screenshot taken (jei recipes)");
        }
        // The backpack phases only run with those converted mods installed (the stage 6 phase follows them).
        boolean sophisticated = hasMod("sophisticatedbackpacks"), travelers = hasMod("travelersbackpack");
        if (worldTicks == 250 && sophisticated) {
            ClientGui.setScreen(mc, null);
            holdItem(mc, "sophisticatedbackpacks", "sophisticatedbackpacks:backpack");
        }
        if (worldTicks == 260 && sophisticated) useHeld(mc, "sophisticatedbackpacks:backpack");
        if (worldTicks == 270 && sophisticated) {
            check("Sophisticated Backpack GUI: " + screenName(mc), hasMod("sophisticatedbackpacks") && screenName(mc).toLowerCase().contains("backpack"));
            ClientGui.grab(mc);
            KeystoneLoader.log("CLIENT-SMOKE screenshot taken (sophisticated backpack)");
        }
        if (worldTicks == 280 && travelers) {
            ClientGui.setScreen(mc, null);
            holdItem(mc, "travelersbackpack", "travelersbackpack:standard");
        }
        if (worldTicks == 290 && travelers) useHeld(mc, "travelersbackpack:standard");
        if (worldTicks == 300 && travelers) {
            check("Traveler's Backpack GUI: " + screenName(mc), hasMod("travelersbackpack") && screenName(mc).toLowerCase().contains("backpack"));
            ClientGui.grab(mc);
            KeystoneLoader.log("CLIENT-SMOKE screenshot taken (travelers backpack)");
        }
        int end = 200;
        if (hasMod("jei")) end = 250;
        if (sophisticated || travelers) end = 320;
        if (end < 230) end = 230;
        end += 40;
        if (worldTicks == end - 36) Stage6ClientSmoke.setUp(mc);
        if (worldTicks == end - 4) Stage6ClientSmoke.check(mc);
        if (StarloomClientSmoke.present() && worldTicks > end) StarloomClientSmoke.tick(mc, worldTicks - end);
        int finishAt = end + (StarloomClientSmoke.present() ? StarloomClientSmoke.TICKS : 0);
        if (worldTicks >= 120) statusPacketChecks(worldTicks, finishAt - 2);
        if (worldTicks == finishAt) finish(mc);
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
            var root = mcEntityModels().bakeLayer(EntityRenderers26.layer(dev.keystone.api.Identifier.parse(typeId)));
            boolean ok = true;
            String missing = "";
            for (String name : required) {
                if (!root.hasChild(name)) { ok = false; missing = name; break; }
            }
            int n = root.getAllParts().size();
            check(label + " custom model baked (" + n + " parts" + (missing.isEmpty() ? "" : ", missing " + missing) + ")", ok && n >= required.length);
        } catch (Throwable t) {
            check(label + " custom model baked: " + t, false);
        }
    }

    private static net.minecraft.client.model.geom.EntityModelSet mcEntityModels() {
        return net.minecraft.client.Minecraft.getInstance().getEntityModels();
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


    private static String screenName(Minecraft mc) {
        return ClientGui.screen(mc) == null ? "none" : ClientGui.screen(mc).getClass().getName();
    }

    private static void jeiChecks(Minecraft mc, boolean openRecipes) {
        if (!hasMod("jei")) return;
        try {
            Class<?> internal = Class.forName("mezz.jei.common.Internal", true, ClientSmoke.class.getClassLoader());
            boolean recipes = (Boolean) internal.getMethod("hasClientRecipes").invoke(null);
            if (!openRecipes) check("JEI has client recipes (sync or fallback)", recipes);
            Object opt = internal.getMethod("getOptionalJeiRuntime").invoke(null);
            boolean present = (Boolean) opt.getClass().getMethod("isPresent").invoke(opt);
            if (!openRecipes) check("JEI runtime present", present);
            if (!present) return;
            Object rt = opt.getClass().getMethod("get").invoke(opt);
            if (!openRecipes) {
                Object overlay = rt.getClass().getMethod("getIngredientListOverlay").invoke(rt);
                boolean shown = (Boolean) overlay.getClass().getMethod("isListDisplayed").invoke(overlay);
                check("JEI ingredient overlay displayed", shown);
                return;
            }
            Object gui = rt.getClass().getMethod("getRecipesGui").invoke(rt);
            Object manager = rt.getClass().getMethod("getRecipeManager").invoke(rt);
            Object lookup = manager.getClass().getMethod("createRecipeCategoryLookup").invoke(manager);
            java.util.stream.Stream<?> stream = (java.util.stream.Stream<?>) lookup.getClass().getMethod("get").invoke(lookup);
            Object first = stream.findFirst().orElse(null);
            if (first == null) { check("JEI recipe types available", false); return; }
            Object type = first.getClass().getMethod("getRecipeType").invoke(first);
            gui.getClass().getMethod("showTypes", java.util.List.class).invoke(gui, java.util.List.of(type));
            KeystoneLoader.log("CLIENT-SMOKE opened JEI recipes GUI for " + type);
        } catch (Throwable t) {
            check("JEI checks: " + t, false);
        }
    }


    private static void tooltipPathChecks(Minecraft mc) {
        try {
            // 26.3 NeoForge mixin adds setComponentTooltipFromElementsForNextFrame.
            // Earlier 26.x (native Keystone only) uses vanilla setTooltipForNextFrame.
            boolean neoTooltip;
            try {
                var method = net.minecraft.client.gui.GuiGraphicsExtractor.class.getMethod(
                        "setComponentTooltipFromElementsForNextFrame",
                        net.minecraft.client.gui.Font.class, java.util.List.class, int.class, int.class,
                        net.minecraft.world.item.ItemStack.class, net.minecraft.resources.Identifier.class);
                check("GuiGraphicsExtractor.setComponentTooltipFromElementsForNextFrame is present", method != null);
                neoTooltip = true;
            } catch (NoSuchMethodException e) {
                var vanilla = net.minecraft.client.gui.GuiGraphicsExtractor.class.getMethod(
                        "setTooltipForNextFrame",
                        net.minecraft.client.gui.Font.class, net.minecraft.world.item.ItemStack.class, int.class, int.class);
                check("GuiGraphicsExtractor.setTooltipForNextFrame(Font, ItemStack, int, int) is present (pre-26.3)", vanilla != null);
                neoTooltip = false;
            }
            for (String id : new String[]{"sophisticatedbackpacks:backpack", "travelersbackpack:standard", "minecraft:diamond"}) {
                var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
                if (item == null || item == net.minecraft.world.item.Items.AIR) continue;
                var stack = new net.minecraft.world.item.ItemStack(item);
                var lines = net.minecraft.client.gui.screens.Screen.getTooltipFromItem(mc, stack);
                var image = stack.getTooltipImage();
                if (neoTooltip) {
                    var comps = net.neoforged.neoforge.client.ClientHooks.gatherTooltipComponents(
                            stack, lines, image, 200, mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight(), mc.font);
                    KeystoneLoader.log("CLIENT-SMOKE tooltip path " + id + ": " + lines.size() + " lines, image=" + image.isPresent()
                            + ", " + comps.size() + " components, factories=" + dev.keystone.compat.neoforge.TooltipFactories.MAP.size());
                    check("tooltip gather for " + id + " did not crash (" + comps.size() + " components, image=" + image.isPresent() + ")", comps != null && !comps.isEmpty());
                } else {
                    KeystoneLoader.log("CLIENT-SMOKE tooltip path " + id + " (vanilla): " + lines.size() + " lines, image=" + image.isPresent());
                    check("tooltip gather for " + id + " did not crash (" + lines.size() + " lines, image=" + image.isPresent() + ")", lines != null && !lines.isEmpty());
                }
            }
        } catch (Throwable t) {
            check("tooltip path: " + t, false);
            t.printStackTrace();
        }
    }

    /** Singleplayer host of a copied dedicated-server world is not automatically op. Grant owner so /give is in the client tree. */
    private static void ensureIntegratedOps(Minecraft mc) {
        MinecraftServer server = mc.getSingleplayerServer();
        if (server == null || mc.player == null) return;
        server.execute(() -> {
            try {
                var list = server.getPlayerList();
                var player = list.getPlayer(mc.player.getUUID());
                if (player == null) return;
                var id = new net.minecraft.server.players.NameAndId(player.getGameProfile());
                boolean owner = server.isSingleplayerOwner(id);
                boolean op = list.isOp(id);
                KeystoneLoader.log("CLIENT-SMOKE integrated perms before op: owner=" + owner + " op=" + op
                        + " profilePerms=" + server.getProfilePermissions(id));
                if (!op) {
                    list.op(id);
                    KeystoneLoader.log("CLIENT-SMOKE op'd " + id.name() + " on the integrated server");
                }
            } catch (Throwable t) {
                KeystoneLoader.log("CLIENT-SMOKE ensureIntegratedOps: " + t);
                t.printStackTrace();
            }
        });
    }

    private static void commandTreeChecks(Minecraft mc) {
        try {
            var connection = mc.getConnection();
            if (connection == null) { check("client connection present for command tree", false); return; }
            var dispatcher = clientCommands(connection);
            boolean hasGive = dispatcher != null && dispatcher.getRoot().getChild("give") != null;
            String perms = String.valueOf(mc.player.permissions());
            int nodes = dispatcher == null ? 0 : dispatcher.getRoot().getChildren().size();
            String names = "";
            if (dispatcher != null) {
                names = dispatcher.getRoot().getChildren().stream()
                        .map(n -> n.getName()).sorted().collect(java.util.stream.Collectors.joining(","));
            }
            KeystoneLoader.log("CLIENT-SMOKE command tree: " + nodes + " root nodes, has /give=" + hasGive + ", permissions=" + perms + " names=" + names);
            check("client command tree has /give (permissions=" + perms + ", " + nodes + " root commands)", hasGive);
            if (hasGive) {
                int before = countItem(mc, "minecraft:diamond");
                connection.sendCommand("give @s minecraft:diamond 1");
                clientGiveSent = true;
                KeystoneLoader.log("CLIENT-SMOKE sent client /give diamond (had " + before + ")");
            }
        } catch (Throwable t) {
            check("command tree: " + t, false);
            t.printStackTrace();
        }
    }

    private static int countItem(Minecraft mc, String id) {
        if (mc.player == null) return 0;
        var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
        int n = 0;
        for (int i = 0; i < mc.player.getInventory().getContainerSize(); i++) {
            var s = mc.player.getInventory().getItem(i);
            if (!s.isEmpty() && s.getItem() == item) n += s.getCount();
        }
        return n;
    }

    private static boolean errorOverlayVisible(Minecraft mc) {
        if (ClientGui.screen(mc) instanceof KeystoneErrorScreen) return true;
        String narr = ClientGui.screen(mc) == null ? "" : ClientGui.screen(mc).getNarrationMessage().getString();
        String compact = narr.replaceAll("\\s+", "").toUpperCase();
        if (compact.contains("ERROR") || narr.toUpperCase().contains("ERR OR")) {
            KeystoneLoader.log("CLIENT-SMOKE possible error overlay in narration: " + narr.replace('\n', ' '));
            return true;
        }
        return false;
    }


    /** 26.3 uses SDL; 26.1 / 26.2 use GLFW. Resolved at runtime so this class loads on both. */
    private static void warpPointer(long window, float ax, float ay) throws Exception {
        try {
            Class<?> sdl = Class.forName("org.lwjgl.sdl.SDLMouse");
            sdl.getMethod("SDL_WarpMouseInWindow", long.class, float.class, float.class).invoke(null, window, ax, ay);
            return;
        } catch (ClassNotFoundException | NoSuchMethodException ignored) {}
        Class<?> glfw = Class.forName("org.lwjgl.glfw.GLFW");
        glfw.getMethod("glfwSetCursorPos", long.class, double.class, double.class).invoke(null, window, (double) ax, (double) ay);
    }

    /** Puts the real cursor at GUI coordinates (SDL + MouseHandler, which JEI reads). */
    private static void cursor(Minecraft mc, double gx, double gy) throws Exception {
        int sc = Math.max(1, mc.getWindow().getGuiScale());
        float ax = (float) (gx * sc), ay = (float) (gy * sc);
        warpPointer(mc.getWindow().handle(), ax, ay);
        for (String n : new String[] {"xpos", "ypos"}) {
            java.lang.reflect.Field f = net.minecraft.client.MouseHandler.class.getDeclaredField(n);
            f.setAccessible(true);
            f.setDouble(mc.mouseHandler, (n.equals("xpos") ? gx : gy) * sc);
        }
    }

    private static void hoverJeiIngredient(Minecraft mc, int t) {
        if (!hasMod("jei")) return;
        try {
            if (jeiHoverAt > 0) {
                if (t == jeiHoverAt + 8) {
                    check("hovered JEI ingredient " + jeiHovered + " without crash", true);
                    ClientGui.grab(mc);
                    KeystoneLoader.log("CLIENT-SMOKE screenshot taken (JEI hover tooltip)");
                }
                return;
            }
            if (!(ClientGui.screen(mc) instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen)) {
                ClientGui.setScreen(mc, new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player));
            }
            Class<?> internal = Class.forName("mezz.jei.common.Internal", true, ClientSmoke.class.getClassLoader());
            Object opt = internal.getMethod("getOptionalJeiRuntime").invoke(null);
            if (!(Boolean) opt.getClass().getMethod("isPresent").invoke(opt)) return;
            Object rt = opt.getClass().getMethod("get").invoke(opt);
            Object overlay = rt.getClass().getMethod("getIngredientListOverlay").invoke(rt);
            if (!(Boolean) overlay.getClass().getMethod("isListDisplayed").invoke(overlay)) return;
            java.util.Optional<?> under = (java.util.Optional<?>) overlay.getClass().getMethod("getIngredientUnderMouse").invoke(overlay);
            if (under != null && under.isPresent()) {
                jeiHoverAt = t;
                Object ing = under.get();
                try { jeiHovered = String.valueOf(ing.getClass().getMethod("getIngredient").invoke(ing)); }
                catch (ReflectiveOperationException e) { jeiHovered = String.valueOf(ing); }
                KeystoneLoader.log("CLIENT-SMOKE cursor is over JEI ingredient " + jeiHovered);
                return;
            }
            int w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();
            if (hoverScanIdx < 0) hoverScanIdx = 0;
            // JEI list is typically on the right of the screen
            int cols = 9, rows = 8;
            int x0 = Math.max(8, w - 160), y0 = 16, dx = 16, dy = 16;
            int total = cols * rows;
            int i = hoverScanIdx++;
            if (i < total) cursor(mc, x0 + (i % cols) * dx + 8, y0 + (i / cols) * dy + 8);
            if (t == 189 && jeiHoverAt < 0) check("found a JEI ingredient under the cursor", false);
        } catch (Throwable e) {
            check("JEI hover: " + e, false);
            e.printStackTrace();
        }
    }

    private static void hoverBackpackInInventory(Minecraft mc, int t) {
        if (!hasMod("sophisticatedbackpacks") && !hasMod("travelersbackpack")) return;
        try {
            if (backpackHoverAt > 0) {
                if (t == backpackHoverAt + 8) {
                    check("hovered backpack " + backpackHovered + " in inventory without crash", true);
                    ClientGui.grab(mc);
                    KeystoneLoader.log("CLIENT-SMOKE screenshot taken (backpack inventory tooltip)");
                }
                return;
            }
            if (!(ClientGui.screen(mc) instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> scr)) {
                ClientGui.setScreen(mc, new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player));
                return;
            }
            int left = fieldInt(scr, "leftPos"), top = fieldInt(scr, "topPos");
            for (var slot : scr.getMenu().slots) {
                String item = slot.getItem().getItem().toString();
                if (!item.contains("backpack")) continue;
                cursor(mc, left + slot.x + 8, top + slot.y + 8);
                backpackHoverAt = t;
                backpackHovered = item + "@slot " + slot.index;
                KeystoneLoader.log("CLIENT-SMOKE cursor is over inventory backpack " + backpackHovered);
                return;
            }
            if (t == 209) check("found a backpack in the inventory to hover", false);
        } catch (Throwable e) {
            check("backpack inventory hover: " + e, false);
            e.printStackTrace();
        }
    }

    private static int fieldInt(Object o, String name) throws Exception {
        for (Class<?> c = o.getClass(); c != null; c = c.getSuperclass()) {
            try {
                java.lang.reflect.Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                return f.getInt(o);
            } catch (NoSuchFieldException ignored) {}
        }
        throw new NoSuchFieldException(name);
    }


    /** Put {@code item} in the player's selected hotbar slot so a later {@link #useHeld} can open it. */
    private static void holdItem(Minecraft mc, String mod, String item) {
        if (!hasMod(mod)) return;
        KeystoneLoader.log("CLIENT-SMOKE hold " + item);
        MinecraftServer srv = mc.getSingleplayerServer();
        if (srv == null) {
            runWorldCommand(mc, "item replace entity @s weapon.mainhand with " + item);
            return;
        }
        var id = mc.player.getUUID();
        srv.execute(() -> {
            var pl = srv.getPlayerList().getPlayer(id);
            if (pl == null) { KeystoneLoader.log("CLIENT-SMOKE hold: no player"); return; }
            var itemObj = net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(Identifier.parse(item));
            if (itemObj == net.minecraft.world.item.Items.AIR) { KeystoneLoader.log("CLIENT-SMOKE unknown item " + item); return; }
            pl.getInventory().setItem(pl.getInventory().getSelectedSlot(), new net.minecraft.world.item.ItemStack(itemObj));
            pl.inventoryMenu.broadcastChanges();
        });
    }

    private static void useHeld(Minecraft mc, String item) {
        try {
            String held = String.valueOf(mc.player.getMainHandItem().getItem());
            KeystoneLoader.log("CLIENT-SMOKE useItem " + item + " (held " + held + " / " + mc.player.getMainHandItem() + ")");
            if (!held.contains(item) && !held.contains(item.substring(item.indexOf(':') + 1))) return;
            mc.gameMode.useItem(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND);
        } catch (Throwable t) {
            KeystoneLoader.log("CLIENT-SMOKE useItem " + item + ": " + t);
        }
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
            var ev = createKeyEvent(key.getValue(), key.getValue(), 0);
            var m = net.minecraft.client.KeyboardHandler.class.getDeclaredMethod("keyPress", long.class, int.class, net.minecraft.client.input.KeyEvent.class);
            m.setAccessible(true);
            long win = mc.getWindow().handle();
            m.invoke(mc.keyboardHandler, win, 1, ev);
            m.invoke(mc.keyboardHandler, win, 0, ev);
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
            // Place beside the player so useItemOn is in reach (absolute -60 is usually too far from spawn).
            var at = pl.blockPosition().offset(1, 0, 0);
            var jar = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(net.minecraft.resources.Identifier.parse("glowberries:glow_jar"));
            pl.level().setBlock(at, jar.defaultBlockState(), 3);
            pl.setShiftKeyDown(sneak);
            var r = pl.gameMode.useItemOn(pl, pl.level(), net.minecraft.world.item.ItemStack.EMPTY, net.minecraft.world.InteractionHand.MAIN_HAND,
                    new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(at), net.minecraft.core.Direction.UP, at, false));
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

    /** Runs a command as the local player on the integrated server, or sends it to a dedicated server. */
    static void checkPublic(String what, boolean ok) { check(what, ok); }
    static void runWorldCommandPublic(Minecraft mc, String command) { runWorldCommand(mc, command); }
    static int clientGlowStatPublic(String field) { return clientGlowStat(field); }
    static boolean hasModPublic(String id) { return hasMod(id); }

    private static void runWorldCommand(Minecraft mc, String command) {
        MinecraftServer srv = mc.getSingleplayerServer();
        if (srv != null) {
            var id = mc.player.getUUID();
            srv.execute(() -> {
                var pl = srv.getPlayerList().getPlayer(id);
                if (pl == null) return;
                srv.getCommands().performPrefixedCommand(pl.createCommandSourceStack().withPermission(net.minecraft.server.permissions.PermissionSet.ALL_PERMISSIONS), command);
            });
            return;
        }
        var connection = mc.getConnection();
        if (connection == null) {
            KeystoneLoader.log("CLIENT-SMOKE no connection to send /" + command);
            return;
        }
        connection.sendCommand(command);
    }

    private static void finish(Minecraft mc) {
        KeystoneLoader.log("CLIENT-SMOKE result: " + (failures == 0 ? "ALL PASSED" : failures + " FAILURE(S)"));
        // -Dkeystone.clientSmokeHold=<seconds> keeps a successful window open so a visible run can be watched.
        int hold = failures == 0 ? Integer.getInteger("keystone.clientSmokeHold", 0) : 0;
        if (hold > 0) {
            KeystoneLoader.log("CLIENT-SMOKE holding window open for " + hold + "s");
            try { Thread.sleep(hold * 1000L); } catch (InterruptedException ie) { Thread.currentThread().interrupt(); }
        }
        if (failures != 0) System.exit(1);
        mc.stop();
    }
    /** 26.1–26.3: {@code connection.getCommands()}; 26.4+: {@code connection.commandSuggestions().dispatcher}. */
    @SuppressWarnings("unchecked")
    private static com.mojang.brigadier.CommandDispatcher<?> clientCommands(net.minecraft.client.multiplayer.ClientPacketListener conn) throws Exception {
        try {
            return (com.mojang.brigadier.CommandDispatcher<?>) conn.getClass().getMethod("getCommands").invoke(conn);
        } catch (NoSuchMethodException ignored) {
            Object box = conn.getClass().getMethod("commandSuggestions").invoke(conn);
            if (box == null) return null;
            Class<?> c = box.getClass();
            while (c != null && c != Object.class) {
                try {
                    var f = c.getDeclaredField("dispatcher");
                    f.setAccessible(true);
                    return (com.mojang.brigadier.CommandDispatcher<?>) f.get(box);
                } catch (NoSuchFieldException e) { c = c.getSuperclass(); }
            }
            return null;
        }
    }

    /** 26.1–26.3: {@code KeyEvent(int, int, int)}; 26.4+: {@code KeyEvent(int, int, int, boolean)}. */
    private static net.minecraft.client.input.KeyEvent createKeyEvent(int key, int scancode, int mods) throws Exception {
        try {
            return net.minecraft.client.input.KeyEvent.class
                    .getConstructor(int.class, int.class, int.class, boolean.class)
                    .newInstance(key, scancode, mods, false);
        } catch (NoSuchMethodException ignored) {
            return net.minecraft.client.input.KeyEvent.class
                    .getConstructor(int.class, int.class, int.class)
                    .newInstance(key, scancode, mods);
        }
    }

}
