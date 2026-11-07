package net.neoforged.neoforge.common;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;

/** NeoForge's farmland water tickets; no mod can add tickets under Keystone, so farmland relies on nearby water. */
public final class FarmlandWaterManager {
    private FarmlandWaterManager() {}
    public static boolean hasBlockWaterTicket(LevelReader level, BlockPos pos) { return false; }
}
