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

    private static int onboardingTicks; private static boolean onboardingSeen;
    private ClientSmoke() {}

    private static void check(String what, boolean ok) { if (!ok) failures++; KeystoneLoader.log("CLIENT-SMOKE " + (ok ? "PASS " : "FAIL ") + what); }

    static void tick(Minecraft mc) {
        if (!onboardingSeen) { // first-boot screen (mods' mixins into its widgets must not crash)
            if (mc.gui.screen() instanceof net.minecraft.client.gui.screens.AccessibilityOnboardingScreen) {
                if (++onboardingTicks == 40) { onboardingSeen = true; check("accessibility onboarding screen opened and rendered", true); mc.gui.screen().onClose(); }
                return;
            }
            if (mc.gui.screen() instanceof TitleScreen) { onboardingSeen = true; if (Boolean.getBoolean("keystone.clientSmokeOnboarding")) check("accessibility onboarding screen opened", false); }
        }
        if (++allTicks % 200 == 1) KeystoneLoader.log("CLIENT-SMOKE tick " + allTicks + " screen=" + (mc.gui.screen() == null ? "none" : mc.gui.screen().getClass().getSimpleName()));
        if (mc.gui.screen() instanceof net.minecraft.client.gui.screens.DisconnectedScreen ds) {
            if (++otherTicks == 40) {
                KeystoneLoader.log("CLIENT-SMOKE disconnect screen: " + ds.getTitle().getString() + " / " + mc.gui.screen().getNarrationMessage().getString().replace('\n', ' '));
                Screenshot.grab(mc, false);
                KeystoneLoader.log("CLIENT-SMOKE screenshot taken (disconnect)");
                check("player stayed connected (no disconnect)", false);
            }
            if (otherTicks == 60) finish(mc);
            return;
        }
        if (otherTicks >= 70 && mc.gui.screen() instanceof ModsScreen) {
            if (++otherTicks == 110) { Screenshot.grab(mc, false); KeystoneLoader.log("CLIENT-SMOKE screenshot taken (mods screen, failed mod)"); }
            if (otherTicks == 130) finish(mc);
            return;
        }
        if (mc.gui.screen() instanceof KeystoneErrorScreen es) {
            if (++otherTicks == 60) { Screenshot.grab(mc, false); KeystoneLoader.log("CLIENT-SMOKE screenshot taken (error screen): " + KeystoneLoader.failures().get(0).reason()); }
            if (otherTicks == 70) { ModsScreen ms = new ModsScreen(es); for (KeystoneLoader.Failure f : KeystoneLoader.failures()) ms.select(f.modId()); mc.gui.setScreen(ms); }
            return;
        }
        if (mc.player == null && !Boolean.getBoolean("keystone.clientSmokeWorld") && (titleTicks > 0 || mc.gui.screen() instanceof TitleScreen)) {
            if (++titleTicks == 100) {
                check("title screen reached; lang item.glowberries.glow_pie = '" + I18n.get("item.glowberries.glow_pie") + "'",
                        I18n.get("item.glowberries.glow_pie").equals("Glow Pie"));
                Screenshot.grab(mc, false);
                KeystoneLoader.log("CLIENT-SMOKE screenshot taken (title)");
            }
            if (titleTicks == 110) {
                ModsScreen ms = new ModsScreen(mc.gui.screen());
                ms.select(System.getProperty("keystone.clientSmokeMod", "glowberries"));
                mc.gui.setScreen(ms);
            }
            if (titleTicks == 150) { Screenshot.grab(mc, false); KeystoneLoader.log("CLIENT-SMOKE screenshot taken (mods screen)"); }
            if (titleTicks == 170) finish(mc);
            return;
        }
        if (mc.player == null || mc.level == null) {
            // World smoke joins through vanilla --quickPlaySingleplayer, not by clicking the title screen.
            // If resource reload fails, vanilla drops the player on TitleScreen and this used to hang forever.
            if (Boolean.getBoolean("keystone.clientSmokeWorld") && mc.gui.screen() instanceof TitleScreen) {
                if (++titleTicks == 100) {
                    KeystoneLoader.log("CLIENT-SMOKE Quick Play did not join a world (still on TitleScreen after resource load)");
                    Screenshot.grab(mc, false);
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
            for (String c : withPython(new String[]{"time set noon", "gamemode creative", "clear", "glow",
                    "give @s glowberries:glow_lamp 16", "give @s minecraft:glow_berries 8",
                    "tp @s ~ ~ ~ -90 15", "setblock ~3 ~ ~ glowberries:glow_lamp", "setblock ~3 ~1 ~ glowberries:glow_lamp",
                    "setblock ~3 ~ ~1 glowberries:glow_lamp"})) {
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
        if (worldTicks == 120) {
            if (!REMOTE) check("Keystone handshake passed (integrated server)", Net26.HANDSHAKES_PASSED.get() > 0);
            String st = null;
            try { st = (String) Class.forName("com.example.glowberries.GlowBerriesClient", true, ClientSmoke.class.getClassLoader()).getField("lastStatus").get(null); }
            catch (ReflectiveOperationException e) { st = e.toString(); }
            check("network round trip ping -> status: '" + st + "'", "pong: hello from the client".equals(st));
            check("client brand is '" + net.minecraft.client.ClientBrandRetriever.getClientModName() + "'", "keystone".equals(net.minecraft.client.ClientBrandRetriever.getClientModName()));
            check("lang item.glowberries.glow_pie = '" + I18n.get("item.glowberries.glow_pie") + "'", I18n.get("item.glowberries.glow_pie").equals("Glow Pie"));
            check("lang block.glowberries.glow_lamp = '" + I18n.get("block.glowberries.glow_lamp") + "'", I18n.get("block.glowberries.glow_lamp").equals("Glow Lamp"));
            pythonClientChecks();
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
            Screenshot.grab(mc, false);
            KeystoneLoader.log("CLIENT-SMOKE screenshot taken (world)");
        }
        if (worldTicks == 140) {
            mc.gui.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player));
            KeystoneLoader.log("CLIENT-SMOKE opened inventory");
        }
        if (worldTicks == 170) {
            boolean inv = mc.gui.screen() instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
            check("inventory screen is open (" + screenName(mc) + ")", inv);
            Screenshot.grab(mc, false);
            KeystoneLoader.log("CLIENT-SMOKE screenshot taken (inventory)");
            jeiChecks(mc, false);
        }
        if (worldTicks == 180) jeiChecks(mc, true);
        if (worldTicks == 200) {
            Screenshot.grab(mc, false);
            KeystoneLoader.log("CLIENT-SMOKE screenshot taken (jei recipes)");
        }
        if (worldTicks == 210) {
            mc.gui.setScreen(null);
            holdItem(mc, "sophisticatedbackpacks", "sophisticatedbackpacks:backpack");
        }
        if (worldTicks == 220) useHeld(mc, "sophisticatedbackpacks:backpack");
        if (worldTicks == 230) {
            check("Sophisticated Backpack GUI: " + screenName(mc), hasMod("sophisticatedbackpacks") && screenName(mc).toLowerCase().contains("backpack"));
            Screenshot.grab(mc, false);
            KeystoneLoader.log("CLIENT-SMOKE screenshot taken (sophisticated backpack)");
        }
        if (worldTicks == 240) {
            mc.gui.setScreen(null);
            holdItem(mc, "travelersbackpack", "travelersbackpack:standard");
        }
        if (worldTicks == 250) useHeld(mc, "travelersbackpack:standard");
        if (worldTicks == 260) {
            check("Traveler's Backpack GUI: " + screenName(mc), hasMod("travelersbackpack") && screenName(mc).toLowerCase().contains("backpack"));
            Screenshot.grab(mc, false);
            KeystoneLoader.log("CLIENT-SMOKE screenshot taken (travelers backpack)");
        }
        int end = 200;
        if (hasMod("jei")) end = 210;
        if (hasMod("sophisticatedbackpacks") || hasMod("travelersbackpack")) end = 280;
        if (worldTicks == end) finish(mc);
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
        return hasMod("pythonberries") ? new String[]{"glowberries:glow_pie", "glowberries:glow_lamp", "pythonberries:python_pie", "pythonberries:snake_lamp"}
                : new String[]{"glowberries:glow_pie", "glowberries:glow_lamp"};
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

    private static String screenName(Minecraft mc) {
        return mc.gui.screen() == null ? "none" : mc.gui.screen().getClass().getName();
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


    /** Runs a command as the local player on the integrated server, or sends it to a dedicated server. */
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
        mc.stop();
    }
}
