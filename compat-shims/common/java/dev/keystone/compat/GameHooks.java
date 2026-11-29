package dev.keystone.compat;

import com.mojang.brigadier.CommandDispatcher;
import dev.keystone.compat.fabric.FabricLoaderImpl;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import net.fabricmc.fabric.api.event.player.*;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroupEntries;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.resource.IdentifiableResourceReloadListener;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;

import java.util.*;

/**
 * Game hooks shared by the 1.20.1 and 1.21.1 adapters, called from Keystone's compatibility mixins. Each fires the
 * Fabric callbacks and Keystone's own events (through {@link #bridge}, which the adapter installs).
 */
public final class GameHooks {
    private GameHooks() {}

    /** Keystone API events, implemented per adapter with its wrappers. */
    public interface Bridge {
        /** @return false to cancel */ default boolean damage(LivingEntity e, DamageSource s, float amount) { return true; }
        default void death(LivingEntity e, DamageSource s) {}
        /** @return true to cancel */ default boolean useBlock(ServerPlayer p, Level w, InteractionHand h, BlockHitResult hit) { return false; }
        /** @return true to cancel */ default boolean useItem(ServerPlayer p, Level w, InteractionHand h, ItemStack stack) { return false; }
        default void placed(ServerPlayer p, Level w, BlockPos pos, BlockState state) {}
        default void join(ServerPlayer p) {}
        default void leave(ServerPlayer p) {}
        /** @return true to cancel */ default boolean chat(ServerPlayer p, String message) { return false; }
        default void worldLoad(ServerLevel w) {}
        default void serverStopping(MinecraftServer s) {}
    }

    /** Installed by the adapter. */
    public static volatile Bridge bridge = new Bridge() {};
    /** Installed by the Forge/NeoForge runtime. */
    public static volatile LoaderEvents loader = LoaderEvents.NONE;
    private static MinecraftServer server;

    // ---- lifecycle ----

    public static void serverStarting(MinecraftServer s) { server = s; loader.serverStarting(s); FabricLoaderImpl.INSTANCE.setGameInstance(s); ServerLifecycleEvents.SERVER_STARTING.invoker().onServerStarting(s); }

    public static void serverStarted(MinecraftServer s) {
        ServerLifecycleEvents.SERVER_STARTED.invoker().onServerStarted(s);
        for (ServerLevel w : s.getAllLevels()) { ServerWorldEvents.LOAD.invoker().onWorldLoad(s, w); bridge.worldLoad(w); loader.levelLoad(w); }
        loader.serverStarted(s);
    }

    public static void serverStopping(MinecraftServer s) {
        bridge.serverStopping(s);
        loader.serverStopping(s);
        ServerLifecycleEvents.SERVER_STOPPING.invoker().onServerStopping(s);
        for (ServerLevel w : s.getAllLevels()) ServerWorldEvents.UNLOAD.invoker().onWorldUnload(s, w);
    }

    public static void serverStopped(MinecraftServer s) { loader.serverStopped(s); ServerLifecycleEvents.SERVER_STOPPED.invoker().onServerStopped(s); server = null; }
    public static void serverTickStart(MinecraftServer s) { ServerTickEvents.START_SERVER_TICK.invoker().onStartTick(s); loader.serverTick(s, true); }
    public static void serverTickEnd(MinecraftServer s) { ServerTickEvents.END_SERVER_TICK.invoker().onEndTick(s); loader.serverTick(s, false); }
    public static void worldTickStart(ServerLevel w) { ServerTickEvents.START_WORLD_TICK.invoker().onStartTick(w); ServerTickEvents.START_LEVEL_TICK.invoker().onStartTick(w); loader.levelTick(w, true); }
    public static void worldTickEnd(ServerLevel w) { ServerTickEvents.END_WORLD_TICK.invoker().onEndTick(w); ServerTickEvents.END_LEVEL_TICK.invoker().onEndTick(w); loader.levelTick(w, false); }
    /** @return the running server, or null */ public static MinecraftServer server() { return server; }

    public static void commands(CommandDispatcher<CommandSourceStack> d, CommandBuildContext ctx, Commands.CommandSelection sel) {
        CommandRegistrationCallback.EVENT.invoker().register(d, ctx, sel);
        loader.commands(d, ctx, sel);
    }

