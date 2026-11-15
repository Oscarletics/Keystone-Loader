package dev.keystone.adapter.v26;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import dev.keystone.api.command.CommandSource;
import dev.keystone.api.entity.Player;
import dev.keystone.api.event.LifecycleEvents;
import dev.keystone.api.event.PlayerEvents;
import dev.keystone.api.event.SimpleEventBus;
import dev.keystone.api.text.Text;
import dev.keystone.api.world.World;
import dev.keystone.loader.KeystoneLoader;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;

import java.util.LinkedHashMap;
import java.util.Map;

/** Static entry points called from code injected into Minecraft by {@link ServerTransformer}. */
public final class Hooks {
    static final SimpleEventBus EVENTS = new SimpleEventBus();
    static final Map<String, dev.keystone.api.command.Commands.CommandExecutor> COMMANDS = new LinkedHashMap<>();
    private static boolean modsInitialized, started;

    private Hooks() {}

    /** Injected at the head of {@code BuiltInRegistries.freeze()}: init mods, then bind their registrations. */
    public static void beforeRegistryFreeze() {
        if (modsInitialized) return;
        modsInitialized = true;
        KeystoneLoader.log("26.x adapter: registries about to freeze; initializing mods");
        KeystoneLoader.initMods(m -> { Runtime26.currentMod = m.id(); return new Context26(m); });
        Runtime26.currentMod = "minecraft";
        if (Context26.SIDE == dev.keystone.api.Side.SERVER && !KeystoneLoader.failures().isEmpty()) {
            KeystoneLoader.logError("Refusing to start the server: " + KeystoneLoader.failures().size() + " mod(s) failed to load (see above and "
                    + KeystoneLoader.lastReport() + ")");
            Runtime.getRuntime().halt(1);
        }
        Runtime26.bindAll();
        initModBlockCaches();
        KeystoneLoader.log("Bound into vanilla registries: items " + Runtime26.ITEMS.bound.keySet() + ", blocks " + Runtime26.BLOCKS.bound.keySet()
                + "; creative tabs " + Runtime26.TAB_ADDITIONS.keySet() + "; commands " + COMMANDS.keySet());
    }

    /**
     * Injected at the head of {@code DedicatedServer.initServer()}.
     * @param server the server
     */
    public static void onServerInit(MinecraftServer server) {
        Runtime26.bindTabs();
        KeystoneLoader.log("26.x adapter: initServer reached with " + KeystoneLoader.mods().size() + " mod(s)");
    }

    /**
     * Injected before each return of the {@code Commands} constructor.
     * @param commands the freshly built command set
     */
    public static void onCommands(Commands commands) {
        for (Map.Entry<String, dev.keystone.api.command.Commands.CommandExecutor> e : COMMANDS.entrySet()) {
            dev.keystone.api.command.Commands.CommandExecutor ex = e.getValue();
            commands.getDispatcher().register(Commands.literal(e.getKey())
                    .executes(c -> run(ex, c, new String[0]))
                    .then(Commands.argument("args", StringArgumentType.greedyString())
                            .executes(c -> run(ex, c, StringArgumentType.getString(c, "args").trim().split("\\s+")))));
        }
    }

    private static int run(dev.keystone.api.command.Commands.CommandExecutor ex, CommandContext<CommandSourceStack> c, String[] args) {
        CommandSourceStack src = c.getSource();
        try { return run0(ex, src, args); }
        catch (RuntimeException e) { org.slf4j.LoggerFactory.getLogger("Keystone").error("Command failed", e); throw e; }
    }

    private static int run0(dev.keystone.api.command.Commands.CommandExecutor ex, CommandSourceStack src, String[] args) {
        return ex.run(new CommandSource() {
            public Player player() { ServerPlayer p = src.getPlayer(); return p == null ? null : new Wrappers.PlayerW(p); }
            public void reply(Text msg) { src.sendSuccess(() -> Wrappers.text(msg), false); }
            public boolean hasPermission(int level) {
                switch (level) {
                    case 0: return true;
                    case 1: return src.permissions().hasPermission(Permissions.COMMANDS_MODERATOR);
                    case 2: return src.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
                    case 3: return src.permissions().hasPermission(Permissions.COMMANDS_ADMIN);
                    default: return src.permissions().hasPermission(Permissions.COMMANDS_OWNER);
                }
            }
        }, args);
    }

    /** Injected at the tail of {@code PlayerList.placeNewPlayer}. @param player the player */
    public static void onPlayerJoin(ServerPlayer player) {
        final Player p = new Wrappers.PlayerW(player);
        EVENTS.post(PlayerEvents.JOIN, () -> p);
    }

    /** Injected at the head of {@code PlayerList.remove}. @param player the player */
    public static void onPlayerLeave(ServerPlayer player) {
        final Player p = new Wrappers.PlayerW(player);
        EVENTS.post(PlayerEvents.LEAVE, () -> p);
    }

