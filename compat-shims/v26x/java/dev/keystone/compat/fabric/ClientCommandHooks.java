package dev.keystone.compat.fabric;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.ParseResults;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.RootCommandNode;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.network.chat.Component;

/**
 * Keystone's Fabric client commands. When the server's command tree arrives, the client commands are registered into
 * their own dispatcher and their nodes are added to the client's (suggestions) dispatcher where the server has no
 * command of that name. A typed command is run on the client when its first word is a client command and it parses
 * there; otherwise it goes to the server.
 */
public final class ClientCommandHooks {
    private ClientCommandHooks() {}
    private static CommandDispatcher<FabricClientCommandSource> active;

    public static CommandDispatcher<FabricClientCommandSource> active() { return active; }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void onCommandTree(ClientPacketListener c) {
        CommandDispatcher<FabricClientCommandSource> d = new CommandDispatcher<>();
        ClientCommandRegistrationCallback.EVENT.invoker().register(d, CommandBuildContext.simple(c.registryAccess(), c.enabledFeatures()));
        active = d;
        RootCommandNode vanilla = c.getCommands().getRoot();
        for (CommandNode<FabricClientCommandSource> n : d.getRoot().getChildren())
            if (vanilla.getChild(n.getName()) == null) vanilla.addChild((CommandNode) n);
    }

    public static void refresh() {
        ClientPacketListener c = Minecraft.getInstance().getConnection();
        if (c != null) onCommandTree(c);
    }

    /** @return whether the command (without "/") was a client command and has been handled */
    public static boolean execute(String command, boolean attended) {
        CommandDispatcher<FabricClientCommandSource> d = active;
        ClientPacketListener c = Minecraft.getInstance().getConnection();
        if (d == null || c == null || command.isEmpty()) return false;
        String first = command.split(" ", 2)[0];
        if (d.getRoot().getChild(first) == null) return false;
        FabricClientCommandSource src = (FabricClientCommandSource) c.getSuggestionsProvider();
        try {
            ParseResults<FabricClientCommandSource> p = d.parse(command, src);
            d.execute(p);
        } catch (CommandSyntaxException e) {
            src.sendError(Component.literal(e.getMessage()).withStyle(ChatFormatting.RED));
        } catch (RuntimeException e) {
            src.sendError(Component.literal("Command failed: " + e).withStyle(ChatFormatting.RED));
            dev.keystone.loader.KeystoneLoader.logError("Client command /" + command + " failed: " + e);
        }
        return true;
    }
}
