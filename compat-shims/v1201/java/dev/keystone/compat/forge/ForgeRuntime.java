package dev.keystone.compat.forge;

import dev.keystone.compat.GameHooks;
import dev.keystone.compat.LoaderEvents;
import dev.keystone.compat.fabric.FabricLoaderImpl;
import dev.keystone.loader.compat.CompatRuntime;
import dev.keystone.loader.compat.ConvertedMod;
import java.lang.reflect.Constructor;
import java.util.*;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.*;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.IModBusEvent;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.fml.event.lifecycle.*;
import net.minecraftforge.fml.loading.FMLLoader;
import net.minecraftforge.fml.loading.moddiscovery.*;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.registries.DeferredRegister;

/**
 * Starts converted Forge 1.20.1 mods: constructs {@code @Mod} classes (with IEventBus/ModContainer/Dist arguments),
 * registers {@code @EventBusSubscriber} classes, performs DeferredRegisters, loads configs and fires lifecycle events.
 */
public final class ForgeRuntime implements CompatRuntime {
    public static final String FORGE_VERSION = "47.3.0";
    private static final Map<String, Container> CONTAINERS = new LinkedHashMap<>();
    private static final List<ModConfig> CONFIGS = new ArrayList<>();
    private static boolean hooked;

    /** A Forge mod's container with its own mod bus. */
    public static final class Container extends ModContainer {
        final ForgeBus bus;
        final List<Object> instances = new ArrayList<>();
        Container(ModInfo info) { super(info); bus = new ForgeBus(info.getModId() + " mod bus"); }
        @Override public IEventBus getEventBus() { return bus; }
    }

    @Override public String loader() { return "forge"; }

    public static Collection<Container> containers() { return Collections.unmodifiableCollection(CONTAINERS.values()); }
    public static Container container(String id) { return CONTAINERS.get(id); }
    public static boolean isLoaded(String id) { return CONTAINERS.containsKey(id) || id.equals("forge") || FabricLoaderImpl.INSTANCE.isModLoaded(id); }
    public static List<ModFileInfo> files() { List<ModFileInfo> r = new ArrayList<>(); for (Container c : CONTAINERS.values()) r.add(((ModInfo) c.getModInfo()).getOwningFile()); return r; }
    public static void addConfig(ModConfig c) { synchronized (CONFIGS) { CONFIGS.add(c); } if (c.getType() == ModConfig.Type.STARTUP) load(c); }
    private static Dist dist() { return FMLLoader.getDist(); }