    /**
     * Injected at the head of {@code ServerPlayerGameMode.destroyBlock}.
     * @param player the player
     * @param level the level
     * @param pos the position
     * @return true to cancel the break
     */
    public static boolean onBlockBreak(ServerPlayer player, ServerLevel level, BlockPos pos) {
        final Player p = new Wrappers.PlayerW(player);
        final World w = new Wrappers.WorldW(level);
        final dev.keystone.api.world.BlockPos kp = new dev.keystone.api.world.BlockPos(pos.getX(), pos.getY(), pos.getZ());
        final dev.keystone.api.block.BlockState st = new Wrappers.StateW(level.getBlockState(pos));
        final boolean[] cancelled = {false};
        EVENTS.post(PlayerEvents.BLOCK_BREAK, new PlayerEvents.BlockBreak() {
            public Player player() { return p; }
            public World world() { return w; }
            public dev.keystone.api.world.BlockPos pos() { return kp; }
            public dev.keystone.api.block.BlockState state() { return st; }
            public boolean isCancelled() { return cancelled[0]; }
            public void setCancelled(boolean c) { cancelled[0] = c; }
        });
        return cancelled[0];
    }

    /** Tick at which the restart smoke test (-Dkeystone.smokePhase=verify) checks the world, or -1. */
    private static long verifyAt = -1;

    /**
     * Injected at the head of {@code MinecraftServer.tickServer(...)}.
     * @param server the server
     */
    public static void onServerTick(MinecraftServer server) {
        Net26.tick(server);
        if (!started) {
            started = true;
            Runtime26.bindTabs(); // integrated (client) servers skip DedicatedServer.initServer
            EVENTS.post(LifecycleEvents.SERVER_STARTED, new LifecycleEvents.ServerStarted() {});
            KeystoneLoader.log("Server started on tick " + server.getTickCount() + " with " + KeystoneLoader.mods().size() + " Keystone mod(s)");
            if (Boolean.getBoolean("keystone.stopAfterStart")) {
                SmokeTest.run(server);
                // -Dkeystone.smokeCommands="a;b" runs console commands (e.g. a converted mod's) before stopping (or the restart phases)
                for (String cmd : System.getProperty("keystone.smokeCommands", "").split(";"))
                    if (!cmd.trim().isEmpty()) { KeystoneLoader.log("Smoke test: /" + cmd.trim()); server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), cmd.trim()); }
                if (RestartSmoke.phase().equals("prepare")) RestartSmoke.prepare(server);
                if (RestartSmoke.phase().equals("verify") || RestartSmoke.phase().equals("soak")) {
                    // let the restarted world tick normally (onLoad, hoppers) before checking it
                    verifyAt = server.getTickCount() + RestartSmoke.VERIFY_AFTER_TICKS;
                    KeystoneLoader.log("Smoke test: checking the world again after " + RestartSmoke.VERIFY_AFTER_TICKS + " ticks");
                } else {
                    KeystoneLoader.log("Smoke test: stopping server");
                    server.halt(false);
                }
            }
        }
        if (verifyAt >= 0 && server.getTickCount() >= verifyAt) {
            verifyAt = -1;
            if (RestartSmoke.phase().equals("verify")) try { RestartSmoke.verify(server); } catch (Throwable e) { SmokeTest.check("restart verify: " + e, false); }
            else KeystoneLoader.log("SMOKE soak: world ticked " + RestartSmoke.VERIFY_AFTER_TICKS + " ticks without crashing");
            KeystoneLoader.log("Smoke test: stopping server");
            server.halt(false);
        }
        final long t = server.getTickCount();
        EVENTS.post(LifecycleEvents.SERVER_TICK, () -> t);
    }

    /**
     * Vanilla fills each block state's shape/light cache only for blocks that exist when Blocks loads; mod blocks are
     * registered later (Forge/NeoForge refresh the caches after registration). Without it, a state that uses its shape
     * for light occlusion (sensors, slabs, ...) throws in the light engine and breaks the chunk.
     */
    static void initModBlockCaches() {
        int n = 0;
        for (net.minecraft.world.level.block.Block b : net.minecraft.core.registries.BuiltInRegistries.BLOCK) {
            var id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(b);
            if (id == null || "minecraft".equals(id.getNamespace())) continue;
            for (net.minecraft.world.level.block.state.BlockState s : b.getStateDefinition().getPossibleStates()) {
                try { s.initCache(); n++; } catch (RuntimeException e) { KeystoneLoader.logError("Could not build the shape cache of " + s + ": " + e); }
            }
        }
        if (n > 0) KeystoneLoader.log("Built shape caches for " + n + " mod block state(s)");
    }
}
