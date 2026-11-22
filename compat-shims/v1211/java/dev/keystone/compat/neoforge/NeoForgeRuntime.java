package dev.keystone.compat.neoforge;

import dev.keystone.compat.GameHooks;
import dev.keystone.compat.LoaderEvents;
import dev.keystone.compat.fabric.FabricLoaderImpl;
import dev.keystone.loader.compat.CompatRuntime;
import dev.keystone.loader.compat.ConvertedMod;
import java.lang.reflect.Constructor;
import java.util.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.*;
import net.neoforged.fml.*;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.IModBusEvent;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.fml.event.lifecycle.*;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.fml.loading.moddiscovery.*;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Starts converted NeoForge mods: constructs {@code @Mod} classes (with IEventBus/ModContainer/Dist arguments),
 * registers {@code @EventBusSubscriber} classes, performs DeferredRegisters, loads configs and fires lifecycle events.
 */
public final class NeoForgeRuntime implements CompatRuntime {
    public static final String NEOFORGE_VERSION = "21.1.0"; // not26x
    //26x public static final String NEOFORGE_VERSION = "26.3.0.102";
    private static final Map<String, Container> CONTAINERS = new LinkedHashMap<>();
    private static final List<ModConfig> CONFIGS = new ArrayList<>();
    private static boolean hooked;

    /** A NeoForge mod's container with its own mod bus. */
    public static final class Container extends net.neoforged.fml.javafmlmod.FMLModContainer {
        final Bus bus;
        final List<Object> instances = new ArrayList<>();
        Container(ModInfo info) { super(info); bus = new Bus(info.getModId() + " mod bus"); }
        @Override public IEventBus getEventBus() { return bus; }
    }

    @Override public String loader() { return "neoforge"; }

    public static Collection<Container> containers() { return Collections.unmodifiableCollection(CONTAINERS.values()); }
    public static Container container(String id) { return CONTAINERS.get(id); }
    public static boolean isLoaded(String id) { return CONTAINERS.containsKey(id) || id.equals("neoforge") || FabricLoaderImpl.INSTANCE.isModLoaded(id); }
    public static List<ModFileInfo> files() { List<ModFileInfo> r = new ArrayList<>(); for (Container c : CONTAINERS.values()) r.add(((ModInfo) c.getModInfo()).getOwningFile()); return r; }
    public static void addConfig(ModConfig c) { synchronized (CONFIGS) { CONFIGS.add(c); } if (c.getType() == ModConfig.Type.STARTUP) load(c); }
    private static Dist dist() { return FMLLoader.getDist(); } // not26x
    //26x private static Dist dist() { return net.neoforged.fml.loading.FMLEnvironment.getDist(); }

    @Override public void init(ConvertedMod mod, String phase) throws Throwable {
        if (!hooked) { hooked = true; GameHooks.loader = new Events(); Conditions.registerBuiltins(); GlobalLoot.registerBuiltins();
            CustomIngredients.registerBuiltins(); // not26x
            BiomeModifierLoader.registerBuiltins(); // not26x
        }
        if (!phase.equals("main")) return;
        String id = mod.originalId;
        ModInfo info = new ModInfo(id, mod.name, mod.version, mod.description);
        new ModFileInfo(info, mod.jar);
        Container c = new Container(info);
        CONTAINERS.put(id, c);
        ModLoadingContext.keystone$setActive(c);
        try {
            for (String e : mod.entry("subscriber")) {
                String[] p = e.split("\\|", -1);
                if (!matches(p.length > 2 ? p[2] : "")) continue;
                Class<?> cls = Class.forName(p[0], true, getClass().getClassLoader());
                // As NeoForge does: each listener goes to the bus its event belongs to (IModBusEvent -> mod bus), whatever
                // bus the annotation names (FD's client subscriber omits bus= yet listens to mod-bus registration events).
                java.util.function.Predicate<Class<?>> onModBus = IModBusEvent.class::isAssignableFrom;
                ((Bus) c.bus).register(cls, onModBus);
                if (NeoForge.EVENT_BUS instanceof Bus g) g.register(cls, onModBus.negate()); else NeoForge.EVENT_BUS.register(cls);
            }
            for (String e : mod.entry("mod")) {
                String cls = e.substring(0, e.indexOf('=')); String rest = e.substring(e.indexOf('=') + 1);
                String dists = rest.contains("|") ? rest.substring(rest.indexOf('|') + 1) : "";
                if (!matches(dists)) continue;
                c.instances.add(construct(Class.forName(cls, true, getClass().getClassLoader()), c));
            }
        } finally { ModLoadingContext.keystone$setActive(null); }
    }

