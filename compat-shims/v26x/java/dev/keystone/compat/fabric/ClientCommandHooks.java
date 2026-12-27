package dev.keystone.compat.fabric;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.ParseResults;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.RootCommandNode;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.lang.reflect.Method;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.level.Level;

/**
 * Keystone's Fabric client commands. When the server's command tree arrives, the client commands are registered into
 * their own dispatcher and their nodes are added to the client's dispatcher where the server has no command of that
 * name. 26.4 has no {@code getCommands()} (the tree is a {@code SuggestionBox} with no way to add a node), so the
 * merge is skipped and tab completion of client commands is absent there. A typed command is still run on the client
 * when its first word is a client command and it parses there; otherwise it goes to the server.
 */
public final class ClientCommandHooks {
    private ClientCommandHooks() {}
    private static CommandDispatcher<FabricClientCommandSource> active;
    private static boolean loggedNoMerge;

    public static CommandDispatcher<FabricClientCommandSource> active() { return active; }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void onCommandTree(ClientPacketListener c) {
        CommandDispatcher<FabricClientCommandSource> d = new CommandDispatcher<>();
        ClientCommandRegistrationCallback.EVENT.invoker().register(d, CommandBuildContext.simple(c.registryAccess(), c.enabledFeatures()));
        active = d;
        try {
            Method getCommands = c.getClass().getMethod("getCommands");
            Object dispatcher = getCommands.invoke(c);
            RootCommandNode vanilla = (RootCommandNode) dispatcher.getClass().getMethod("getRoot").invoke(dispatcher);
            for (CommandNode<FabricClientCommandSource> n : d.getRoot().getChildren())
                if (vanilla.getChild(n.getName()) == null) vanilla.addChild((CommandNode) n);
        } catch (NoSuchMethodException e) {
            if (!loggedNoMerge) {
                loggedNoMerge = true;
                dev.keystone.loader.KeystoneLoader.log("Client command suggestions are not merged on this version: ClientPacketListener has no getCommands(). Typed client commands still run locally.");
            }
        } catch (ReflectiveOperationException e) {
            dev.keystone.loader.KeystoneLoader.log("Client command tree merge failed: " + e);
        }
    }

    public static void refresh() {
        ClientPacketListener c = Minecraft.getInstance().getConnection();
        if (c != null) onCommandTree(c);
    }

    /** @return whether the command (without "/") was a client command and has been handled */
    public static boolean execute(String command, boolean attended) {
        ClientPacketListener c = Minecraft.getInstance().getConnection();
        if (c == null || command.isEmpty()) return false;
        if (active == null) onCommandTree(c);
        CommandDispatcher<FabricClientCommandSource> d = active;
        if (d == null) return false;
        String first = command.split(" ", 2)[0];
        if (d.getRoot().getChild(first) == null) return false;
        FabricClientCommandSource src = source(c, attended);
        try {
            ParseResults<FabricClientCommandSource> p = d.parse(command, src);
            d.execute(p);
        } catch (CommandSyntaxException e) {
            src.sendError(Component.literal(e.getMessage()).withStyle(ChatFormatting.RED));
        } catch (Throwable e) {
            if (e instanceof Error && !(e instanceof LinkageError)) throw (Error) e;
            src.sendError(Component.literal("Command failed: " + e).withStyle(ChatFormatting.RED));
            dev.keystone.loader.KeystoneLoader.logError("Client command /" + command + " failed: " + e);
        }
        return true;
    }

    private static FabricClientCommandSource source(ClientPacketListener c, boolean attended) {
        Object provider = null;
        try {
            provider = c.getClass().getMethod("getSuggestionsProvider").invoke(c);
            if (provider instanceof FabricClientCommandSource src) return src;
        } catch (ReflectiveOperationException ignored) {
            provider = null;
        }
        return new LocalClientSource(Minecraft.getInstance(), attended, provider);
    }

    /**
     * Used when the connection's suggestion provider is not a {@link FabricClientCommandSource} (26.4's
     * {@code ClientSuggestionContext}). The suggestion methods exist so this class links against 26.3's
     * {@link SharedSuggestionProvider}; 26.4's empty stand-in has none of them.
     */
    private static final class LocalClientSource implements FabricClientCommandSource {
        private final Minecraft mc;
        private final boolean attended;
        private final Object provider;
        LocalClientSource(Minecraft mc, boolean attended, Object provider) {
            this.mc = mc;
            this.attended = attended;
            this.provider = provider;
        }
        @Override public void sendFeedback(Component message) { mc.gui.hud.getChat().addClientSystemMessage(message); }
        @Override public void sendError(Component message) { sendFeedback(Component.empty().append(message).withStyle(ChatFormatting.RED)); }
        @Override public Minecraft getClient() { return mc; }
        @Override public LocalPlayer getPlayer() { return mc.player; }
        @Override public ClientLevel getLevel() { return mc.level; }
        @Override public boolean attended() { return attended; }
        @Override public Collection<String> getOnlinePlayerNames() {
            return mc.player == null ? List.of() : List.of(mc.player.getScoreboardName());
        }
        @Override public Collection<String> getAllTeams() { return List.of(); }
        @Override public Stream<Identifier> getAvailableSounds() { return Stream.empty(); }
        @Override public Stream<Identifier> getAvailablePostEffects() { return Stream.empty(); }
        @Override public CompletableFuture<Suggestions> customSuggestion(CommandContext<?> context) { return Suggestions.empty(); }
        @Override public Set<ResourceKey<Level>> levels() {
            return mc.level == null ? Set.of() : Set.of(mc.level.dimension());
        }
        @Override public RegistryAccess registryAccess() {
            ClientPacketListener connection = mc.getConnection();
            return connection != null ? connection.registryAccess() : RegistryAccess.EMPTY;
        }
        @Override public FeatureFlagSet enabledFeatures() {
            ClientPacketListener connection = mc.getConnection();
            return connection != null ? connection.enabledFeatures() : FeatureFlagSet.of();
        }
        @Override public PermissionSet permissions() {
            if (provider != null) {
                try {
                    Object value = provider.getClass().getMethod("permissions").invoke(provider);
                    if (value instanceof PermissionSet set) return set;
                } catch (ReflectiveOperationException ignored) { }
            }
            return PermissionSet.NO_PERMISSIONS;
        }
        @Override
        public <E> CompletableFuture<Suggestions> suggestRegistryElements(ResourceKey<? extends Registry<E>> key, SharedSuggestionProvider.ElementSuggestionType type, SuggestionsBuilder builder, CommandContext<?> context, Predicate<E> filter) {
            return builder.buildFuture();
        }
    }
}
