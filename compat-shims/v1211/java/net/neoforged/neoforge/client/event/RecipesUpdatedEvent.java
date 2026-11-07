package net.neoforged.neoforge.client.event;

import net.minecraft.world.item.crafting.RecipeManager;
import net.neoforged.bus.api.Event;

/** Posted on the client after the server's recipes arrive. */
public class RecipesUpdatedEvent extends Event {
    private final RecipeManager rm;
    public RecipesUpdatedEvent(RecipeManager rm) { this.rm = rm; }
    public RecipeManager getRecipeManager() { return rm; }
}