    private static boolean matches(String dists) { return dists.isEmpty() || Arrays.asList(dists.split(",")).contains(dist().name()); }

    private static Object construct(Class<?> cls, Container c) throws Throwable {
        Constructor<?> best = null;
        for (Constructor<?> k : cls.getDeclaredConstructors()) {
            boolean ok = true;
            for (Class<?> t : k.getParameterTypes()) ok &= t == IEventBus.class || t == ModContainer.class || t == Dist.class || t == Container.class || t == net.neoforged.fml.javafmlmod.FMLModContainer.class;
            if (ok && (best == null || k.getParameterCount() > best.getParameterCount())) best = k;
        }
        if (best == null) throw new IllegalStateException(cls.getName() + " has no constructor NeoForge could call (only IEventBus, ModContainer and Dist arguments are supported)");
        Object[] args = new Object[best.getParameterCount()];
        Class<?>[] ts = best.getParameterTypes();
        for (int i = 0; i < args.length; i++) args[i] = ts[i] == IEventBus.class ? c.bus : ts[i] == Dist.class ? dist() : c;
        best.setAccessible(true);
        try { return best.newInstance(args); } catch (java.lang.reflect.InvocationTargetException e) { throw e.getCause(); }
    }

    private static final java.util.Set<String> FAILED = java.util.concurrent.ConcurrentHashMap.newKeySet();

    /** Posts the same event instance to every loaded NeoForge mod bus. */
    public static void postAll(Event e) { postMod(c -> e); }

    private static void postMod(java.util.function.Function<Container, ? extends Event> f) {
        for (Container c : CONTAINERS.values()) {
            if (FAILED.contains(c.getModId())) continue;
            // Official NeoForge sets the active container while dispatching each mod-bus event.
            ModLoadingContext.keystone$setActive(c);
            try { c.bus.post(f.apply(c)); }
            catch (VirtualMachineError t) { throw t; }
            catch (RuntimeException | Error t) {
                // this mod fails (the server refuses to start, the client lists it); the others still load
                FAILED.add(c.getModId());
                dev.keystone.loader.KeystoneLoader.compatFailure(c.getModId(), c.getModId(), "", "run its NeoForge setup events", t);
            } finally { ModLoadingContext.keystone$setActive(null); }
        }
    }

    private static void load(ModConfig c) {
        if (c.getSpec() instanceof ModConfigSpec s && !s.isLoaded()) {
            s.keystone$load(c.getFullPath());
            Container k = CONTAINERS.get(c.getModId());
            if (k != null) k.bus.post(new ModConfigEvent.Loading(c));
        }
    }

    private static void loadConfigs(ModConfig.Type... types) {
        List<ModConfig> l; synchronized (CONFIGS) { l = new ArrayList<>(CONFIGS); }
        List<ModConfig.Type> want = Arrays.asList(types);
        for (ModConfig c : l) if (want.contains(c.getType())) load(c);
    }

