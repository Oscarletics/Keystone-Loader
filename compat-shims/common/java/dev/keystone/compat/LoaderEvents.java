package dev.keystone.compat;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Game events for the Forge/NeoForge layer (installed by its runtime). All "boolean" hooks return true to cancel. */
public interface LoaderEvents {
    default void serverStarting(MinecraftServer s) {}
    default void serverStarted(MinecraftServer s) {}
    default void serverStopping(MinecraftServer s) {}
    default void serverStopped(MinecraftServer s) {}
    default void serverTick(MinecraftServer s, boolean start) {}
    default void levelTick(ServerLevel w, boolean start) {}
    default void levelLoad(ServerLevel w) {}
    default void commands(CommandDispatcher<CommandSourceStack> d, CommandBuildContext ctx, Commands.CommandSelection sel) {}
    default void join(ServerPlayer p) {}
    default void leave(ServerPlayer p) {}
    default boolean useBlock(ServerPlayer p, Level w, InteractionHand h, BlockHitResult hit) { return false; }
    default boolean useItem(ServerPlayer p, Level w, InteractionHand h, ItemStack stack) { return false; }
    default boolean breakBlock(ServerPlayer p, Level w, BlockPos pos, BlockState state) { return false; }
    default void placed(ServerPlayer p, Level w, BlockPos pos, BlockState state) {}
    default boolean damage(LivingEntity e, DamageSource s, float amount) { return false; }
    default void death(LivingEntity e, DamageSource s) {}
    default boolean chat(ServerPlayer p, String message) { return false; }
    default void tabContents(net.minecraft.world.item.CreativeModeTab tab, net.minecraft.resources.ResourceKey<net.minecraft.world.item.CreativeModeTab> key, net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroupEntries entries) {}
    /** @param out add server data reload listeners here */
    default void reloadListeners(java.util.List<net.minecraft.server.packs.resources.PreparableReloadListener> out) {}
    default void clientTick(boolean start) {}
    default void clientLogin() {}
    default void clientLogout() {}

    /** No-op until a Forge/NeoForge runtime installs itself. */
    LoaderEvents NONE = new LoaderEvents() {};
}