    public static void playerJoin(ServerPlayer p) { bridge.join(p); VersionHooks.playerJoin(p); loader.join(p); }
    public static void playerLeave(ServerPlayer p) { loader.leave(p); bridge.leave(p); VersionHooks.playerLeave(p); }

    // ---- interaction ----

    /** @return non-null to cancel vanilla with that result */
    public static InteractionResult useBlock(ServerPlayer p, Level w, InteractionHand h, BlockHitResult hit) {
        InteractionResult r = UseBlockCallback.EVENT.invoker().interact(p, w, h, hit);
        if (r == InteractionResult.PASS && (loader.useBlock(p, w, h, hit) || bridge.useBlock(p, w, h, hit))) r = InteractionResult.FAIL;
        if (r == InteractionResult.PASS) return null;
        resync(p, w, hit.getBlockPos());
        resync(p, w, hit.getBlockPos().relative(hit.getDirection()));
        return r;
    }

    /** @return non-null to cancel vanilla with that result */
    public static InteractionResult useItem(ServerPlayer p, Level w, ItemStack stack, InteractionHand h) {
        InteractionResult r = VersionHooks.useItemCallback(p, w, stack, h); // the callback's shape differs between versions
        if (r != null) return r;
        return loader.useItem(p, w, h, stack) || bridge.useItem(p, w, h, stack) ? InteractionResult.FAIL : null;
    }

    /** @return true to cancel */
    public static boolean attackBlock(ServerPlayer p, Level w, BlockPos pos, Direction d) {
        InteractionResult r = AttackBlockCallback.EVENT.invoker().interact(p, w, InteractionHand.MAIN_HAND, pos, d);
        if (r == InteractionResult.PASS) return false;
        resync(p, w, pos);
        return true;
    }

    /** @return true to cancel */
    public static boolean attackEntity(Player p, Entity target) {
        if (p.level().isClientSide) return false;
        return AttackEntityCallback.EVENT.invoker().interact(p, p.level(), InteractionHand.MAIN_HAND, target, new EntityHitResult(target)) != InteractionResult.PASS;
    }

    /** @return true to cancel */
    public static boolean beforeBreak(ServerPlayer p, Level w, BlockPos pos) {
        BlockState st = w.getBlockState(pos); BlockEntity be = w.getBlockEntity(pos);
        if (PlayerBlockBreakEvents.BEFORE.invoker().beforeBlockBreak(w, p, pos, st, be) && !loader.breakBlock(p, w, pos, st)) { lastBreak.set(new Object[]{st, be}); return false; }
        PlayerBlockBreakEvents.CANCELED.invoker().onBlockBreakCanceled(w, p, pos, st, be);
        resync(p, w, pos);
        return true;
    }

    private static final ThreadLocal<Object[]> lastBreak = new ThreadLocal<>();

    public static void afterBreak(ServerPlayer p, Level w, BlockPos pos, boolean broken) {
        Object[] b = lastBreak.get(); lastBreak.remove();
        if (broken && b != null) PlayerBlockBreakEvents.AFTER.invoker().afterBlockBreak(w, p, pos, (BlockState) b[0], (BlockEntity) b[1]);
    }

    public static void placed(Player p, Level w, BlockPos pos) {
        if (p instanceof ServerPlayer) { bridge.placed((ServerPlayer) p, w, pos, w.getBlockState(pos)); loader.placed((ServerPlayer) p, w, pos, w.getBlockState(pos)); }
    }

    private static void resync(ServerPlayer p, Level w, BlockPos pos) { if (p.connection != null) p.connection.send(new ClientboundBlockUpdatePacket(w, pos)); }

    // ---- entities ----

    /** @return false to cancel the damage */
    public static boolean damage(LivingEntity e, DamageSource s, float amount) {
        if (e.level().isClientSide) return true;
        return ServerLivingEntityEvents.ALLOW_DAMAGE.invoker().allowDamage(e, s, amount) && bridge.damage(e, s, amount) && !loader.damage(e, s, amount);
    }