    @Override public void init(ConvertedMod mod, String phase) throws Throwable {
        if (!hooked) { hooked = true; GameHooks.loader = new Events(); }
        if (!phase.equals("main")) return;
        String id = mod.originalId;
        ModInfo info = new ModInfo(id, mod.name, mod.version, mod.description);
        new ModFileInfo(info);
        Container c = new Container(info);
        CONTAINERS.put(id, c);
        ModLoadingContext.keystone$setActive(c);
        try {
            for (String e : mod.entry("subscriber")) {
                String[] p = e.split("\\|", -1);
                if (!matches(p.length > 2 ? p[2] : "")) continue;
                Class<?> cls = Class.forName(p[0], true, getClass().getClassLoader());
                (p[1].equals("MOD") ? c.bus : MinecraftForge.EVENT_BUS).register(cls);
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
            for (Class<?> t : k.getParameterTypes()) ok &= t == IEventBus.class || t == ModContainer.class || t == Dist.class || t == Container.class;
            if (ok && (best == null || k.getParameterCount() > best.getParameterCount())) best = k;
        }
        if (best == null) throw new IllegalStateException(cls.getName() + " has no constructor Forge could call (only IEventBus, ModContainer and Dist arguments are supported)");
        Object[] args = new Object[best.getParameterCount()];
        Class<?>[] ts = best.getParameterTypes();
        for (int i = 0; i < args.length; i++) args[i] = ts[i] == IEventBus.class ? c.bus : ts[i] == Dist.class ? dist() : c;
        best.setAccessible(true);
        try { return best.newInstance(args); } catch (java.lang.reflect.InvocationTargetException e) { throw e.getCause(); }
    }

    private static final java.util.Set<String> FAILED = java.util.concurrent.ConcurrentHashMap.newKeySet();

    private static void postMod(java.util.function.Function<Container, ? extends Event> f) {
        for (Container c : CONTAINERS.values()) {
            if (FAILED.contains(c.getModId())) continue;
            try { c.bus.post(f.apply(c)); }
            catch (VirtualMachineError t) { throw t; }
            catch (RuntimeException | Error t) {
                // this mod fails (the server refuses to start, the client lists it); the others still load
                FAILED.add(c.getModId());
                dev.keystone.loader.KeystoneLoader.compatFailure(c.getModId(), c.getModId(), "", "run its Forge setup events", t);
            }
        }
    }

    private static void load(ModConfig c) {
        if (c.getSpec() instanceof ForgeConfigSpec s && !s.isLoaded()) {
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
            DeferredRegister.keystone$registerAll();
            loadConfigs(ModConfig.Type.COMMON, ModConfig.Type.STARTUP);
            if (dist().isClient()) loadConfigs(ModConfig.Type.CLIENT);
            postMod(FMLCommonSetupEvent::new);
            postMod(InterModEnqueueEvent::new);
            postMod(InterModProcessEvent::new);
            if (!dist().isClient()) { postMod(FMLDedicatedServerSetupEvent::new); postMod(FMLLoadCompleteEvent::new); }
        } else if (phase.equals("client")) {
            ForgeClientSetup.run();
            postMod(FMLLoadCompleteEvent::new);
            GameHooks.clientStarted();
        }
    }

    /** Client setup, kept in its own class so the server never loads client types. */
    static final class ForgeClientSetup {
        static void run() {
            postMod(c -> new net.minecraftforge.client.event.RegisterKeyMappingsEvent());
            postMod(c -> new net.minecraftforge.client.event.RegisterGuiOverlaysEvent());
            postMod(c -> new net.minecraftforge.client.event.RegisterClientTooltipComponentFactoriesEvent());
            postMod(FMLClientSetupEvent::new);
            ForgeClientHooks.install();
        }
    }

    /** Game events into MinecraftForge.EVENT_BUS (and mod-bus creative tab contents). */
    static final class Events implements LoaderEvents {
        private static final IEventBus B = MinecraftForge.EVENT_BUS;
        private static final java.util.function.BooleanSupplier T = () -> true;
        public void serverStarting(net.minecraft.server.MinecraftServer s) { loadConfigs(ModConfig.Type.SERVER); B.post(new net.minecraftforge.event.server.ServerAboutToStartEvent(s)); }
        public void serverStarted(net.minecraft.server.MinecraftServer s) { B.post(new net.minecraftforge.event.server.ServerStartingEvent(s)); B.post(new net.minecraftforge.event.server.ServerStartedEvent(s)); }
        public void serverStopping(net.minecraft.server.MinecraftServer s) { B.post(new net.minecraftforge.event.server.ServerStoppingEvent(s)); }
        public void serverStopped(net.minecraft.server.MinecraftServer s) { B.post(new net.minecraftforge.event.server.ServerStoppedEvent(s)); }
        public void serverTick(net.minecraft.server.MinecraftServer s, boolean start) { B.post(new net.minecraftforge.event.TickEvent.ServerTickEvent(start ? net.minecraftforge.event.TickEvent.Phase.START : net.minecraftforge.event.TickEvent.Phase.END, T, s)); }
        public void levelTick(net.minecraft.server.level.ServerLevel w, boolean start) {
            net.minecraftforge.event.TickEvent.Phase ph = start ? net.minecraftforge.event.TickEvent.Phase.START : net.minecraftforge.event.TickEvent.Phase.END;
            B.post(new net.minecraftforge.event.TickEvent.LevelTickEvent(net.minecraftforge.fml.LogicalSide.SERVER, ph, w, T));
            for (net.minecraft.server.level.ServerPlayer p : new ArrayList<>(w.players())) B.post(new net.minecraftforge.event.TickEvent.PlayerTickEvent(ph, p));
        }
        public void levelLoad(net.minecraft.server.level.ServerLevel w) { B.post(new net.minecraftforge.event.level.LevelEvent.Load(w)); }
        public void commands(com.mojang.brigadier.CommandDispatcher<net.minecraft.commands.CommandSourceStack> d, net.minecraft.commands.CommandBuildContext ctx, net.minecraft.commands.Commands.CommandSelection sel) { B.post(new net.minecraftforge.event.RegisterCommandsEvent(d, sel, ctx)); }
        public void join(net.minecraft.server.level.ServerPlayer p) { B.post(new net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent(p)); }
        public void leave(net.minecraft.server.level.ServerPlayer p) { B.post(new net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent(p)); }
        public boolean useBlock(net.minecraft.server.level.ServerPlayer p, net.minecraft.world.level.Level w, net.minecraft.world.InteractionHand h, net.minecraft.world.phys.BlockHitResult hit) { return B.post(new net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock(p, h, hit.getBlockPos(), hit)); }
        public boolean useItem(net.minecraft.server.level.ServerPlayer p, net.minecraft.world.level.Level w, net.minecraft.world.InteractionHand h, net.minecraft.world.item.ItemStack st) { return B.post(new net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickItem(p, h)); }
        public boolean breakBlock(net.minecraft.server.level.ServerPlayer p, net.minecraft.world.level.Level w, net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState st) { return B.post(new net.minecraftforge.event.level.BlockEvent.BreakEvent(w, pos, st, p)); }
        public void placed(net.minecraft.server.level.ServerPlayer p, net.minecraft.world.level.Level w, net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState st) { B.post(new net.minecraftforge.event.level.BlockEvent.EntityPlaceEvent(w, pos, st, p)); }
        public boolean damage(net.minecraft.world.entity.LivingEntity e, net.minecraft.world.damagesource.DamageSource s, float a) {
            return B.post(new net.minecraftforge.event.entity.living.LivingAttackEvent(e, s, a)) || B.post(new net.minecraftforge.event.entity.living.LivingHurtEvent(e, s, a));
        }
        public void death(net.minecraft.world.entity.LivingEntity e, net.minecraft.world.damagesource.DamageSource s) { B.post(new net.minecraftforge.event.entity.living.LivingDeathEvent(e, s)); }
        public boolean chat(net.minecraft.server.level.ServerPlayer p, String m) { return B.post(new net.minecraftforge.event.ServerChatEvent(p, m, net.minecraft.network.chat.Component.literal(m))); }
        public void reloadListeners(List<net.minecraft.server.packs.resources.PreparableReloadListener> out) { net.minecraftforge.event.AddReloadListenerEvent e = new net.minecraftforge.event.AddReloadListenerEvent(); B.post(e); out.addAll(e.getListeners()); }
        public void tabContents(net.minecraft.world.item.CreativeModeTab tab, net.minecraft.resources.ResourceKey<net.minecraft.world.item.CreativeModeTab> key, net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroupEntries entries) {
            if (key == null) return;
            for (Container c : CONTAINERS.values()) c.bus.post(new net.minecraftforge.event.BuildCreativeModeTabContentsEvent(tab, key, entries));
        }
        public void clientTick(boolean start) { B.post(new net.minecraftforge.event.TickEvent.ClientTickEvent(start ? net.minecraftforge.event.TickEvent.Phase.START : net.minecraftforge.event.TickEvent.Phase.END)); }
        public void clientLogin() { B.post(new net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingIn()); }
        public void clientLogout() { B.post(new net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut()); }
    }
}
