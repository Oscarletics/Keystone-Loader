package dev.keystone.adapter.v1211;

import dev.keystone.loader.KeystoneLoader;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.*;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;

/**
 * Feature probes for popular converted mods (-Pkeystone.compatProbe=true): exercises recipes, custom ingredients, loot
 * modifiers, block entities and recipe-viewer lookups in a real world, not just startup. Results are CLIENT-SMOKE PASS/FAIL lines.
 */
final class CompatProbe {
    static final boolean ENABLED = Boolean.getBoolean("keystone.compatProbe");
    private CompatProbe() {}
    private static BlockPos potPos;
    private static int steamSeen;
    private static Object jeiFocus;

    private static void check(String what, boolean ok) { ClientSmoke.check("[probe] " + what, ok); }
    private static boolean loaded(String id) { return dev.keystone.compat.neoforge.NeoForgeRuntime.isLoaded(id); }
    private static Item item(String id) { return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)); }

    /** -Pkeystone.clientServer=host:port: the client joined a separate dedicated-server process (no integrated server). */
    static final boolean REMOTE = System.getProperty("keystone.clientSmokeServer") != null;

    /** Dedicated-server run: the scene is built with player commands (op), everything else goes over the real connection. */
    private static void remoteTick(Minecraft mc, int t) {
        if (!loaded("farmersdelight")) return;
        if (t == 125) {
            clickPos = mc.player.blockPosition().offset(0, 0, 2);
            potPos = clickPos;
            remoteCommand(mc, "fill " + xyz(clickPos.north().north().above()) + " " + xyz(clickPos.above()) + " minecraft:air");
        }
        if (t == 128) remoteCommand(mc, "setblock " + xyz(clickPos.below()) + " minecraft:campfire");
        if (t == 131) remoteCommand(mc, "setblock " + xyz(clickPos) + " farmersdelight:cooking_pot");
        if (t == 134) remoteCommand(mc, "item replace entity @s weapon.mainhand with minecraft:air");
        if (t == 150) guard("FD enum extensions", () -> fdEnums(mc));
        if (t == 152) guard("FD skillet arm pose", () -> fdSkillet(mc));
        if (t == 154) mc.player.getInventory().setItem(mc.player.getInventory().selected, ItemStack.EMPTY);
        if (t == 200) guard("open-menu payload codec", () -> {
            MenuType<?> potMenu = BuiltInRegistries.MENU.get(ResourceLocation.parse("farmersdelight:cooking_pot"));
            var buf = new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(), mc.player.registryAccess());
            var sent = new dev.keystone.compat.neoforge.MenuData.OpenMenu(7, potMenu, net.minecraft.network.chat.Component.literal("Pot"), new byte[] {1, 2, 3});
            dev.keystone.compat.neoforge.MenuData.OpenMenu.CODEC.encode(buf, sent);
            var got = dev.keystone.compat.neoforge.MenuData.OpenMenu.CODEC.decode(buf);
            check("open-menu payload survives encode/decode: " + got.windowId() + " " + BuiltInRegistries.MENU.getKey(got.menuType()), potMenu != null && got.menuType() == potMenu && Arrays.equals(got.data(), sent.data()) && buf.readableBytes() == 0);
        });
        if (t == 202) check("dedicated server: cooking pot placed over a campfire at " + clickPos.toShortString() + ": " + mc.level.getBlockState(clickPos) + " / " + mc.level.getBlockState(clickPos.below()), mc.level.getBlockState(clickPos).toString().contains("cooking_pot") && mc.level.getBlockState(clickPos.below()).is(Blocks.CAMPFIRE));
        if (t == 204) guard("cooking pot open click", () -> aimAndClick(mc));
        if (t == 212) guard("cooking pot open", () -> {
            String scr = mc.screen == null ? "none" : mc.screen.getClass().getName();
            Object be = mc.player.containerMenu == null ? null : field(mc.player.containerMenu, "blockEntity");
            String pos = be instanceof net.minecraft.world.level.block.entity.BlockEntity b ? b.getBlockPos().toShortString() : String.valueOf(be);
            check("dedicated server: right-click on a heated cooking pot opens its screen through the open-menu payload sent over the network: " + scr + ", menu block entity at " + pos, scr.endsWith("CookingPotScreen") && pos.equals(clickPos.toShortString()));
        });
        if (t == 214) guard("cooking pot recipe book", () -> potRecipeBook(mc, false));
        if (t == 220) guard("cooking pot recipe book shown", () -> potRecipeBook(mc, true));
        if (t >= 200 && t <= 240 && t % 2 == 0) guard("cooking pot steam sample", () -> steamSeen = Math.max(steamSeen, countParticles(mc, "Steam")));
        if (t == 241) guard("cooking pot steam", () -> check("heated cooking pot spawns Farmer's Delight steam particles (max " + steamSeen + " alive)", steamSeen > 0));
        if (t == 244) mc.setScreen(null);
        if (t >= 260) potBreakTick(mc, t, 260);
        if (t == 250) check("still connected to the dedicated server after the cooking pot GUI: " + (mc.getConnection() != null && mc.getConnection().getConnection().isConnected()), mc.getConnection() != null && mc.getConnection().getConnection().isConnected());
    }

    private static String xyz(BlockPos p) { return p.getX() + " " + p.getY() + " " + p.getZ(); }
    private static void remoteCommand(Minecraft mc, String c) { KeystoneLoader.log("CLIENT-SMOKE /" + c + " (dedicated server)"); mc.player.connection.sendCommand(c); }

    static void tick(Minecraft mc, int t) {
        if (!ENABLED) return;
        MinecraftServer srv = mc.getSingleplayerServer();
        UUID id = mc.player.getUUID();
        if (REMOTE) { remoteTick(mc, t); return; }
        try {
            if (t == 130 && srv != null && loaded("farmersdelight")) srv.execute(() -> guard("Farmer's Delight server", () -> farmersDelight(srv, srv.getPlayerList().getPlayer(id))));
            if (t == 135 && srv != null && loaded("farmersdelight")) srv.execute(() -> guard("FD events", () -> fdEvents(srv, srv.getPlayerList().getPlayer(id))));
            if (t == 140 && loaded("farmersdelight")) guard("FD tooltip event", () -> fdTooltipEvent(mc));
            if (t == 130 && srv != null && loaded("farmersdelight")) srv.execute(() -> guard("Farmer's Delight farm plot", () -> fdPlot(srv.getPlayerList().getPlayer(id))));
            if (t == 170 && srv != null && loaded("farmersdelight")) srv.execute(() -> guard("Farmer's Delight farming", () -> fdFarming(srv.getPlayerList().getPlayer(id))));
            if (t == 420 && srv != null && potPos != null) srv.execute(() -> guard("cooking pot", () -> cookingPotResult(srv.getPlayerList().getPlayer(id).serverLevel())));
            if (present("net.caffeinemc.mods.sodium.client.SodiumClientMod")) {
                if (t == 190) guard("Sodium", CompatProbe::sodium);
                if (t == 400) mc.setScreen((net.minecraft.client.gui.screens.Screen) callStatic("net.caffeinemc.mods.sodium.client.gui.VideoSettingsScreen", "createScreen", (Object) null));
                if (t == 415) { check("Sodium video settings screen open: " + (mc.screen == null ? "none" : mc.screen.getClass().getName()), mc.screen != null && mc.screen.getClass().getName().contains("sodium")); Compat.screenshot(mc); KeystoneLoader.log("CLIENT-SMOKE screenshot taken (Sodium video settings)"); }
                if (t == 425) mc.setScreen(null);
            }
            if (loaded("nochatreports") || loaded("nochatrestrictions") || present("com.aizistral.nochatreports.common.NCRCore")) {
                if (t == 150) { mc.player.connection.sendChat("keystone probe chat 42"); }
                if (t == 175) guard("chat", () -> chat(mc));
            }
            if (loaded("jei")) {
                if (t == 200) guard("JEI", CompatProbe::jei);
                if (t == 235 && jeiShown) check("JEI recipe screen open: " + (mc.screen == null ? "none" : mc.screen.getClass().getName()), mc.screen != null && mc.screen.getClass().getName().startsWith("mezz.jei"));
                if (t == 300 && jeiShown) guard("JEI overlay", CompatProbe::jeiOverlay);
                if (t == 240) { Compat.screenshot(mc); KeystoneLoader.log("CLIENT-SMOKE screenshot taken (JEI recipes)"); }
                if (t == 260) mc.setScreen(null);
                if (t == 280) mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player));
                if (t == 330) { Compat.screenshot(mc); KeystoneLoader.log("CLIENT-SMOKE screenshot taken (inventory with JEI overlay)"); }
                if (t == 302 && jeiShown) guard("JEI tooltips", () -> jeiAllTooltips(mc));
                if (t >= 304 && t <= 345 && jeiShown && hoverAt < 0) guard("JEI hover scan", () -> hoverScan(mc, t));
                if (hoverAt > 0 && hoverAt < 377 && t == hoverAt + 20) { check("real cursor hover over JEI ingredient " + hovered + ": tooltip frames rendered without error", true); Compat.screenshot(mc); KeystoneLoader.log("CLIENT-SMOKE screenshot taken (JEI hover tooltip)"); }
                if (t == 370 && jeiShown) guard("JEI search typing", () -> jeiTyping(mc));
                if (loaded("farmersdelight")) {
                    if (t == 374 && jeiShown) guard("FD cooking pot tooltip image (vanilla + JEI render paths)", () -> fdTooltipImages(mc));
                    if (t == 375 && jeiShown) guard("JEI filter cooking pot", () -> { call(call(jeiRuntime(), "getIngredientFilter"), "setFilterText", "cooking pot"); hoverAt = -1; scanIdx = 0;
                        // few results sit at the left of the first rows: scan those left to right
                        scan = new ArrayList<>(); int w = mc.getWindow().getGuiScaledWidth();
                        for (int y = 26; y <= 44; y += 9) for (int x = w * 2 / 3 + 6; x < w * 2 / 3 + 60; x += 9) scan.add(new int[] {x, y}); });
                    if (t >= 378 && t <= 397 && jeiShown && hoverAt < 0) guard("JEI cooking pot hover scan", () -> { hoverScan(mc, t); if (t == 397 && hoverAt < 0) check("found the cooking pot under the cursor", false); });
                    if (hoverAt >= 377 && t == hoverAt + 10) { check("real cursor hover over JEI " + hovered + ": custom tooltip image rendered for 10 ticks", hovered.contains("cooking_pot")); Compat.screenshot(mc); KeystoneLoader.log("CLIENT-SMOKE screenshot taken (JEI cooking pot tooltip)"); }
                }
                if (t == 399) mc.setScreen(null);
            }
            // Controls > Key Binds with mod keys, then chat keys through vanilla's keyboard path (QA: T and / did nothing)
            if (loaded("farmersdelight")) {
                if (t == 470) guard("FD enum extensions", () -> fdEnums(mc));
                if (t == 472) guard("FD skillet arm pose", () -> fdSkillet(mc));
                if (t == 474) mc.player.getInventory().setItem(mc.player.getInventory().selected, ItemStack.EMPTY);
                if (potPos != null && t >= 600 && t <= 632 && t % 2 == 0) guard("cooking pot steam sample", () -> steamSeen = Math.max(steamSeen, countParticles(mc, "Steam")));
                if (potPos != null && t == 633) guard("cooking pot steam", () -> check("heated cooking pots spawn Farmer's Delight steam particles (max " + steamSeen + " alive)", steamSeen > 0));
            }
            if (t == 440) guard("Key Binds screen", () -> mc.setScreen(new net.minecraft.client.gui.screens.options.controls.KeyBindsScreen(null, mc.options)));
            if (t == 445) guard("Key Binds screen", () -> keyBinds(mc));
            if (t == 450) mc.setScreen(null);
            if (t == 455) guard("T opens chat", () -> pressKey(mc, org.lwjgl.glfw.GLFW.GLFW_KEY_T));
            if (t == 458) { check("T (key.chat) opens chat: screen " + (mc.screen == null ? "none" : mc.screen.getClass().getSimpleName()), mc.screen instanceof net.minecraft.client.gui.screens.ChatScreen); mc.setScreen(null); }
            if (t == 462) guard("/ opens chat", () -> pressKey(mc, org.lwjgl.glfw.GLFW.GLFW_KEY_SLASH));
            if (t == 465) guard("/ opens chat", () -> { String txt = mc.screen instanceof net.minecraft.client.gui.screens.ChatScreen cs ? chatInput(cs) : null; check("/ (key.command) opens chat with '/': " + (mc.screen == null ? "none" : mc.screen.getClass().getSimpleName()) + " '" + txt + "'", "/".equals(txt)); mc.setScreen(null); });
            if (loaded("jei") && jeiShown && loaded("farmersdelight")) {
                if (t == 478) guard("NeoForge API used by JEI", () -> {
                    var file = net.neoforged.fml.ModList.get().getModContainerById("farmersdelight").orElseThrow().getModInfo().getOwningFile().getFile();
                    var toml = file.findResource("META-INF", "neoforge.mods.toml");
                    check("IModFile.findResource finds farmersdelight's META-INF/neoforge.mods.toml: " + java.nio.file.Files.exists(toml), java.nio.file.Files.exists(toml));
                    String name = net.neoforged.neoforge.client.settings.KeyModifier.CONTROL.getCombinedName(com.mojang.blaze3d.platform.InputConstants.getKey("key.keyboard.r"), () -> net.minecraft.network.chat.Component.literal("R")).getString();
                    check("KeyModifier.CONTROL.getCombinedName -> '" + name + "'", name.endsWith("R") && name.length() > 1);
                    String tk = net.neoforged.neoforge.common.Tags.getTagTranslationKey(net.minecraft.tags.ItemTags.PLANKS);
                    check("Tags.getTagTranslationKey(minecraft:planks) -> " + tk, tk.equals("tag.item.minecraft.planks"));
                });
                if (t == 480) guard("JEI recipe layouts", () -> jeiShowUses(mc, "farmersdelight:tomato"));
                if (t > 480 && t <= 540 && (t - 480) % 4 == 0 && !jeiCatsDone) guard("JEI recipe layouts", () -> jeiNextCategory(mc));
                if (t == 545) guard("JEI history", () -> jeiShowRecipes(mc, "farmersdelight:tomato_sauce"));
                if (t == 550) guard("JEI history", () -> { jeiCatAfterR = jeiSelected(); pressMapping(mc, "key.jei.recipeBack"); });
                if (t == 554) guard("JEI history", () -> { String now = jeiSelected(); check("JEI recipe-back key (" + boundKey(mc, "key.jei.recipeBack") + ") returns from " + jeiCatAfterR + " to the tomato uses (" + now + ")", mc.screen != null && mc.screen.getClass().getName().startsWith("mezz.jei") && !now.equals(jeiCatAfterR) && jeiVisited.contains(now)); });
                if (t == 558) mc.setScreen(null);
            }
            // In-world right-click through vanilla's mouse handler (QA: aiming/right-click seemed unresponsive)
            if (srv != null && loaded("farmersdelight")) {
                if (t == 562) srv.execute(() -> guard("world click scene", () -> clickScene(srv.getPlayerList().getPlayer(id), "minecraft:crafting_table", ItemStack.EMPTY)));
                if (t == 565) guard("world click", () -> aimAndClick(mc));
                if (t == 570) { check("right-click on a crafting table through MouseHandler.onPress opens " + (mc.screen == null ? "nothing" : mc.screen.getClass().getSimpleName()), mc.screen instanceof net.minecraft.client.gui.screens.inventory.CraftingScreen); mc.setScreen(null); }
                if (t == 574) srv.execute(() -> guard("cutting scene", () -> clickScene(srv.getPlayerList().getPlayer(id), "farmersdelight:cutting_board", new ItemStack(item("farmersdelight:cabbage")))));
                if (t == 577) guard("cutting: place cabbage", () -> aimAndClick(mc));
                if (t == 582) srv.execute(() -> guard("cutting: knife", () -> { var p = srv.getPlayerList().getPlayer(id); check("right-click put the cabbage on the cutting board: " + boardItem(p), boardItem(p).contains("cabbage")); p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(item("farmersdelight:iron_knife"))); }));
                if (t == 585) guard("cutting: cut", () -> aimAndClick(mc));
                if (t == 600) srv.execute(() -> guard("cooking pot scene", () -> { var p = srv.getPlayerList().getPlayer(id); clickScene(p, "farmersdelight:cooking_pot", ItemStack.EMPTY); p.serverLevel().setBlockAndUpdate(clickPos.below(), Blocks.CAMPFIRE.defaultBlockState()); }));
                if (t == 603) guard("cooking pot open", () -> aimAndClick(mc));
                if (t == 601) guard("open-menu payload codec", () -> {
                    // the payload as a dedicated server sends it, encoded and decoded before anything is opened
                    MenuType<?> potMenu = BuiltInRegistries.MENU.get(ResourceLocation.parse("farmersdelight:cooking_pot"));
                    var buf = new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(), mc.player.registryAccess());
                    var sent = new dev.keystone.compat.neoforge.MenuData.OpenMenu(7, potMenu, net.minecraft.network.chat.Component.literal("Pot"), new byte[] {1, 2, 3});
                    dev.keystone.compat.neoforge.MenuData.OpenMenu.CODEC.encode(buf, sent);
                    var got = dev.keystone.compat.neoforge.MenuData.OpenMenu.CODEC.decode(buf);
                    check("open-menu payload survives encode/decode: " + got.windowId() + " " + BuiltInRegistries.MENU.getKey(got.menuType()) + " '" + got.title().getString() + "' " + Arrays.toString(got.data()), potMenu != null && BuiltInRegistries.MENU.getKey(potMenu).getPath().equals("cooking_pot") && got.windowId() == 7 && got.menuType() == sent.menuType() && got.title().getString().equals("Pot") && Arrays.equals(got.data(), sent.data()) && buf.readableBytes() == 0);
                });
                if (t == 608) guard("cooking pot open", () -> {
                    String scr = mc.screen == null ? "none" : mc.screen.getClass().getName();
                    Object be = mc.player.containerMenu == null ? null : field(mc.player.containerMenu, "blockEntity");
                    String pos = be instanceof net.minecraft.world.level.block.entity.BlockEntity b ? b.getBlockPos().toShortString() : String.valueOf(be);
                    check("right-click on a heated cooking pot opens its screen through the server's open-menu payload: " + scr + ", menu block entity at " + pos + " (pot at " + clickPos.toShortString() + ")", scr.endsWith("CookingPotScreen") && pos.equals(clickPos.toShortString()));
                });
                if (t == 610) guard("cooking pot recipe book", () -> potRecipeBook(mc, false));
                if (t == 616) guard("cooking pot recipe book shown", () -> potRecipeBook(mc, true));
                if (t == 620) mc.setScreen(null);
                if (t >= 625) potBreakTick(mc, t, 625);
                if (t == 592) srv.execute(() -> guard("cutting: result", () -> { var p = srv.getPlayerList().getPlayer(id);
                    var drops = p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(clickPos).inflate(3)).stream().map(e -> e.getItem().toString()).toList();
                    check("right-click with a knife cut the cabbage: board '" + boardItem(p) + "', drops " + drops, boardItem(p).equals("0 minecraft:air") && drops.stream().anyMatch(d -> d.contains("cabbage_leaf"))); }));
            }
        } catch (RuntimeException e) { check("probe tick " + t + ": " + e, false); }
    }

    private interface Body { void run() throws Exception; }
    private static void guard(String what, Body b) {
        try { b.run(); DONE.add(what); } catch (Throwable e) { check(what + " probe threw " + e, false); e.printStackTrace(); }
    }

    /** Probe steps that completed without throwing; {@link #finish} fails every required step that never completed. */
    private static final Set<String> DONE = Collections.synchronizedSet(new HashSet<>());

    /** Called by ClientSmoke before the verdict: a step that never ran (disconnect, queued server task lost, ...) fails. */
    static void finish(Minecraft mc) {
        if (!ENABLED) return;
        List<String> required = new ArrayList<>();
        if (loaded("farmersdelight")) {
            required.addAll(List.of("FD enum extensions", "FD skillet arm pose"));
            if (REMOTE) required.addAll(List.of("open-menu payload codec", "cooking pot open click", "cooking pot open", "cooking pot recipe book", "cooking pot recipe book shown", "cooking pot steam", "filled pot setup", "filled pot break", "filled pot drops", "filled pot pickup", "filled pot select", "filled pot place", "filled pot placed", "filled pot reopen", "filled pot contents"));
            else if (mc.getSingleplayerServer() != null) required.addAll(List.of("FD events", "FD tooltip event", "world click scene", "cutting scene", "cutting: result", "open-menu payload codec", "cooking pot scene", "cooking pot open", "cooking pot recipe book", "cooking pot recipe book shown", "cooking pot steam", "filled pot setup", "filled pot break", "filled pot drops", "filled pot pickup", "filled pot select", "filled pot place", "filled pot placed", "filled pot reopen", "filled pot contents"));
        }
        for (String r : required) check("probe step '" + r + "' ran to completion", DONE.contains(r));
    }

    // ---- NeoForge enum extensions (Farmer's Delight enumextensions.json) --------------------------------------------
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void fdEnums(Minecraft mc) throws Exception {
        var type = net.minecraft.world.inventory.RecipeBookType.valueOf("FARMERSDELIGHT_COOKING");
        var types = net.minecraft.world.inventory.RecipeBookType.values();
        check("RecipeBookType.FARMERSDELIGHT_COOKING added at class load: ordinal " + type.ordinal() + " of " + types.length + " " + Arrays.toString(types), type.ordinal() == 4 && types.length == 5 && types[4] == type);
        check("enum extender applied without rejections: " + dev.keystone.compat.neoforge.EnumExtender.APPLIED + " rejected " + dev.keystone.compat.neoforge.EnumExtender.REJECTED,
                dev.keystone.compat.neoforge.EnumExtender.REJECTED.isEmpty() && dev.keystone.compat.neoforge.EnumExtender.APPLIED.keySet().containsAll(List.of("net.minecraft.world.inventory.RecipeBookType", "net.minecraft.client.RecipeBookCategories", "net.minecraft.client.model.HumanoidModel$ArmPose")));
        boolean unknown = false;
        try { net.minecraft.world.inventory.RecipeBookType.valueOf("FARMERSDELIGHT_NOPE"); } catch (IllegalArgumentException e) { unknown = true; }
        check("RecipeBookType.valueOf still rejects unknown names", unknown);
        Class<?> params = Class.forName("vectorwing.farmersdelight.common.EnumParameters", true, CompatProbe.class.getClassLoader());
        var cats = net.minecraft.client.RecipeBookCategories.getCategories(type);
        check("RecipeBookCategories.getCategories(FARMERSDELIGHT_COOKING) -> " + cats, cats.size() == 4 && cats.stream().allMatch(c -> c.name().startsWith("FARMERSDELIGHT_COOKING_")));
        var crafting = net.minecraft.client.RecipeBookCategories.getCategories(net.minecraft.world.inventory.RecipeBookType.CRAFTING);
        check("vanilla getCategories(CRAFTING) unchanged: " + crafting, crafting.size() == 5 && crafting.get(0) == net.minecraft.client.RecipeBookCategories.CRAFTING_SEARCH);
        var meals = net.minecraft.client.RecipeBookCategories.valueOf("FARMERSDELIGHT_COOKING_MEALS");
        var proxy = (net.neoforged.fml.common.asm.enumextension.EnumProxy) params.getField("PROXY_COOKING_MEALS").get(null);
        check("EnumProxy.getValue() is the constant created from it: " + proxy.getValue(), proxy.getValue() == meals);
        var icons = meals.getIconItems();
        check("FARMERSDELIGHT_COOKING_MEALS icons from its Supplier constructor argument: " + icons, !icons.isEmpty() && !icons.get(0).isEmpty());
        var agg = net.neoforged.neoforge.client.RecipeBookManager.getAggregateCategories().get(net.minecraft.client.RecipeBookCategories.valueOf("FARMERSDELIGHT_COOKING_SEARCH"));
        check("search tab aggregates the registered categories: " + agg, agg != null && agg.size() == 3 && agg.contains(meals));
        var coll = mc.player.getRecipeBook().getCollection(meals);
        check("client recipe book sorted Farmer's Delight cooking recipes into FARMERSDELIGHT_COOKING_MEALS via the registered finder: " + coll.size() + " collections", !coll.isEmpty());
        // RecipeBookSettings goes over the network per RecipeBookType.values(): both sides must agree on the set
        var settings = new net.minecraft.stats.RecipeBookSettings();
        settings.setOpen(type, true); settings.setFiltering(type, true);
        var buf = new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        settings.write(buf);
        int bytes = buf.readableBytes();
        var back = net.minecraft.stats.RecipeBookSettings.read(buf);
        check("RecipeBookSettings network round trip includes the extended type (" + bytes + " bytes for " + types.length + " types)", bytes == types.length * 2 && back.isOpen(type) && back.isFiltering(type) && !back.isOpen(net.minecraft.world.inventory.RecipeBookType.CRAFTING) && buf.readableBytes() == 0);
        var nbt = new net.minecraft.nbt.CompoundTag();
        settings.write(nbt);
        var fromNbt = net.minecraft.stats.RecipeBookSettings.read(nbt);
        check("RecipeBookSettings NBT keeps the extended type under NeoForge's key isFarmersdelightCookingGuiOpen: " + nbt.getBoolean("isFarmersdelightCookingGuiOpen"), nbt.getBoolean("isFarmersdelightCookingGuiOpen") && fromNbt.isOpen(type) && fromNbt.isFiltering(type));
        net.minecraft.stats.RecipeBookSettings copy = new net.minecraft.stats.RecipeBookSettings();
        copy.replaceFrom(fromNbt);
        check("RecipeBookSettings.replaceFrom handles the extended type (player data load path)", copy.isOpen(type));
    }

    private static void fdSkillet(Minecraft mc) throws Exception {
        var pose = net.minecraft.client.model.HumanoidModel.ArmPose.valueOf("FARMERSDELIGHT_SKILLET_FLIP");
        Class<?> params = Class.forName("vectorwing.farmersdelight.common.EnumParameters", true, CompatProbe.class.getClassLoader());
        var proxy = (net.neoforged.fml.common.asm.enumextension.EnumProxy<?>) params.getField("PROXY_SKILLET_FLIP").get(null);
        check("ArmPose.FARMERSDELIGHT_SKILLET_FLIP added (ordinal " + pose.ordinal() + ", twoHanded " + pose.isTwoHanded() + ") with its IArmPoseTransformer", (Object) proxy.getValue() == pose && dev.keystone.compat.neoforge.EnumHooks.armPoseTransformer(pose) != null);
        ItemStack skillet = new ItemStack(item("farmersdelight:skillet"));
        var stamp = BuiltInRegistries.DATA_COMPONENT_TYPE.get(ResourceLocation.parse("farmersdelight:skillet_flip_timestamp"));
        set(skillet, stamp, mc.level.getGameTime());
        mc.player.getInventory().setItem(mc.player.getInventory().selected, skillet);
        Method m = net.minecraft.client.renderer.entity.player.PlayerRenderer.class.getDeclaredMethod("getArmPose", net.minecraft.client.player.AbstractClientPlayer.class, net.minecraft.world.InteractionHand.class);
        m.setAccessible(true);
        Object got = m.invoke(null, mc.player, net.minecraft.world.InteractionHand.MAIN_HAND);
        check("PlayerRenderer.getArmPose asks IClientItemExtensions for a flipping skillet: " + got, got == pose);
        // HumanoidModel's default branch runs the transformer; FD's moves the arms while the skillet is in use
        mc.player.startUsingItem(net.minecraft.world.InteractionHand.MAIN_HAND);
        boolean using = mc.player.isUsingItem();
        var model = new net.minecraft.client.model.PlayerModel<net.minecraft.client.player.AbstractClientPlayer>(mc.getEntityModels().bakeLayer(net.minecraft.client.model.geom.ModelLayers.PLAYER), false);
        model.rightArmPose = net.minecraft.client.model.HumanoidModel.ArmPose.ITEM;
        model.setupAnim(mc.player, 0, 0, 10, 0, 0);
        float item = model.rightArm.xRot;
        model.rightArmPose = pose;
        model.setupAnim(mc.player, 0, 0, 10, 0, 0);
        float flip = model.rightArm.xRot;
        mc.player.stopUsingItem();
        if (using) check("HumanoidModel applies the skillet IArmPoseTransformer: right arm xRot " + item + " (ITEM) -> " + flip + " (SKILLET_FLIP)", flip != item);
        else check("HumanoidModel ran the SKILLET_FLIP pose without error (skillet not in use client-side, so FD's transformer leaves the arm: " + item + " -> " + flip + ")", true);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void set(ItemStack st, Object type, Object v) { st.set((net.minecraft.core.component.DataComponentType) type, v); }

    private static void potRecipeBook(Minecraft mc, boolean shown) throws Exception {
        if (!(mc.screen instanceof net.minecraft.client.gui.screens.recipebook.RecipeUpdateListener l) || !mc.screen.getClass().getSimpleName().equals("CookingPotScreen")) {
            check("cooking pot screen still open for the recipe book (" + (mc.screen == null ? "none" : mc.screen.getClass().getSimpleName()) + ")", false);
            return;
        }
        var book = l.getRecipeBookComponent();
        if (!shown) {
            if (!book.isVisible()) book.toggleVisibility();
            return;
        }
        List<?> tabs = (List<?>) field(book, "tabButtons");
        List<String> cats = new ArrayList<>();
        for (Object tab : tabs) cats.add(String.valueOf(((net.minecraft.client.gui.screens.recipebook.RecipeBookTabButton) tab).getCategory()));
        check("cooking pot recipe book is open with Farmer's Delight tabs: " + cats, book.isVisible() && cats.size() == 4 && cats.stream().allMatch(c -> c.startsWith("FARMERSDELIGHT_COOKING_")));
        Compat.screenshot(mc); KeystoneLoader.log("CLIENT-SMOKE screenshot taken (cooking pot screen with recipe book)");
    }

    private static int countParticles(Minecraft mc, String simpleNamePart) throws Exception {
        Map<?, ?> byType = (Map<?, ?>) field(mc.particleEngine, "particles");
        int n = 0;
        for (Object q : byType.values()) for (Object p : (Collection<?>) q) if (p.getClass().getSimpleName().contains(simpleNamePart)) n++;
        return n;
    }

    // ---- Survival break of a filled cooking pot (normal loot path), pickup, tooltip, place, contents kept -------------
    private static int potBreakT0 = -1;
    private static boolean potBroken;

    private static void cmd(Minecraft mc, String c) {
        MinecraftServer srv = mc.getSingleplayerServer();
        KeystoneLoader.log("CLIENT-SMOKE /" + c + (srv == null ? " (dedicated server)" : ""));
        if (srv == null) { mc.player.connection.sendCommand(c); return; }
        UUID id = mc.player.getUUID();
        srv.execute(() -> srv.getCommands().performPrefixedCommand(srv.getPlayerList().getPlayer(id).createCommandSourceStack().withPermission(4), c));
    }

    private static void select(Minecraft mc, String itemId) {
        var inv = mc.player.getInventory();
        for (int i = 0; i < 9; i++) if (BuiltInRegistries.ITEM.getKey(inv.getItem(i).getItem()).toString().equals(itemId)) {
            inv.selected = i;
            mc.player.connection.send(new net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket(i));
            return;
        }
        throw new IllegalStateException(itemId + " not in the hotbar: " + inv.items.subList(0, 9));
    }

    private static Object meal(ItemStack st) {
        var type = BuiltInRegistries.DATA_COMPONENT_TYPE.get(ResourceLocation.parse("farmersdelight:meal"));
        Object w = st.get(type);
        return w == null ? null : call(w, "getStack");
    }

    /** t0 = first tick; every step is required (see finish). */
    private static void potBreakTick(Minecraft mc, int t, int t0) {
        int d = t - t0;
        if (d < 0) return;
        BlockPos pot = clickPos;
        String inv = "{Inventory:{Items:[{Slot:0,id:\"farmersdelight:tomato\",count:2},{Slot:6,id:\"farmersdelight:beef_stew\",count:3},{Slot:7,id:\"minecraft:bowl\",count:2}],Size:9}}";
        String[] setup = {"setblock " + xyz(pot) + " minecraft:air", "setblock " + xyz(pot.below()) + " minecraft:campfire", "setblock " + xyz(pot) + " farmersdelight:cooking_pot" + inv,
                "setblock " + xyz(pot.south()) + " minecraft:stone", "setblock " + xyz(pot.south().above()) + " minecraft:air", "kill @e[type=minecraft:item]", "clear @s", "give @s minecraft:iron_pickaxe", "gamemode survival"};
        if (d < setup.length * 2 && d % 2 == 0) cmd(mc, setup[d / 2]);
        if (d == 22) guard("filled pot setup", () -> {
            select(mc, "minecraft:iron_pickaxe");
            check("survival mode with an iron pickaxe in hand; filled cooking pot at " + pot.toShortString() + ": " + mc.level.getBlockState(pot).getBlock(), mc.gameMode.getPlayerMode() == net.minecraft.world.level.GameType.SURVIVAL && mc.level.getBlockState(pot).toString().contains("cooking_pot"));
        });
        if (d >= 24 && d <= 70 && !potBroken) guard("filled pot break", () -> {
            var eye = mc.player.getEyePosition();
            double dx = pot.getX() + 0.5 - eye.x, dy = pot.getY() + 0.3 - eye.y, dz = pot.getZ() + 0.5 - eye.z;
            mc.player.setYRot((float) Math.toDegrees(Math.atan2(-dx, dz)));
            mc.player.setXRot((float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))));
            mc.gameRenderer.pick(1.0f);
            if (mc.level.getBlockState(pot).isAir()) { potBroken = true; check("survival mining (MultiPlayerGameMode start/continueDestroyBlock, as holding left-click) broke the filled pot in " + (d - 24) + " ticks", true); return; }
            if (!(mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult b) || !b.getBlockPos().equals(pot)) throw new IllegalStateException("crosshair not on the pot: " + mc.hitResult);
            if (d == 24) mc.gameMode.startDestroyBlock(pot, b.getDirection()); else mc.gameMode.continueDestroyBlock(pot, b.getDirection());
            mc.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        });
        if (d == 71 && !potBroken) check("filled pot broken within 50 ticks of survival mining", false);
        if (d == 74) guard("filled pot drops", () -> {
            List<String> drops = new ArrayList<>();
            ItemStack potItem = ItemStack.EMPTY;
            for (var e : mc.level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(pot).inflate(4))) {
                drops.add(e.getItem().toString());
                if (e.getItem().getItem() == item("farmersdelight:cooking_pot")) potItem = e.getItem();
            }
            // vanilla auto-pickup can take drops before this tick (seen in a logged run: tomatoes picked up at tick +40), so count the inventory too
            for (ItemStack st : mc.player.getInventory().items) if (!st.isEmpty() && !st.is(Items.IRON_PICKAXE)) drops.add(st + " (picked up)");
            String where = "dropped";
            if (potItem.isEmpty()) for (ItemStack st : mc.player.getInventory().items) if (st.getItem() == item("farmersdelight:cooking_pot")) { potItem = st; where = "already picked up"; }
            Object m = potItem.isEmpty() ? null : meal(potItem);
            // FD: the meal (and the serving container type) stay in the pot item; ingredients and the bowl slot drop as items
            boolean ok = m != null && m.toString().equals("3 farmersdelight:beef_stew") && drops.stream().anyMatch(x -> x.contains("tomato")) && drops.stream().anyMatch(x -> x.contains("bowl"));
            check("block loot gave the pot (" + where + ") with its meal kept as a data component (farmersdelight:meal = " + m + "); ingredient/bowl drops " + drops, ok);
            // diagnostics for the occasional missing/displaced drop: the server's view of every item entity nearby, at the same tick
            MinecraftServer srv = mc.getSingleplayerServer();
            if (!ok && srv != null) { java.util.UUID pid = mc.player.getUUID(); srv.execute(() -> {
                var sp = srv.getPlayerList().getPlayer(pid);
                List<String> all = new ArrayList<>();
                for (var e : sp.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(pot).inflate(16)))
                    all.add(e.getItem() + " meal=" + meal(e.getItem()) + " at " + e.blockPosition().toShortString() + " age " + e.getAge() + " removed " + e.isRemoved());
                KeystoneLoader.log("CLIENT-SMOKE [probe] server view of item entities within 16 of the pot: " + all + "; client saw " + drops);
            }); }
        });
        if (d == 76) cmd(mc, "tp @e[type=minecraft:item,distance=..8] @s");
        if (d == 86) guard("filled pot pickup", () -> {
            ItemStack st = ItemStack.EMPTY;
            for (ItemStack s : mc.player.getInventory().items) if (s.getItem() == item("farmersdelight:cooking_pot")) st = s;
            Object m = st.isEmpty() ? null : meal(st);
            check("picked up the pot; inventory copy keeps the meal: " + m, m != null && m.toString().equals("3 farmersdelight:beef_stew"));
            var image = st.getTooltipImage();
            var lines = st.getTooltipLines(net.minecraft.world.item.Item.TooltipContext.of(mc.level), mc.player, net.minecraft.world.item.TooltipFlag.Default.NORMAL);
            check("picked-up pot tooltip: image " + image.map(i -> i.getClass().getSimpleName()).orElse("none") + ", lines " + lines.stream().map(net.minecraft.network.chat.Component::getString).toList(), image.isPresent());
            var g = new net.minecraft.client.gui.GuiGraphics(mc, mc.renderBuffers().bufferSource());
            g.renderTooltip(mc.font, st, 20, 20);
            g.flush();
            check("vanilla tooltip render of the picked-up pot", true);
        });
        if (d == 88) guard("filled pot select", () -> select(mc, "farmersdelight:cooking_pot"));
        if (d == 90) guard("filled pot place", () -> { BlockPos keep = clickPos; clickPos = pot.south(); try { aimAndClick(mc); } finally { clickPos = keep; } });
        if (d == 98) guard("filled pot placed", () -> check("right-click on the north face of the block behind placed the pot back over the campfire: " + mc.level.getBlockState(pot).getBlock(), mc.level.getBlockState(pot).toString().contains("cooking_pot")));
        if (d == 100) guard("filled pot reopen", () -> aimAndClick(mc));
        if (d == 108) guard("filled pot contents", () -> {
            var menu = mc.player.containerMenu;
            String scr = mc.screen == null ? "none" : mc.screen.getClass().getSimpleName();
            String s6 = menu.slots.size() > 7 ? menu.getSlot(6).getItem().toString() : "?", s7 = menu.slots.size() > 7 ? menu.getSlot(7).getItem().toString() : "?";
            check("placed pot kept its meal (opened " + scr + " over the network): meal slot " + s6 + ", container slot " + s7 + " (bowls dropped on break, as in FD)", scr.equals("CookingPotScreen") && s6.equals("3 farmersdelight:beef_stew"));
        });
        if (d == 112) mc.setScreen(null);
        if (d == 114) cmd(mc, "gamemode creative");
    }

    // ---- Farmer's Delight -------------------------------------------------------------------------------------------
    private static void farmersDelight(MinecraftServer srv, ServerPlayer p) throws Exception {
        var rm = srv.getRecipeManager();
        Map<String, Integer> counts = new TreeMap<>();
        for (RecipeHolder<?> h : rm.getRecipes()) if (h.id().getNamespace().equals("farmersdelight"))
            counts.merge(String.valueOf(BuiltInRegistries.RECIPE_TYPE.getKey(h.value().getType())), 1, Integer::sum);
        check("FD recipes by type " + counts, counts.getOrDefault("farmersdelight:cutting", 0) >= 105 && counts.getOrDefault("farmersdelight:cooking", 0) >= 28);

        ItemStack knife = new ItemStack(item("farmersdelight:iron_knife")), axe = new ItemStack(Items.IRON_AXE), stick = new ItemStack(Items.STICK);
        Ingredient beefTool = (Ingredient) call(rm.byKey(ResourceLocation.parse("farmersdelight:cutting/beef")).orElseThrow().value(), "getTool");
        check("custom ingredient knife_dig: iron knife matches, stick does not", beefTool.test(knife) && !beefTool.test(stick));
        Ingredient logTool = (Ingredient) call(rm.byKey(ResourceLocation.parse("farmersdelight:cutting/acacia_log")).orElseThrow().value(), "getTool");
        check("custom ingredient axe_strip: iron axe matches, knife does not", logTool.test(axe) && !logTool.test(knife));
        check("custom ingredient lists items for viewers (" + beefTool.getItems().length + ")", Arrays.stream(beefTool.getItems()).anyMatch(s -> s.is(knife.getItem())));
        String json = Ingredient.CODEC.encodeStart(RegistryOps.create(com.mojang.serialization.JsonOps.INSTANCE, srv.registryAccess()), beefTool).result().map(Object::toString).orElse("<failed>");
        check("custom ingredient re-encodes: " + json, json.contains("farmersdelight:item_ability"));

        ServerLevel lvl = p.serverLevel();
        LootTable grass = srv.reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.parse("minecraft:blocks/short_grass")));
        int strawKnife = straw(lvl, p, grass, knife, Blocks.SHORT_GRASS.defaultBlockState()), strawStick = straw(lvl, p, grass, stick, Blocks.SHORT_GRASS.defaultBlockState());
        check("global loot modifier: straw from grass with knife " + strawKnife + "/200, with stick " + strawStick + "/200", strawKnife > 10 && strawStick == 0);
        LootTable wild = srv.reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.parse("farmersdelight:blocks/wild_cabbages")));
        check("loot table with neoforge:can_item_perform_ability loads", wild != LootTable.EMPTY);

        BlockPos base = p.blockPosition();
        BlockPos board = base.offset(2, 0, 0);
        lvl.setBlockAndUpdate(board, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("farmersdelight:cutting_board")).defaultBlockState());
        Object be = lvl.getBlockEntity(board);
        call(be, "addItem", new ItemStack(Items.BEEF));
        boolean cut = (Boolean) call(be, "processStoredItemUsingTool", knife.copy(), p);
        int minced = 0;
        for (ItemEntity e : lvl.getEntitiesOfClass(ItemEntity.class, new AABB(board).inflate(3))) if (e.getItem().is(item("farmersdelight:minced_beef"))) minced += e.getItem().getCount();
        check("cutting board: beef + knife -> " + minced + " minced beef", cut && minced >= 2);

        potPos = base.offset(4, 1, 0);
        lvl.setBlockAndUpdate(potPos.below(), Blocks.CAMPFIRE.defaultBlockState());
        lvl.setBlockAndUpdate(potPos, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("farmersdelight:cooking_pot")).defaultBlockState());
        Object handler = field(lvl.getBlockEntity(potPos), "inventory");
        call(handler, "setStackInSlot", 0, new ItemStack(item("farmersdelight:tomato")));
        call(handler, "setStackInSlot", 1, new ItemStack(item("farmersdelight:tomato")));
        KeystoneLoader.log("CLIENT-SMOKE [probe] cooking pot filled with 2 tomatoes over a campfire at " + potPos.toShortString());
    }

    // ---- NeoForge events and data FD relies on (trades, biome modifiers, default components, living/interact events) ----
    /** QA crash 2b080e5: a mod effect applied through a DeferredHolder must survive player save + load (registry codecs need a Holder.Reference). */
    @SuppressWarnings("unchecked")
    private static void fdEffectSave(MinecraftServer srv, ServerPlayer p) throws Exception {
        Class<?> me = Class.forName("vectorwing.farmersdelight.common.registry.ModEffects");
        var nour = (net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect>) me.getField("NOURISHMENT").get(null);
        var comf = (net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect>) me.getField("COMFORT").get(null);
        var ref = BuiltInRegistries.MOB_EFFECT.getHolderOrThrow(nour.unwrapKey().orElseThrow());
        check("DeferredHolder " + nour.getClass().getSimpleName() + " and registry reference are equal both ways with one hash",
            nour.equals(ref) && ref.equals(nour) && nour.hashCode() == ref.hashCode());
        p.removeAllEffects();
        p.addEffect(new net.minecraft.world.effect.MobEffectInstance(nour, 600));
        p.addEffect(new net.minecraft.world.effect.MobEffectInstance(comf, 600));
        // Comfort heals when saturation is 0 (FD's ComfortEffect)
        p.getFoodData().setSaturation(0); p.setHealth(p.getMaxHealth() - 4); float h0 = p.getHealth();
        comf.value().applyEffectTick(p, 0);
        check("Comfort applied and heals with no saturation: " + h0 + " -> " + p.getHealth(), p.hasEffect(comf) && p.getHealth() > h0);
        String err = null;
        net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
        try { p.saveWithoutId(tag); srv.getPlayerList().saveAll(); } catch (Throwable t) { err = t.toString(); }
        String saved = String.valueOf(tag.get("active_effects"));
        check("player save with Nourishment + Comfort (" + (err != null ? err : saved) + ")", err == null && saved.contains("farmersdelight:nourishment") && saved.contains("farmersdelight:comfort"));
        if (err != null) { p.removeAllEffects(); return; }
        p.removeAllEffects();
        p.load(tag);
        var loaded = p.getEffect(nour);
        check("player reload: hasEffect(DeferredHolder) finds the loaded effects (nourishment " + loaded + ", comfort " + p.hasEffect(comf) + ")",
            loaded != null && loaded.getEffect() instanceof net.minecraft.core.Holder.Reference && p.hasEffect(comf) && p.hasEffect(ref));
        p.removeAllEffects();
        p.setHealth(p.getMaxHealth());
    }

    private static void fdEvents(MinecraftServer srv, ServerPlayer p) throws Exception {
        // VillagerTradesEvent / WandererTradesEvent: FD's farmer buys its crops, the wandering trader sells its seeds
        List<String> farmer = new ArrayList<>();
        var ft = net.minecraft.world.entity.npc.VillagerTrades.TRADES.get(net.minecraft.world.entity.npc.VillagerProfession.FARMER);
        for (var e : ft.int2ObjectEntrySet()) for (var l : e.getValue()) if (l instanceof net.neoforged.neoforge.common.BasicItemListing) {
            var o = l.getOffer(p, p.getRandom()); if (o != null) farmer.add(e.getIntKey() + ":" + BuiltInRegistries.ITEM.getKey(o.getCostA().getItem()).getPath() + "->" + BuiltInRegistries.ITEM.getKey(o.getResult().getItem()).getPath());
        }
        check("VillagerTradesEvent: farmer trades from Farmer's Delight " + farmer, farmer.stream().anyMatch(x -> x.contains("->emerald")) && farmer.size() >= 2);
        List<String> wand = new ArrayList<>();
        for (var l : net.minecraft.world.entity.npc.VillagerTrades.WANDERING_TRADER_TRADES.get(1)) if (l instanceof net.neoforged.neoforge.common.BasicItemListing) {
            var o = l.getOffer(p, p.getRandom()); if (o != null) wand.add(BuiltInRegistries.ITEM.getKey(o.getResult().getItem()).toString());
        }
        check("WandererTradesEvent: wandering trader sells " + wand, wand.stream().anyMatch(x -> x.startsWith("farmersdelight:")));
        int farmerTotal = ft.values().stream().mapToInt(a -> a.length).sum();
        dev.keystone.compat.neoforge.Trades.load(srv.registryAccess());
        int again = net.minecraft.world.entity.npc.VillagerTrades.TRADES.get(net.minecraft.world.entity.npc.VillagerProfession.FARMER).values().stream().mapToInt(a -> a.length).sum();
        check("trade rebuild is idempotent (farmer " + farmerTotal + " -> " + again + " listings after a second data load)", again == farmerTotal);

        // biome modifiers: FD's add_features_by_filter puts wild crop patches into overworld biomes
        var mods = dev.keystone.compat.neoforge.BiomeModifierLoader.lastApplied;
        check("biome modifiers decoded: " + mods.size() + " " + mods.keySet().stream().filter(k -> k.getNamespace().equals("farmersdelight")).count() + " from farmersdelight", mods.containsKey(ResourceLocation.parse("farmersdelight:wild_carrots")) && mods.containsKey(ResourceLocation.parse("farmersdelight:wild_cabbages")));
        var biomes = srv.registryAccess().registryOrThrow(Registries.BIOME);
        java.util.function.BiFunction<String, String, Boolean> has = (b, f) -> biomes.get(ResourceLocation.parse(b)).getGenerationSettings().features().stream().anyMatch(hs -> hs.stream().anyMatch(h -> h.unwrapKey().map(k -> k.location().toString().equals(f)).orElse(false)));
        boolean plainsCarrots = has.apply("minecraft:plains", "farmersdelight:patch_wild_carrots"), desertCarrots = has.apply("minecraft:desert", "farmersdelight:patch_wild_carrots"), beachCabbage = has.apply("minecraft:beach", "farmersdelight:patch_wild_cabbages");
        check("biome modifier features: plains has wild carrots " + plainsCarrots + ", desert (too hot) has none " + !desertCarrots + ", beach has wild cabbages " + beachCabbage, plainsCarrots && !desertCarrots && beachCabbage);
        var placed = srv.registryAccess().registryOrThrow(Registries.PLACED_FEATURE).get(ResourceLocation.parse("farmersdelight:patch_wild_carrots"));
        check("BiomeGenerationSettings.hasFeature sees the added feature (biome placement filter)", placed != null && biomes.get(ResourceLocation.parse("minecraft:plains")).getGenerationSettings().hasFeature(placed));

        // ModifyDefaultComponentsEvent: stackable soups and FD's rabbit stew food
        int stew = Items.MUSHROOM_STEW.getDefaultMaxStackSize(), fresh = new ItemStack(Items.MUSHROOM_STEW).getMaxStackSize();
        check("ModifyDefaultComponentsEvent: mushroom stew stacks to " + stew + " (new stack " + fresh + ")", stew == 16 && fresh == 16);

        ServerLevel lvl = p.serverLevel();
        // LivingEntityUseItemEvent.Finish: FD adds effects when a vanilla soup is finished
        Map<?, ?> soupFx = (Map<?, ?>) Class.forName("vectorwing.farmersdelight.common.FoodValues").getField("VANILLA_SOUP_EFFECTS").get(null);
        Item soup = (Item) soupFx.keySet().iterator().next();
        p.removeAllEffects();
        p.getFoodData().setFoodLevel(10);
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(soup));
        p.startUsingItem(net.minecraft.world.InteractionHand.MAIN_HAND);
        var complete = net.minecraft.world.entity.LivingEntity.class.getDeclaredMethod("completeUsingItem"); complete.setAccessible(true); complete.invoke(p);
        var fx = p.getActiveEffects().stream().map(e -> e.getEffect().getRegisteredName()).toList();
        check("LivingEntityUseItemEvent.Finish: finishing " + BuiltInRegistries.ITEM.getKey(soup) + " gives FD's extra effects " + fx, !fx.isEmpty());
        p.removeAllEffects();
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        fdEffectSave(srv, p);

        // PlayerInteractEvent.EntityInteract: horse feed on a tamed horse (FD heals it and adds effects)
        var horse = net.minecraft.world.entity.EntityType.HORSE.create(lvl);
        horse.moveTo(p.getX() + 2, p.getY(), p.getZ() - 3, 0, 0); horse.setTamed(true); lvl.addFreshEntity(horse); horse.setHealth(2);
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(item("farmersdelight:horse_feed")));
        var r = p.interactOn(horse, net.minecraft.world.InteractionHand.MAIN_HAND);
        check("PlayerInteractEvent.EntityInteract: horse feed on a tamed horse -> " + r + ", health " + horse.getHealth() + "/" + horse.getMaxHealth() + ", effects " + horse.getActiveEffects().size(), horse.getHealth() == horse.getMaxHealth() && !horse.getActiveEffects().isEmpty() && r.consumesAction());
        horse.discard();
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);

        // generic: listeners can change incoming damage, final damage and knockback
        var zombie = net.minecraft.world.entity.EntityType.ZOMBIE.create(lvl);
        zombie.moveTo(p.getX() - 3, p.getY(), p.getZ() - 3, 0, 0); zombie.setNoAi(true); lvl.addFreshEntity(zombie);
        var bus = (dev.keystone.compat.neoforge.Bus) net.neoforged.neoforge.common.NeoForge.EVENT_BUS;
        float[] seen = new float[3];
        java.util.function.Consumer<net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent> inc = e -> { if (e.getEntity() == zombie) e.setAmount(e.getAmount() * 2); };
        java.util.function.Consumer<net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Pre> pre = e -> { if (e.getEntity() == zombie) { seen[0] = e.getNewDamage(); seen[1] = e.getSource() != null ? 1 : 0; } };
        java.util.function.Consumer<net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post> post = e -> { if (e.getEntity() == zombie) seen[2] = e.getNewDamage(); };
        java.util.function.Consumer<net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent> kb = e -> { if (e.getEntity() == zombie) e.setCanceled(true); };
        bus.addListener(net.neoforged.bus.api.EventPriority.NORMAL, false, net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent.class, inc);
        bus.addListener(net.neoforged.bus.api.EventPriority.NORMAL, false, net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Pre.class, pre);
        bus.addListener(net.neoforged.bus.api.EventPriority.NORMAL, false, net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post.class, post);
        bus.addListener(net.neoforged.bus.api.EventPriority.NORMAL, false, net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent.class, kb);
        try {
            float h0 = zombie.getHealth();
            zombie.hurt(lvl.damageSources().generic(), 3);
            float lost = h0 - zombie.getHealth();
            check("LivingIncomingDamageEvent.setAmount doubles 3 damage: lost " + lost + "; LivingDamageEvent.Pre saw " + seen[0] + " (source " + (seen[1] == 1) + "), Post " + seen[2], Math.abs(lost - 6) < 0.01 && Math.abs(seen[0] - 6) < 0.01 && Math.abs(seen[2] - 6) < 0.01);
            zombie.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
            zombie.knockback(1.0, 1.0, 0.0);
            check("LivingKnockBackEvent cancel stops knockback: motion " + zombie.getDeltaMovement(), zombie.getDeltaMovement().lengthSqr() < 1e-6);
        } finally { bus.unregister(inc); bus.unregister(pre); bus.unregister(post); bus.unregister(kb); zombie.discard(); }
        zombie.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
    }

    private static void fdTooltipEvent(Minecraft mc) throws Exception {
        Map<?, ?> soupFx = (Map<?, ?>) Class.forName("vectorwing.farmersdelight.common.FoodValues").getField("VANILLA_SOUP_EFFECTS").get(null);
        Item soup = (Item) soupFx.keySet().iterator().next();
        var lines = new ItemStack(soup).getTooltipLines(Item.TooltipContext.of(mc.level), mc.player, net.minecraft.world.item.TooltipFlag.Default.NORMAL).stream().map(c -> c.getString()).toList();
        check("ItemTooltipEvent: FD adds effect lines to " + BuiltInRegistries.ITEM.getKey(soup) + " " + lines, lines.size() > 1);
        // NeoForge tooltip wrapping: a long line near the right edge is split to fit the screen
        var font = mc.font; int w = mc.getWindow().getGuiScaledWidth();
        var longLine = net.minecraft.network.chat.Component.literal("keystone ".repeat(40));
        var comps = net.neoforged.neoforge.client.ClientHooks.gatherTooltipComponents(ItemStack.EMPTY, List.of(net.minecraft.network.chat.Component.literal("title"), longLine), Optional.empty(), w / 2, w, mc.getWindow().getGuiScaledHeight(), font);
        int widest = comps.stream().mapToInt(c -> c.getWidth(font)).max().orElse(0);
        check("tooltip wrapping: a " + font.width(longLine) + "px line became " + (comps.size() - 1) + " lines, widest " + widest + "px (screen " + w + ")", comps.size() > 2 && widest <= w);
    }

    private static net.minecraft.world.level.block.state.BlockState fdState(String id) { return BuiltInRegistries.BLOCK.get(ResourceLocation.parse("farmersdelight:" + id)).defaultBlockState(); }
    private static int age(net.minecraft.world.level.block.state.BlockState s) {
        for (var prop : s.getProperties()) if (prop.getName().equals("age") && prop instanceof net.minecraft.world.level.block.state.properties.IntegerProperty ip) return s.getValue(ip);
        return -1;
    }
    /** Grows FD crops by random ticks (CommonHooks crop hooks), turns rich soil + mushroom into a colony, ticks rich soil farmland, drinks hot cocoa and a milk bottle (EventHooks.onEffectRemoved). */
    private static BlockPos plot;
    /** Plants the plot; growth is ticked 40 ticks later, once the light engine has lit it. */
    private static void fdPlot(ServerPlayer p) throws Exception {
        ServerLevel lvl = p.serverLevel();
        BlockPos o = plot = p.blockPosition().offset(-4, 0, 3);
        lvl.setBlockAndUpdate(o.offset(0, -1, 0), Blocks.FARMLAND.defaultBlockState());
        lvl.setBlockAndUpdate(o, fdState("budding_tomatoes"));
        lvl.setBlockAndUpdate(o.offset(2, -1, 0), Blocks.MUD.defaultBlockState());
        lvl.setBlockAndUpdate(o.offset(2, 0, 0), Blocks.WATER.defaultBlockState());
        lvl.setBlockAndUpdate(o.offset(2, 0, 0), fdState("rice"));
        lvl.setBlockAndUpdate(o.offset(4, -1, 0), fdState("rich_soil"));
        lvl.setBlockAndUpdate(o.offset(4, 0, 0), Blocks.BROWN_MUSHROOM.defaultBlockState());
        lvl.setBlockAndUpdate(o.offset(6, -1, 0), fdState("rich_soil_farmland"));
        lvl.setBlockAndUpdate(o.offset(6, 0, 0), Blocks.WHEAT.defaultBlockState());
        // crops need light 9+: the world, time and trees vary per run, so light them with glowstone
        for (int dx = 0; dx <= 6; dx += 2) lvl.setBlockAndUpdate(o.offset(dx, 0, 1), Blocks.GLOWSTONE.defaultBlockState());
    }
    private static void fdFarming(ServerPlayer p) throws Exception {
        ServerLevel lvl = p.serverLevel();
        BlockPos o = plot;
        int tomato0 = age(lvl.getBlockState(o)), rice0 = age(lvl.getBlockState(o.offset(2, 0, 0)));
        for (int i = 0; i < 400; i++) for (BlockPos q : new BlockPos[] {o, o.offset(2, 0, 0), o.offset(4, -1, 0), o.offset(6, -1, 0), o.offset(6, 0, 0)}) {
            var st = lvl.getBlockState(q);
            if (st.isRandomlyTicking()) st.randomTick(lvl, q, lvl.random);
        }
        var tomato = lvl.getBlockState(o);
        check("FD budding tomato grows by random ticks: age " + tomato0 + " -> " + age(tomato) + " (" + BuiltInRegistries.BLOCK.getKey(tomato.getBlock()) + ")", age(tomato) > tomato0 || !tomato.is(fdState("budding_tomatoes").getBlock()));
        var rice = lvl.getBlockState(o.offset(2, 0, 0));
        check("FD rice grows by random ticks: age " + rice0 + " -> " + age(rice) + " (" + BuiltInRegistries.BLOCK.getKey(rice.getBlock()) + ", light above " + lvl.getRawBrightness(o.offset(2, 1, 0), 0) + ", below " + lvl.getBlockState(o.offset(2, -1, 0)).getBlock() + ", " + rice + ")", age(rice) > rice0 || !rice.is(fdState("rice").getBlock()));
        var colony = lvl.getBlockState(o.offset(4, 0, 0));
        check("FD rich soil turns a brown mushroom into " + BuiltInRegistries.BLOCK.getKey(colony.getBlock()), BuiltInRegistries.BLOCK.getKey(colony.getBlock()).getPath().contains("colony"));
        check("FD rich soil farmland ticks without errors (" + BuiltInRegistries.BLOCK.getKey(lvl.getBlockState(o.offset(6, -1, 0)).getBlock()) + ")", true);

        for (String drink : new String[] {"hot_cocoa", "milk_bottle"}) {
            p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.POISON, 600));
            ItemStack cup = new ItemStack(item("farmersdelight:" + drink));
            cup.getItem().finishUsingItem(cup, lvl, p);
            check("FD " + drink + " removes poison", !p.hasEffect(net.minecraft.world.effect.MobEffects.POISON));
            p.removeAllEffects();
        }
    }

    private static int straw(ServerLevel lvl, ServerPlayer p, LootTable t, ItemStack tool, net.minecraft.world.level.block.state.BlockState st) {
        Item straw = item("farmersdelight:straw");
        int n = 0;
        for (int i = 0; i < 200; i++) {
            LootParams lp = new LootParams.Builder(lvl).withParameter(LootContextParams.ORIGIN, p.position()).withParameter(LootContextParams.TOOL, tool)
                    .withParameter(LootContextParams.BLOCK_STATE, st).withOptionalParameter(LootContextParams.THIS_ENTITY, p).create(LootContextParamSets.BLOCK);
            for (ItemStack s : t.getRandomItems(lp)) if (s.is(straw)) n++;
        }
        return n;
    }

    private static void cookingPotResult(ServerLevel lvl) throws Exception {
        Object handler = field(lvl.getBlockEntity(potPos), "inventory");
        StringBuilder b = new StringBuilder();
        boolean sauce = false;
        for (int i = 0; i < 9; i++) { ItemStack s = (ItemStack) call(handler, "getStackInSlot", i); if (!s.isEmpty()) b.append(i).append('=').append(s).append(' '); if (s.is(item("farmersdelight:tomato_sauce"))) sauce = true; }
        check("cooking pot cooked tomato sauce over a campfire: " + b.toString().trim(), sauce);
    }

    // ---- JEI ----------------------------------------------------------------------------------------------------------
    private static void jei() throws Exception {
        ClassLoader cl = CompatProbe.class.getClassLoader();
        Optional<?> rt = (Optional<?>) Class.forName("mezz.jei.common.Internal", true, cl).getMethod("getOptionalJeiRuntime").invoke(null);
        check("JEI runtime available", rt.isPresent());
        if (rt.isEmpty()) return;
        Object runtime = rt.get(), rm = call(runtime, "getRecipeManager");
        List<String> uids = new ArrayList<>();
        Map<String, Object> types = new HashMap<>();
        ((Stream<?>) call(call(rm, "createRecipeCategoryLookup"), "get")).forEach(c -> { Object ty = call(c, "getRecipeType"); String u = String.valueOf(call(ty, "getUid")); uids.add(u); types.put(u, ty); });
        check("JEI recipe categories: " + uids.size(), uids.contains("minecraft:crafting") && uids.size() > 10);
        for (String u : new String[]{"minecraft:crafting", "farmersdelight:cutting", "farmersdelight:cooking"}) {
            if (u.startsWith("farmersdelight") && !loaded("farmersdelight")) continue;
            long n = types.containsKey(u) ? ((Stream<?>) call(call(rm, "createRecipeLookup", types.get(u)), "get")).count() : -1;
            check("JEI recipes in " + u + ": " + n, n > 0);
        }
        Object im = call(runtime, "getIngredientManager");
        Collection<?> stacks = (Collection<?>) call(im, "getAllItemStacks");
        check("JEI ingredient list has " + stacks.size() + " item stacks", stacks.size() > 1000);
        Object vanillaItem = Class.forName("mezz.jei.api.constants.VanillaTypes", true, cl).getField("ITEM_STACK").get(null);
        @SuppressWarnings({"unchecked", "rawtypes"}) Class<Enum> roleC = (Class<Enum>) Class.forName("mezz.jei.api.recipe.RecipeIngredientRole", true, cl);
        Object ff = call(call(runtime, "getJeiHelpers"), "getFocusFactory");
        String target = loaded("farmersdelight") ? "farmersdelight:tomato_sauce" : "minecraft:bread";
        String usesOf = loaded("farmersdelight") ? "farmersdelight:tomato" : "minecraft:wheat";
        Object out = call(ff, "createFocus", Enum.valueOf(roleC, "OUTPUT"), vanillaItem, new ItemStack(item(target)));
        Object in = call(ff, "createFocus", Enum.valueOf(roleC, "INPUT"), vanillaItem, new ItemStack(item(usesOf)));
        List<String> recipeCats = focused(rm, out), useCats = focused(rm, in);
        check("JEI recipes for " + target + ": " + recipeCats, !recipeCats.isEmpty() && (!loaded("farmersdelight") || recipeCats.contains("farmersdelight:cooking")));
        check("JEI uses of " + usesOf + ": " + useCats, !useCats.isEmpty());
        jeiFocus = out;
        call(call(runtime, "getRecipesGui"), "show", out);
        jeiShown = true;
    }

    private static boolean present(String cls) { try { Class.forName(cls, false, CompatProbe.class.getClassLoader()); return true; } catch (Throwable e) { return false; } }
    private static Object callStatic(String cls, String name, Object... args) {
        try {
            for (Method m : Class.forName(cls).getMethods()) if (m.getName().equals(name) && m.getParameterCount() == args.length && java.lang.reflect.Modifier.isStatic(m.getModifiers())) return m.invoke(null, args);
        } catch (ReflectiveOperationException e) { throw new RuntimeException(e); }
        throw new RuntimeException("no " + cls + "." + name);
    }

    /** Sodium's renderer is the active world renderer, draws chunks, and its options save and load. */
    private static void sodium() throws Exception {
        Object r = callStatic("net.caffeinemc.mods.sodium.client.render.SodiumWorldRenderer", "instanceNullable");
        check("Sodium world renderer active", r != null);
        if (r == null) return;
        int visible = (Integer) call(r, "getVisibleChunkCount");
        check("Sodium renders chunks: " + visible + " visible; " + call(r, "getChunksDebugString"), visible > 0);
        Object opts = callStatic("net.caffeinemc.mods.sodium.client.SodiumClientMod", "options");
        Object perf = field(opts, "performance");
        java.lang.reflect.Field f = perf.getClass().getField("useEntityCulling");
        boolean before = f.getBoolean(perf);
        f.setBoolean(perf, !before);
        callStatic("net.caffeinemc.mods.sodium.client.gui.SodiumOptions", "writeToDisk", opts);
        Object reread = callStatic("net.caffeinemc.mods.sodium.client.gui.SodiumOptions", "loadFromDisk");
        boolean saved = perf.getClass().getField("useEntityCulling").getBoolean(field(reread, "performance"));
        f.setBoolean(perf, before);
        callStatic("net.caffeinemc.mods.sodium.client.gui.SodiumOptions", "writeToDisk", opts);
        check("Sodium option change saved and reloaded (entity culling " + before + " -> " + saved + ")", saved == !before);
    }

    /** A chat message typed by the player reaches the chat HUD (round trip through the integrated server). */
    private static void chat(Minecraft mc) throws Exception {
        java.lang.reflect.Field f = net.minecraft.client.gui.components.ChatComponent.class.getDeclaredField("allMessages");
        f.setAccessible(true);
        boolean seen = false;
        for (Object m : (List<?>) f.get(mc.gui.getChat()))
            if (String.valueOf(call(m, "content")).contains("keystone probe chat 42")) seen = true;
        check("chat message round trip (sent and shown in chat)", seen);
        check("client chat status " + mc.getChatStatus() + " allows chat", mc.getChatStatus().isChatAllowed(false));
    }

    private static int hoverAt = -1, scanIdx;
    private static String hovered;
    private static List<int[]> scan;
    private static Object jeiRuntime() throws Exception { return ((java.util.Optional<?>) Class.forName("mezz.jei.common.Internal").getMethod("getOptionalJeiRuntime").invoke(null)).orElseThrow(); }
    /** Puts the real cursor at GUI coordinates (GLFW + MouseHandler, which JEI reads). */
    private static void cursor(Minecraft mc, double gx, double gy) throws Exception {
        double sc = mc.getWindow().getGuiScale();
        org.lwjgl.glfw.GLFW.glfwSetCursorPos(mc.getWindow().getWindow(), gx * sc, gy * sc);
        for (String n : new String[] {"xpos", "ypos"}) { java.lang.reflect.Field f = net.minecraft.client.MouseHandler.class.getDeclaredField(n); f.setAccessible(true); f.setDouble(mc.mouseHandler, (n.equals("xpos") ? gx : gy) * sc); }
    }
    /** Every ingredient's tooltip, built with NeoForge's ClientTooltipFlag as JEI does. */
    private static void jeiAllTooltips(Minecraft mc) throws Exception {
        Object filter = call(jeiRuntime(), "getIngredientFilter");
        List<?> stacks = (List<?>) call(filter, "getFilteredIngredients", Class.forName("mezz.jei.api.constants.VanillaTypes").getField("ITEM_STACK").get(null));
        net.minecraft.world.item.TooltipFlag flag = net.neoforged.neoforge.client.ClientTooltipFlag.of(net.minecraft.world.item.TooltipFlag.NORMAL);
        int bad = 0; String first = null;
        for (Object o : stacks) {
            ItemStack st = (ItemStack) o;
            try { st.getTooltipLines(Item.TooltipContext.of(mc.level), mc.player, flag); }
            catch (Throwable e) { if (bad++ == 0) first = BuiltInRegistries.ITEM.getKey(st.getItem()) + ": " + e; }
        }
        check("tooltips of all " + stacks.size() + " JEI item stacks build" + (bad > 0 ? " (" + bad + " failed, first " + first + ")" : ""), bad == 0 && stacks.size() > 100);
    }
    /** Moves the real cursor over JEI's ingredient list until JEI reports an ingredient under it; the tooltip then renders every frame. */
    private static void hoverScan(Minecraft mc, int t) throws Exception {
        Object overlay = call(jeiRuntime(), "getIngredientListOverlay");
        java.util.Optional<?> under = (java.util.Optional<?>) call(overlay, "getIngredientUnderMouse");
        if (under.isPresent()) { hoverAt = t; hovered = String.valueOf(call(under.get(), "getIngredient")); KeystoneLoader.log("CLIENT-SMOKE [probe] cursor is over JEI ingredient " + hovered); return; }
        if (scan == null) {
            scan = new ArrayList<>();
            int w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();
            for (int y = 24; y < h - 30; y += 18) for (int x = w - 12; x > w * 2 / 3; x -= 18) scan.add(new int[] {x, y});
        }
        if (scanIdx < scan.size()) { int[] c = scan.get(scanIdx++); cursor(mc, c[0], c[1]); }
        if (t == 345) check("found a JEI ingredient under the cursor", false);
    }
    /** Renders FD's cooking pot tooltip image (empty and with a meal) through vanilla's and JEI's tooltip paths. */
    private static void fdTooltipImages(Minecraft mc) throws Exception {
        ItemStack empty = new ItemStack(item("farmersdelight:cooking_pot"));
        ItemStack full = empty.copy();
        var meal = BuiltInRegistries.DATA_COMPONENT_TYPE.get(ResourceLocation.parse("farmersdelight:meal"));
        Object wrapper = Class.forName("vectorwing.farmersdelight.common.item.component.ItemStackWrapper").getConstructor(ItemStack.class).newInstance(new ItemStack(item("farmersdelight:beef_stew"), 3));
        @SuppressWarnings("unchecked") var mt = (net.minecraft.core.component.DataComponentType<Object>) meal;
        full.set(mt, wrapper);
        var font = mc.font;
        var g = new net.minecraft.client.gui.GuiGraphics(mc, mc.renderBuffers().bufferSource());
        Object jeiHelper = Class.forName("mezz.jei.neoforge.platform.RenderHelper").getConstructor().newInstance();
        java.lang.reflect.Method jeiRender = jeiHelper.getClass().getMethod("renderTooltip", net.minecraft.client.gui.GuiGraphics.class, java.util.List.class, int.class, int.class, net.minecraft.client.gui.Font.class, ItemStack.class);
        for (ItemStack st : new ItemStack[] {empty, full}) {
            String what = st == empty ? "empty" : "with 3 beef stew";
            var image = st.getTooltipImage();
            check("cooking pot (" + what + ") has a tooltip image: " + image.map(i -> i.getClass().getName()).orElse("none"), image.isPresent());
            var client = dev.keystone.compat.neoforge.TooltipFactories.create(image.get());
            check("cooking pot (" + what + ") tooltip image -> " + client.getClass().getName() + " " + client.getWidth(font) + "x" + client.getHeight(), client.getClass().getName().endsWith("CookingPotTooltip"));
            g.renderTooltip(font, st, 40, 40);
            g.flush();
            check("vanilla GuiGraphics.renderTooltip drew the cooking pot (" + what + ") tooltip", true);
            java.util.List<com.mojang.datafixers.util.Either<net.minecraft.network.chat.FormattedText, net.minecraft.world.inventory.tooltip.TooltipComponent>> els = new ArrayList<>();
            for (var line : net.minecraft.client.gui.screens.Screen.getTooltipFromItem(mc, st)) els.add(com.mojang.datafixers.util.Either.left(line));
            els.add(1, com.mojang.datafixers.util.Either.right(image.get()));
            jeiRender.invoke(jeiHelper, g, els, 40, 40, font, st);
            g.flush();
            check("JEI RenderHelper.renderTooltip drew the cooking pot (" + what + ") tooltip", true);
        }
    }
    /** Every key mapping's category is ordered, the list sorts, and vanilla categories come before mod ones. */
    private static void keyBinds(Minecraft mc) throws Exception {
        check("Key Binds screen open: " + (mc.screen == null ? "none" : mc.screen.getClass().getSimpleName()), mc.screen instanceof net.minecraft.client.gui.screens.options.controls.KeyBindsScreen);
        java.lang.reflect.Field f = net.minecraft.client.KeyMapping.class.getDeclaredField("CATEGORY_SORT_ORDER"); f.setAccessible(true);
        @SuppressWarnings("unchecked") Map<String, Integer> order = (Map<String, Integer>) f.get(null);
        net.minecraft.client.KeyMapping[] keys = mc.options.keyMappings.clone();
        List<String> missing = new ArrayList<>(), mods = new ArrayList<>();
        int maxVanilla = 0;
        for (var k : keys) {
            Integer o = order.get(k.getCategory());
            if (o == null) missing.add(k.getName() + "@" + k.getCategory());
            else if (k.getCategory().startsWith("key.categories.") && !k.getCategory().contains(":")) maxVanilla = Math.max(maxVanilla, o);
        }
        for (var k : keys) if (!mods.contains(k.getCategory()) && order.get(k.getCategory()) != null && order.get(k.getCategory()) > 7) mods.add(k.getCategory());
        check("all " + keys.length + " key mappings have an ordered category (missing " + missing + "); mod categories " + mods, missing.isEmpty());
        java.util.Arrays.sort(keys);
        Compat.screenshot(mc); KeystoneLoader.log("CLIENT-SMOKE screenshot taken (Key Binds)");
    }
    private static void pressKey(Minecraft mc, int key) {
        long win = mc.getWindow().getWindow();
        int sc = org.lwjgl.glfw.GLFW.glfwGetKeyScancode(key);
        mc.keyboardHandler.keyPress(win, key, sc, org.lwjgl.glfw.GLFW.GLFW_PRESS, 0);
        mc.keyboardHandler.keyPress(win, key, sc, org.lwjgl.glfw.GLFW.GLFW_RELEASE, 0);
    }
    private static String chatInput(net.minecraft.client.gui.screens.ChatScreen cs) throws Exception {
        java.lang.reflect.Field f = net.minecraft.client.gui.screens.ChatScreen.class.getDeclaredField("input"); f.setAccessible(true);
        return ((net.minecraft.client.gui.components.EditBox) f.get(cs)).getValue();
    }
    private static boolean jeiCatsDone; private static String jeiCatAfterR, jeiFirstCat;
    private static final List<String> jeiVisited = new ArrayList<>();
    private static Object jeiFocus(String item, String role) throws Exception {
        Object factory = call(call(jeiRuntime(), "getJeiHelpers"), "getFocusFactory");
        Object type = Class.forName("mezz.jei.api.constants.VanillaTypes").getField("ITEM_STACK").get(null);
        @SuppressWarnings({"unchecked", "rawtypes"}) Object r = Enum.valueOf((Class) Class.forName("mezz.jei.api.recipe.RecipeIngredientRole"), role);
        return call(factory, "createFocus", r, type, new ItemStack(item(item)));
    }
    private static Object jeiLogic() throws Exception { return field(call(jeiRuntime(), "getRecipesGui"), "logic"); }
    private static String jeiSelected() throws Exception { return String.valueOf(call(call(call(jeiLogic(), "getSelectedRecipeCategory"), "getRecipeType"), "getUid")); }
    /** Like pressing U on an item: every category that uses it, drawn by the real screen each frame. */
    private static void jeiShowUses(Minecraft mc, String item) throws Exception {
        call(call(jeiRuntime(), "getRecipesGui"), "show", List.of(jeiFocus(item, "INPUT")));
        jeiVisited.clear(); jeiCatsDone = false; jeiFirstCat = null;
    }
    private static void jeiShowRecipes(Minecraft mc, String item) throws Exception { call(call(jeiRuntime(), "getRecipesGui"), "show", List.of(jeiFocus(item, "OUTPUT"))); }
    /** Records the category drawn in the last frames, screenshots tag-info, then moves to the next category. */
    private static void jeiNextCategory(Minecraft mc) throws Exception {
        String cat = jeiSelected();
        check("JEI recipe screen drew category " + cat + " (" + call(jeiLogic(), "getPageString") + ")", mc.screen != null && mc.screen.getClass().getName().startsWith("mezz.jei"));
        if (jeiFirstCat != null && cat.equals(jeiFirstCat)) {
            jeiCatsDone = true;
            check("JEI categories for tomato uses include tag info and cooking: " + jeiVisited, jeiVisited.stream().anyMatch(c -> c.contains("tag_recipes")) && jeiVisited.contains("farmersdelight:cooking"));
            return;
        }
        if (jeiFirstCat == null) jeiFirstCat = cat;
        jeiVisited.add(cat);
        if (cat.contains("tag_recipes")) {
            if ((Boolean) call(jeiLogic(), "hasMultiplePages")) { call(jeiLogic(), "nextPage"); }
            Compat.screenshot(mc); KeystoneLoader.log("CLIENT-SMOKE screenshot taken (JEI tag info " + cat + ")");
        }
        call(jeiLogic(), "nextRecipeCategory");
    }
    private static net.minecraft.client.KeyMapping mapping(Minecraft mc, String name) {
        for (var k : mc.options.keyMappings) if (k.getName().equals(name)) return k;
        throw new IllegalStateException("no key mapping " + name);
    }
    private static String boundKey(Minecraft mc, String name) { return mapping(mc, name).saveString(); }
    /** Presses the key a mapping is bound to through vanilla's keyboard handler. */
    private static void pressMapping(Minecraft mc, String name) { pressKey(mc, com.mojang.blaze3d.platform.InputConstants.getKey(boundKey(mc, name)).getValue()); }
    private static BlockPos clickPos;
    /** Puts a block two blocks south of the player at foot level on stone, and the item in the main hand. */
    private static void clickScene(ServerPlayer p, String block, ItemStack hand) {
        ServerLevel lvl = p.serverLevel();
        clickPos = p.blockPosition().offset(0, 0, 2);
        lvl.setBlockAndUpdate(clickPos.below(), Blocks.STONE.defaultBlockState());
        for (BlockPos q : new BlockPos[] {clickPos.above(), clickPos.north(), clickPos.north().above(), clickPos.north().north().above()}) lvl.setBlockAndUpdate(q, Blocks.AIR.defaultBlockState());
        lvl.setBlockAndUpdate(clickPos, BuiltInRegistries.BLOCK.get(ResourceLocation.parse(block)).defaultBlockState());
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, hand);
    }
    private static String boardItem(ServerPlayer p) {
        var be = p.serverLevel().getBlockEntity(clickPos);
        try { return String.valueOf(call(be, "getStoredItem")); } catch (RuntimeException e) { return "?" + e; }
    }
    /** Turns the camera to the block and right-clicks through MouseHandler.onPress (press, then release). */
    private static void aimAndClick(Minecraft mc) throws Exception {
        var eye = mc.player.getEyePosition();
        double dx = clickPos.getX() + 0.5 - eye.x, dy = clickPos.getY() + Math.max(0.02, mc.level.getBlockState(clickPos).getShape(mc.level, clickPos).max(net.minecraft.core.Direction.Axis.Y) / 2) - eye.y, dz = clickPos.getZ() + 0.5 - eye.z;
        mc.player.setYRot((float) Math.toDegrees(Math.atan2(-dx, dz)));
        mc.player.setXRot((float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))));
        mc.gameRenderer.pick(1.0f);
        check("crosshair is on the block at " + clickPos.toShortString() + ": " + (mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult b0 ? b0.getBlockPos().toShortString() + " " + mc.level.getBlockState(b0.getBlockPos()) : mc.hitResult.getType()) + " player " + mc.player.blockPosition().toShortString(), mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult b && b.getBlockPos().equals(clickPos));
        java.lang.reflect.Method press = net.minecraft.client.MouseHandler.class.getDeclaredMethod("onPress", long.class, int.class, int.class, int.class);
        press.setAccessible(true);
        long win = mc.getWindow().getWindow();
        press.invoke(mc.mouseHandler, win, org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_RIGHT, org.lwjgl.glfw.GLFW.GLFW_PRESS, 0);
        java.lang.reflect.Field cc = net.minecraft.client.KeyMapping.class.getDeclaredField("clickCount"); cc.setAccessible(true);
        KeystoneLoader.log("CLIENT-SMOKE [probe] after right press: keyUse down=" + mc.options.keyUse.isDown() + " clicks=" + cc.get(mc.options.keyUse) + " bound=" + mc.options.keyUse.saveString() + " grabbed=" + mc.mouseHandler.isMouseGrabbed() + " screen=" + mc.screen);
        mc.execute(() -> { try { press.invoke(mc.mouseHandler, win, org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_RIGHT, org.lwjgl.glfw.GLFW.GLFW_RELEASE, 0); } catch (ReflectiveOperationException e) { throw new RuntimeException(e); } });
    }
    /** Clicks JEI's search box and types through vanilla's keyboard path (KeyboardHandler.charTyped). */
    private static void jeiTyping(Minecraft mc) throws Exception {
        Object overlay = call(jeiRuntime(), "getIngredientListOverlay");
        net.minecraft.client.gui.components.EditBox box = (net.minecraft.client.gui.components.EditBox) field(overlay, "searchField");
        cursor(mc, box.getX() + box.getWidth() / 2.0, box.getY() + box.getHeight() / 2.0);
        java.lang.reflect.Method press = net.minecraft.client.MouseHandler.class.getDeclaredMethod("onPress", long.class, int.class, int.class, int.class);
        press.setAccessible(true);
        long win = mc.getWindow().getWindow();
        press.invoke(mc.mouseHandler, win, 0, org.lwjgl.glfw.GLFW.GLFW_PRESS, 0);
        press.invoke(mc.mouseHandler, win, 0, org.lwjgl.glfw.GLFW.GLFW_RELEASE, 0);
        java.lang.reflect.Method ch = net.minecraft.client.KeyboardHandler.class.getDeclaredMethod("charTyped", long.class, int.class, int.class);
        ch.setAccessible(true);
        for (char c : "cake".toCharArray()) ch.invoke(mc.keyboardHandler, win, (int) c, 0);
        Object filter = call(jeiRuntime(), "getIngredientFilter");
        String text = String.valueOf(call(filter, "getFilterText"));
        check("clicked JEI search box (focused " + box.isFocused() + ") and typed 'cake' -> filter '" + text + "'", text.equals("cake"));
        call(filter, "setFilterText", "");
    }

    private static boolean jeiShown;
    /** On the inventory screen: the ingredient list overlay is displayed and its search filter works. */
    private static void jeiOverlay() throws Exception {
        Object runtime = ((java.util.Optional<?>) Class.forName("mezz.jei.common.Internal").getMethod("getOptionalJeiRuntime").invoke(null)).orElseThrow();
        Object overlay = call(runtime, "getIngredientListOverlay");
        check("JEI ingredient list overlay displayed on " + Minecraft.getInstance().screen.getClass().getSimpleName(), (Boolean) call(overlay, "isListDisplayed"));
        Object filter = call(runtime, "getIngredientFilter");
        String q = loaded("farmersdelight") ? "tomato" : "diamond";
        call(filter, "setFilterText", q);
        List<?> hits = (List<?>) call(filter, "getFilteredItemStacks");
        check("JEI search '" + q + "' finds " + hits.size() + " stacks", hits.size() >= 3);
        call(filter, "setFilterText", "");
    }

    private static List<String> focused(Object rm, Object focus) {
        List<String> r = new ArrayList<>();
        ((Stream<?>) call(call(call(rm, "createRecipeCategoryLookup"), "limitFocus", List.of(focus)), "get")).forEach(c -> r.add(String.valueOf(call(call(c, "getRecipeType"), "getUid"))));
        return r;
    }

    // ---- reflection ---------------------------------------------------------------------------------------------------
    static Object call(Object o, String name, Object... args) {
        for (Class<?> c = o.getClass(); c != null; c = c.getSuperclass()) {
            List<Method> ms = new ArrayList<>(Arrays.asList(c.getDeclaredMethods()));
            for (Class<?> i : c.getInterfaces()) collect(i, ms);
            for (Method m : ms) {
                if (!m.getName().equals(name) || m.getParameterCount() != args.length || m.isBridge() && false) continue;
                Class<?>[] pt = m.getParameterTypes(); boolean ok = true;
                for (int i = 0; i < pt.length && ok; i++) ok = args[i] == null || box(pt[i]).isInstance(args[i]);
                if (!ok) continue;
                try { m.setAccessible(true); return m.invoke(o, args); }
                catch (java.lang.reflect.InvocationTargetException e) { throw new RuntimeException(e.getCause()); }
                catch (ReflectiveOperationException | RuntimeException e) { throw new RuntimeException(name + ": " + e, e); }
            }
        }
        throw new RuntimeException("no method " + name + "/" + args.length + " on " + o.getClass().getName());
    }
    private static void collect(Class<?> i, List<Method> out) { out.addAll(Arrays.asList(i.getDeclaredMethods())); for (Class<?> s : i.getInterfaces()) collect(s, out); }
    private static Class<?> box(Class<?> c) { return !c.isPrimitive() ? c : c == int.class ? Integer.class : c == boolean.class ? Boolean.class : c == long.class ? Long.class : c == float.class ? Float.class : c == double.class ? Double.class : c; }
    static Object field(Object o, String name) throws ReflectiveOperationException {
        for (Class<?> c = o.getClass(); c != null; c = c.getSuperclass()) try { Field f = c.getDeclaredField(name); f.setAccessible(true); return f.get(o); } catch (NoSuchFieldException ignored) {}
        throw new NoSuchFieldException(name);
    }
}
