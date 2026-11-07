package net.neoforged.neoforge.common;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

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
}
