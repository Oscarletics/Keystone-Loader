package dev.keystone.api.event;

import dev.keystone.api.Identifier;
import dev.keystone.api.world.World;

/** World and chunk events. @since 0.1.0 */
public final class WorldEvents {
    private WorldEvents() {}
    /** A chunk started ticking on the server (loaded enough to tick). */
    public static final EventKey<ChunkLoad> CHUNK_LOAD = EventKey.of(Identifier.of("keystone", "world/chunk_load"), ChunkLoad.class);
    /** A chunk was unloaded on the server. */
    public static final EventKey<ChunkUnload> CHUNK_UNLOAD = EventKey.of(Identifier.of("keystone", "world/chunk_unload"), ChunkUnload.class);

    /** Chunk load. */
    public interface ChunkLoad extends Event {
        /** @return the world */ World world();
        /** @return chunk X */ int chunkX();
        /** @return chunk Z */ int chunkZ();
    }
    /** Chunk unload. */
    public interface ChunkUnload extends Event {
        /** @return the world */ World world();
        /** @return chunk X */ int chunkX();
        /** @return chunk Z */ int chunkZ();
    }
}
