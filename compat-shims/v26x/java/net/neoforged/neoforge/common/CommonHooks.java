package net.neoforged.neoforge.common;

import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeMap;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.payload.RecipeContentPayload;

/**
 * The CommonHooks members Keystone supports. These give NeoForge's result when no mod listens: Keystone does not post
 * CropGrowEvent, so other mods cannot veto or observe crop growth through it.
 */
public final class CommonHooks {
    private CommonHooks() {}

    /** NeoForge posts CropGrowEvent.Pre; with no listener the crop's own decision {@code def} stands. */
    public static boolean canCropGrow(Level level, BlockPos pos, BlockState state, boolean def) { return def; }
    /** NeoForge posts CropGrowEvent.Post; nothing to notify here. */
    public static void fireCropGrowPost(Level level, BlockPos pos, BlockState state) {}

    /**
     * Sends official {@code neoforge:recipe_content} to a joining or reloading player, when any recipe types were
     * requested on {@link net.neoforged.neoforge.event.OnDatapackSyncEvent}.
     */
    public static void sendRecipes(ServerPlayer player, Set<RecipeType<?>> recipeTypesToSend, RecipeMap recipeMap) {
        if (!dev.keystone.compat.neoforge.NeoForgePayloads.codecsRegistered()) return;
        var payload = RecipeContentPayload.create(recipeTypesToSend, recipeMap);
        StringBuilder types = new StringBuilder();
        for (RecipeType<?> type : payload.recipeTypes()) {
            int n = 0;
            for (RecipeHolder<?> h : payload.recipes()) if (h.value().getType() == type) n++;
            if (types.length() > 0) types.append(", ");
            types.append(BuiltInRegistries.RECIPE_TYPE.getKey(type)).append('=').append(n);
        }
        dev.keystone.loader.KeystoneLoader.log("Sending RecipeContentPayload (" + payload.recipes().size()
                + " recipes, " + payload.recipeTypes().size() + " types) to " + player.getScoreboardName()
                + (types.length() == 0 ? "" : ": " + types));
        PacketDistributor.sendToPlayer(player, payload);
    }
}