    public static void death(LivingEntity e, DamageSource s) {
        if (e.level().isClientSide) return;
        ServerLivingEntityEvents.AFTER_DEATH.invoker().afterDeath(e, s);
        bridge.death(e, s);
        loader.death(e, s);
    }

    /** @return true to cancel the broadcast */
    public static boolean chat(ServerPlayer p, String message) { return loader.chat(p, message) || bridge.chat(p, message); }

    // ---- creative tabs ----

    public static void tabBuilt(CreativeModeTab tab, CreativeModeTab.ItemDisplayParameters params, Collection<ItemStack> display, Set<ItemStack> search) {
        ResourceKey<CreativeModeTab> key = BuiltInRegistries.CREATIVE_MODE_TAB.getResourceKey(tab).orElse(null);
        Event<ItemGroupEvents.ModifyEntries> ev = key == null ? null : ItemGroupEvents.existing(key);
        List<ItemStack> d = new ArrayList<>(display), s = new ArrayList<>(search);
        FabricItemGroupEntries entries = new FabricItemGroupEntries(params, d, s);
        if (ev != null) ev.invoker().modifyEntries(entries);
        ItemGroupEvents.MODIFY_ENTRIES_ALL.invoker().modifyEntries(tab, entries);
        loader.tabContents(tab, key, entries);
        if (d.size() == display.size() && s.size() == search.size()) return;
        display.clear(); display.addAll(d);
        search.clear(); search.addAll(s);
    }

    // ---- resources ----

    /** @param base vanilla's server data listeners @return with mods' listeners added */
    public static List<PreparableReloadListener> serverListeners(List<PreparableReloadListener> base) {
        List<PreparableReloadListener> extra = new ArrayList<>(ResourceManagerHelper.Impl.listeners(false));
        loader.reloadListeners(extra);
        if (extra.isEmpty()) return base;
        List<PreparableReloadListener> r = new ArrayList<>(base);
        r.addAll(extra);
        return r;
    }

    public static void reloadListenerAdded(boolean client, IdentifiableResourceReloadListener l) { if (client) ClientGameHooks.addReloadListener(l); }
    public static void addKeyMapping(Object k) { ClientGameHooks.addKeyMapping((net.minecraft.client.KeyMapping) k); }
    public static com.mojang.blaze3d.platform.InputConstants.Key boundKey(Object k) { return ClientGameHooks.boundKey((net.minecraft.client.KeyMapping) k); }
    public static void clientStarted() { ClientGameHooks.started(); }

    /**
     * Gives block and fluid states of blocks/fluids registered after bootstrap their network ids (vanilla only numbers
     * its own; NeoForge and Fabric API do this for mods). Without it, placing a mod block disconnects clients.
     * Also gives entity data serializers registered by mods a vanilla id.
     */
    public static void registered(net.minecraft.resources.ResourceKey<?> key, Object value) {
        String k = key.toString(); // "ResourceKey[registry / ns:path]" (same text on every version)
        if (k.substring(k.lastIndexOf(" / ") + 3).startsWith("minecraft:")) return; // vanilla numbers its own after bootstrap
        if (value instanceof net.minecraft.world.level.block.Block b) {
            for (net.minecraft.world.level.block.state.BlockState s : b.getStateDefinition().getPossibleStates())
                if (net.minecraft.world.level.block.Block.BLOCK_STATE_REGISTRY.getId(s) == -1) { net.minecraft.world.level.block.Block.BLOCK_STATE_REGISTRY.add(s); }
        } else if (value instanceof net.minecraft.network.syncher.EntityDataSerializer<?> ser) {
            // NeoForge's entity data serializer registry: vanilla only knows serializers in its own id map
            if (net.minecraft.network.syncher.EntityDataSerializers.getSerializedId(ser) < 0) net.minecraft.network.syncher.EntityDataSerializers.registerSerializer(ser);
        } else if (value instanceof net.minecraft.world.level.material.Fluid f) {
            for (net.minecraft.world.level.material.FluidState s : f.getStateDefinition().getPossibleStates())
                if (net.minecraft.world.level.material.Fluid.FLUID_STATE_REGISTRY.getId(s) == -1) net.minecraft.world.level.material.Fluid.FLUID_STATE_REGISTRY.add(s);
        }
    }
}
