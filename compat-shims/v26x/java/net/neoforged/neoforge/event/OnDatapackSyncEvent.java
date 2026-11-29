package net.neoforged.neoforge.event;

import it.unimi.dsi.fastutil.objects.ReferenceOpenHashSet;
import it.unimi.dsi.fastutil.objects.ReferenceSet;
import java.util.Collections;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.bus.api.Event;

/**
 * Fires when a player joins the server or when the reload command is ran,
 * before tags and crafting recipes are sent to the client. Send datapack data
 * to clients when this event fires.
 */
public class OnDatapackSyncEvent extends Event {
    private final PlayerList playerList;
    private final ServerPlayer player;

    private final ReferenceSet<RecipeType<?>> recipeTypesToSend = new ReferenceOpenHashSet<>();

    public OnDatapackSyncEvent(PlayerList playerList, ServerPlayer player) {
        this.playerList = playerList;
        this.player = player;
    }

    public PlayerList getPlayerList() {
        return this.playerList;
    }

    public Stream<ServerPlayer> getRelevantPlayers() {
        return this.player == null ? this.playerList.getPlayers().stream() : Stream.of(this.player);
    }

    public ServerPlayer getPlayer() {
        return this.player;
    }

    /** Requests that all recipes of the given types should be sent to the players. */
    public void sendRecipes(RecipeType<?>... recipeTypes) {
        Collections.addAll(this.recipeTypesToSend, recipeTypes);
    }

    /** Requests that all recipes of the given types should be sent to the players. */
    public void sendRecipes(Iterable<RecipeType<?>> recipeTypes) {
        for (var recipeType : recipeTypes) {
            this.recipeTypesToSend.add(recipeType);
        }
    }

    public Set<RecipeType<?>> getRecipeTypesToSend() {
        return Collections.unmodifiableSet(recipeTypesToSend);
    }
}
