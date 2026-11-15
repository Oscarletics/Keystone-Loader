package net.fabricmc.fabric.api.client.command.v2;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;

/** Client command helpers. */
public final class ClientCommands {
    private ClientCommands() {}
    /** @return the dispatcher of the current connection's client commands, or null when not connected */
    public static CommandDispatcher<FabricClientCommandSource> getActiveDispatcher() { return dev.keystone.compat.fabric.ClientCommandHooks.active(); }
    /** Re-registers the client commands and merges them into the command suggestions again. */
    public static void refreshCommandCompletions() { dev.keystone.compat.fabric.ClientCommandHooks.refresh(); }
    public static LiteralArgumentBuilder<FabricClientCommandSource> literal(String name) { return LiteralArgumentBuilder.literal(name); }
    public static <T> RequiredArgumentBuilder<FabricClientCommandSource, T> argument(String name, ArgumentType<T> type) { return RequiredArgumentBuilder.argument(name, type); }
}
