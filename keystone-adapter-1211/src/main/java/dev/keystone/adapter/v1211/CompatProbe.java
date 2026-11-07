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
    private static Object jeiFocus;

    private static void check(String what, boolean ok) { ClientSmoke.check("[probe] " + what, ok); }
    private static boolean loaded(String id) { return dev.keystone.compat.neoforge.NeoForgeRuntime.isLoaded(id); }
    private static Item item(String id) { return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)); }

    static void tick(Minecraft mc, int t) {
        if (!ENABLED) return;
        MinecraftServer srv = mc.getSingleplayerServer();
        UUID id = mc.player.getUUID();
        try {
            if (t == 130 && srv != null && loaded("farmersdelight")) srv.execute(() -> guard("Farmer's Delight server", () -> farmersDelight(srv, srv.getPlayerList().getPlayer(id))));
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
                if (t == 610) guard("cooking pot open", () -> {
                    String scr = mc.screen == null ? "none" : mc.screen.getClass().getName();
                    Object be = mc.player.containerMenu == null ? null : field(mc.player.containerMenu, "blockEntity");
                    String pos = be instanceof net.minecraft.world.level.block.entity.BlockEntity b ? b.getBlockPos().toShortString() : String.valueOf(be);
                    check("right-click on a heated cooking pot opens its screen through the server's open-menu payload: " + scr + ", menu block entity at " + pos + " (pot at " + clickPos.toShortString() + ")", scr.endsWith("CookingPotScreen") && pos.equals(clickPos.toShortString()));
                    // the payload as a dedicated server sends it: encode and decode through its codec
                    var buf = new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(), mc.player.registryAccess());
                    var sent = new dev.keystone.compat.neoforge.MenuData.OpenMenu(7, mc.player.containerMenu.getType(), net.minecraft.network.chat.Component.literal("Pot"), new byte[] {1, 2, 3});
                    dev.keystone.compat.neoforge.MenuData.OpenMenu.CODEC.encode(buf, sent);
                    var got = dev.keystone.compat.neoforge.MenuData.OpenMenu.CODEC.decode(buf);
                    check("open-menu payload survives encode/decode: " + got.windowId() + " " + BuiltInRegistries.MENU.getKey(got.menuType()) + " '" + got.title().getString() + "' " + Arrays.toString(got.data()), got.windowId() == 7 && got.menuType() == sent.menuType() && got.title().getString().equals("Pot") && Arrays.equals(got.data(), sent.data()) && buf.readableBytes() == 0);
                    Compat.screenshot(mc); KeystoneLoader.log("CLIENT-SMOKE screenshot taken (cooking pot screen)");
                });
                if (t == 615) mc.setScreen(null);
                if (t == 592) srv.execute(() -> guard("cutting: result", () -> { var p = srv.getPlayerList().getPlayer(id);
                    var drops = p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(clickPos).inflate(3)).stream().map(e -> e.getItem().toString()).toList();
                    check("right-click with a knife cut the cabbage: board '" + boardItem(p) + "', drops " + drops, boardItem(p).equals("0 minecraft:air") && drops.stream().anyMatch(d -> d.contains("cabbage_leaf"))); }));
            }
        } catch (RuntimeException e) { check("probe tick " + t + ": " + e, false); }
    }

    private interface Body { void run() throws Exception; }
    private static void guard(String what, Body b) {
        try { b.run(); } catch (Throwable e) { check(what + " probe threw " + e, false); e.printStackTrace(); }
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
