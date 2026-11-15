package dev.keystone.compat.neoforge;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.common.extensions.IBlockEntityExtension;

/**
 * NeoForge's block entity lifecycle calls. Like NeoForge, onLoad runs at the start of the level's next block entity
 * tick after the block entity joined a loaded chunk (placed, or its chunk loaded), not in the middle of chunk loading;
 * onChunkUnloaded runs for every block entity of a chunk the server unloads.
 */
public final class BlockEntityLoads {
    private BlockEntityLoads() {}
    private static final Map<Level, List<BlockEntity>> FRESH = new WeakHashMap<>();
    /** Block entities already queued: onLoad runs once per block entity, however often its ticker is refreshed. */
    private static final java.util.Set<BlockEntity> SEEN = java.util.Collections.newSetFromMap(new WeakHashMap<>());

    /** @param be a block entity just registered in a loaded chunk */
    public static void added(BlockEntity be) {
        Level level = be.getLevel();
        if (level == null) return;
        synchronized (FRESH) { if (SEEN.add(be)) FRESH.computeIfAbsent(level, l -> new ArrayList<>()).add(be); }
    }

    /** @param level a level about to tick its block entities */
    public static void tick(Level level) {
        List<BlockEntity> fresh;
        synchronized (FRESH) { fresh = FRESH.remove(level); }
        if (fresh == null) return;
        for (BlockEntity be : fresh) {
            if (be.isRemoved() || be.getLevel() != level) continue;
            try { ((IBlockEntityExtension) be).onLoad(); }
            catch (Throwable t) { dev.keystone.loader.KeystoneLoader.logError("onLoad of block entity at " + be.getBlockPos() + " failed: " + t); }
        }
    }

    /** @param chunk a chunk the server is unloading */
    public static void unloaded(LevelChunk chunk) {
        for (BlockEntity be : new ArrayList<>(chunk.getBlockEntities().values())) {
            try { ((IBlockEntityExtension) be).onChunkUnloaded(); }
            catch (Throwable t) { dev.keystone.loader.KeystoneLoader.logError("onChunkUnloaded of block entity at " + be.getBlockPos() + " failed: " + t); }
        }
    }
}