    @Override public void afterPhase(String phase) {
        if (CONTAINERS.isEmpty()) return;
        if (phase.equals("main")) {
            postMod(net.neoforged.fml.event.lifecycle.FMLConstructModEvent::new);
//26x             postMod(c -> new net.neoforged.neoforge.registries.NewRegistryEvent());
//26x             net.neoforged.neoforge.registries.NewDatapackRegistryEvent.keystone$fire(e -> postMod(c -> e));
            DeferredRegister.keystone$registerAll();
            for (net.minecraft.core.Registry<?> r : ModRegistries.builtInRegistries()) postMod(c -> new net.neoforged.neoforge.registries.RegisterEvent(r.key(), r));
            loadConfigs(ModConfig.Type.COMMON, ModConfig.Type.STARTUP); // not26x
            //26x loadConfigs(ModConfig.Type.LOCAL, ModConfig.Type.STARTUP);
            // NeoForge posts this after registration (RegistrationEvents.modifyComponents), one event for all mods; after the
            // common configs load, since listeners read them (Farmer's Delight: stackable soups, rabbit stew buff)
            { net.neoforged.neoforge.event.ModifyDefaultComponentsEvent mdc = new net.neoforged.neoforge.event.ModifyDefaultComponentsEvent(); postMod(c -> mdc); }
            if (dist().isClient()) loadConfigs(ModConfig.Type.CLIENT);
            postMod(c -> new net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent());
            //26x dev.keystone.compat.neoforge.NeoForgePayloads.registerCodecs();
            MenuData.register();
            postMod(c -> new net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent());
            postMod(c -> new net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent());
            postMod(FMLCommonSetupEvent::new);
            postMod(InterModEnqueueEvent::new);
            postMod(InterModProcessEvent::new);
            if (!dist().isClient()) { postMod(FMLDedicatedServerSetupEvent::new); postMod(FMLLoadCompleteEvent::new); }
        } else if (phase.equals("client")) {
            NeoClientSetup.run();
            postMod(FMLLoadCompleteEvent::new);
            GameHooks.clientStarted();
        }
    }

    /** Client setup, kept in its own class so the server never loads client types. */
    static final class NeoClientSetup {
        static void run() {
            postMod(c -> new net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent()); // not26x
            { // NeoForge posts this from ClientHooks.initClientHooks via RecipeBookManager.init (one event, every mod in order). // not26x
                net.neoforged.neoforge.client.RecipeBookManager.Pending books = net.neoforged.neoforge.client.RecipeBookManager.begin(); // not26x
                postMod(c -> books.event()); // not26x
                books.finish(); // not26x
            } // not26x
            postMod(c -> new net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent()); // not26x
            postMod(c -> new net.neoforged.neoforge.client.event.RegisterGuiLayersEvent()); // not26x
            postMod(c -> new net.neoforged.neoforge.client.event.RegisterClientTooltipComponentFactoriesEvent()); // not26x
            postMod(c -> new net.neoforged.neoforge.client.event.RegisterMenuScreensEvent()); // not26x
            postMod(c -> new net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterLayerDefinitions()); // not26x
            postMod(c -> new net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers()); // not26x
            postMod(c -> new net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent()); // not26x
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance(); // not26x
            if (mc.getBlockColors() != null) postMod(c -> new net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Block(mc.getBlockColors())); // not26x
            if (mc.itemColors != null) postMod(c -> new net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Item(mc.itemColors, mc.getBlockColors())); // not26x
            if (mc.getResourceManager() instanceof net.minecraft.server.packs.resources.ReloadableResourceManager rrm) // not26x
                postMod(c -> new net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent(rrm)); // not26x
            postMod(FMLClientSetupEvent::new); // not26x
            NeoClientHooks.install(); // not26x
            dev.keystone.compat.ScreenHooks.neo = true; // not26x
            //26x net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
            //26x postMod(c -> new net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent());
            //26x dev.keystone.compat.neoforge.NeoForgePayloads.registerClientHandlers();
            //26x postMod(c -> new net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent());
            //26x postMod(c -> new net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent(mc.options));
            //26x if (mc.gui.hud instanceof dev.keystone.compat.neoforge.HudAccess hud) hud.initModdedOverlays();
            //26x postMod(c -> new net.neoforged.neoforge.client.event.RegisterClientTooltipComponentFactoriesEvent(dev.keystone.compat.neoforge.TooltipFactories.MAP));
            //26x postMod(c -> new net.neoforged.neoforge.client.event.RegisterMenuScreensEvent(net.minecraft.client.gui.screens.MenuScreens.SCREENS));
            //26x postMod(c -> new net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterLayerDefinitions());
            //26x postMod(c -> new net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers());
            //26x postMod(c -> new net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent(mc.particleEngine.resourceManager));
            //26x if (mc.getBlockColors() != null) postMod(c -> new net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.BlockTintSources(mc.getBlockColors()));
            //26x if (mc.getResourceManager() instanceof net.minecraft.server.packs.resources.ReloadableResourceManager rrm) {
            //26x     var ev = new net.neoforged.neoforge.client.event.AddClientReloadListenersEvent(rrm);
            //26x     postMod(c -> ev);
            //26x     ev.keystone$sorted().forEach(rrm::registerReloadListener);
            //26x }
            //26x postMod(FMLClientSetupEvent::new);
            //26x NeoClientHooks.install();
            //26x dev.keystone.compat.ScreenHooks.neo = true;
        }
    }

