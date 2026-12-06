package dev.keystone.adapter.v26;

import dev.keystone.api.block.PersistentData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.server.level.ServerLevel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Per-dimension persistent data saved as {@code data/keystone.dat} in that dimension's
 * data folder. Avoids vanilla SavedDataType so we do not need a data fixer.
 */
public final class WorldData {
    private static final Logger LOG = LoggerFactory.getLogger("Keystone");
    private static final WeakHashMap<ServerLevel, PersistentData> CACHE = new WeakHashMap<>();
    private static final Set<ServerLevel> DIRTY = Collections.newSetFromMap(new WeakHashMap<>());

    private WorldData() {}

    public static PersistentData get(ServerLevel level) {
        PersistentData d = CACHE.get(level);
        if (d != null) return d;
        d = new PersistentData();
        Path f = file(level);
        if (f != null && Files.exists(f)) {
            try { PersistentNbt.read(d, NbtIo.readCompressed(f, NbtAccounter.unlimitedHeap())); }
            catch (Exception e) { LOG.error("Failed to read {}", f, e); }
        }
        final ServerLevel key = level;
        d.setOnChange(() -> {
            DIRTY.add(key);
            Sync26.broadcastWorld(key);
        });
        CACHE.put(level, d);
        return d;
    }

    public static Path file(ServerLevel level) {
        Path folder = dataFolder(level);
        return folder == null ? null : folder.resolve("keystone.dat");
    }

    static Path dataFolder(ServerLevel level) {
        try {
            Object storage = level.getDataStorage();
            Field f = storage.getClass().getDeclaredField("dataFolder");
            f.setAccessible(true);
            Object v = f.get(storage);
            if (v instanceof Path p) return p;
            if (v instanceof java.io.File file) return file.toPath();
        } catch (ReflectiveOperationException e) {
            LOG.error("Cannot locate the world data folder", e);
        }
        return null;
    }

    public static void save(ServerLevel level) {
        PersistentData d = CACHE.get(level);
        if (d == null) return;
        Path f = file(level);
        if (f == null) return;
        try {
            Files.createDirectories(f.getParent());
            NbtIo.writeCompressed(PersistentNbt.write(d), f);
            DIRTY.remove(level);
        } catch (Exception e) { LOG.error("Failed to write {}", f, e); }
    }

    static void saveDirty() {
        for (ServerLevel level : DIRTY.toArray(new ServerLevel[0])) save(level);
    }

    /** Evicts the cached store and reloads it from disk. Used by smoke tests. */
    public static PersistentData reloadFromDisk(ServerLevel level) {
        CACHE.remove(level);
        DIRTY.remove(level);
        return get(level);
    }
}