    /** Game events into NeoForge.EVENT_BUS (and mod-bus creative tab contents). */
    static final class Events implements LoaderEvents {
        private static final IEventBus B = NeoForge.EVENT_BUS;
        public void serverStarting(net.minecraft.server.MinecraftServer s) {
            loadConfigs(ModConfig.Type.SERVER); // not26x
            //26x loadConfigs(ModConfig.Type.SYNCED);
            // as NeoForge: biome modifiers run before ServerAboutToStartEvent, trades are rebuilt when server data loads
            try { BiomeModifierLoader.apply(s); } catch (RuntimeException e) { org.slf4j.LoggerFactory.getLogger("Keystone").warn("NeoForge biome modifiers failed", e); } // not26x
            try { Trades.load(s.registryAccess()); } catch (RuntimeException e) { org.slf4j.LoggerFactory.getLogger("Keystone").warn("NeoForge trade events failed", e); } // not26x
            B.post(new net.neoforged.neoforge.event.server.ServerAboutToStartEvent(s)); }
        public void serverStarted(net.minecraft.server.MinecraftServer s) { net.neoforged.neoforge.server.permission.PermissionAPI.initializePermissionAPI(); B.post(new net.neoforged.neoforge.event.server.ServerStartingEvent(s)); B.post(new net.neoforged.neoforge.event.server.ServerStartedEvent(s)); }
        public void serverStopping(net.minecraft.server.MinecraftServer s) { B.post(new net.neoforged.neoforge.event.server.ServerStoppingEvent(s)); }
        public void serverStopped(net.minecraft.server.MinecraftServer s) { B.post(new net.neoforged.neoforge.event.server.ServerStoppedEvent(s)); }
        public void serverTick(net.minecraft.server.MinecraftServer s, boolean start) { B.post(start ? new net.neoforged.neoforge.event.tick.ServerTickEvent.Pre(s) : new net.neoforged.neoforge.event.tick.ServerTickEvent.Post(s)); }
        public void levelTick(net.minecraft.server.level.ServerLevel w, boolean start) {
            B.post(start ? new net.neoforged.neoforge.event.tick.LevelTickEvent.Pre(w) : new net.neoforged.neoforge.event.tick.LevelTickEvent.Post(w));
            for (net.minecraft.server.level.ServerPlayer p : new ArrayList<>(w.players()))
                B.post(start ? new net.neoforged.neoforge.event.tick.PlayerTickEvent.Pre(p) : new net.neoforged.neoforge.event.tick.PlayerTickEvent.Post(p));
        }
        public void levelLoad(net.minecraft.server.level.ServerLevel w) { B.post(new net.neoforged.neoforge.event.level.LevelEvent.Load(w)); }
        public void commands(com.mojang.brigadier.CommandDispatcher<net.minecraft.commands.CommandSourceStack> d, net.minecraft.commands.CommandBuildContext ctx, net.minecraft.commands.Commands.CommandSelection sel) { B.post(new net.neoforged.neoforge.event.RegisterCommandsEvent(d, sel, ctx)); }
        public void join(net.minecraft.server.level.ServerPlayer p) { B.post(new net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent(p)); }
        public void leave(net.minecraft.server.level.ServerPlayer p) { B.post(new net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent(p)); }
        public boolean useBlock(net.minecraft.server.level.ServerPlayer p, net.minecraft.world.level.Level w, net.minecraft.world.InteractionHand h, net.minecraft.world.phys.BlockHitResult hit) { return B.post(new net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock(p, h, hit.getBlockPos(), hit)).isCanceled(); }
        public boolean useItem(net.minecraft.server.level.ServerPlayer p, net.minecraft.world.level.Level w, net.minecraft.world.InteractionHand h, net.minecraft.world.item.ItemStack st) { return B.post(new net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickItem(p, h)).isCanceled(); }
        public boolean breakBlock(net.minecraft.server.level.ServerPlayer p, net.minecraft.world.level.Level w, net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState st) { return B.post(new net.neoforged.neoforge.event.level.BlockEvent.BreakEvent(w, pos, st, p)).isCanceled(); }
        public void placed(net.minecraft.server.level.ServerPlayer p, net.minecraft.world.level.Level w, net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState st) { B.post(new net.neoforged.neoforge.event.level.BlockEvent.EntityPlaceEvent(w, pos, st, p)); }
        public boolean damage(net.minecraft.world.entity.LivingEntity e, net.minecraft.world.damagesource.DamageSource s, float a) {
            var ev = B.post(new net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent(e, s, a));
            if (!ev.isCanceled() && ev.getAmount() != a) NeoHooks.incoming(e, ev.getAmount());
            return ev.isCanceled();
        }
        public void death(net.minecraft.world.entity.LivingEntity e, net.minecraft.world.damagesource.DamageSource s) { B.post(new net.neoforged.neoforge.event.entity.living.LivingDeathEvent(e, s)); }
        public boolean chat(net.minecraft.server.level.ServerPlayer p, String m) { return B.post(new net.neoforged.neoforge.event.ServerChatEvent(p, m, net.minecraft.network.chat.Component.literal(m))).isCanceled(); }
        public void reloadListeners(List<net.minecraft.server.packs.resources.PreparableReloadListener> out) { out.add(GlobalLoot.LISTENER); out.addAll(B.post(new net.neoforged.neoforge.event.AddReloadListenerEvent()).getListeners()); } // not26x
        //26x public void reloadListeners(List<net.minecraft.server.packs.resources.PreparableReloadListener> out) { out.add(GlobalLoot.LISTENER); ServerReloads.add(B, out); }
        public void tabContents(net.minecraft.world.item.CreativeModeTab tab, net.minecraft.resources.ResourceKey<net.minecraft.world.item.CreativeModeTab> key, net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroupEntries entries) {
            if (key == null) return;
            for (Container c : CONTAINERS.values()) c.bus.post(new net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent(tab, key, entries));
        }
        public void clientTick(boolean start) { if (start) ClientPatched.bindPendingParticleSprites(); B.post(start ? new net.neoforged.neoforge.client.event.ClientTickEvent.Pre() : new net.neoforged.neoforge.client.event.ClientTickEvent.Post()); } // not26x
        public void clientLogin() { B.post(new net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingIn()); } // not26x
        public void clientLogout() { B.post(new net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut()); } // not26x
        //26x public void clientTick(boolean start) { B.post(start ? new net.neoforged.neoforge.client.event.ClientTickEvent.Pre() : new net.neoforged.neoforge.client.event.ClientTickEvent.Post()); }
        //26x public void clientLogin() {
        //26x     net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        //26x     net.minecraft.network.Connection c = mc.getConnection() != null ? mc.getConnection().getConnection() : null;
        //26x     B.post(new net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingIn(mc.gameMode, mc.player, c));
        //26x     dev.keystone.compat.neoforge.NeoRecipeClient.onLogin();
        //26x }
        //26x public void clientLogout() {
        //26x     net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        //26x     net.minecraft.network.Connection c = mc.getConnection() != null ? mc.getConnection().getConnection() : null;
        //26x     B.post(new net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut(mc.gameMode, mc.player, c));
        //26x     dev.keystone.compat.neoforge.NeoRecipeClient.onLogout();
        //26x }
    }
}
