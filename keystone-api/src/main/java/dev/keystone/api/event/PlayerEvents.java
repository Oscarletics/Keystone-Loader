package dev.keystone.api.event;

import dev.keystone.api.Identifier;
import dev.keystone.api.block.BlockState;
import dev.keystone.api.entity.Player;
import dev.keystone.api.world.BlockPos;
import dev.keystone.api.world.World;

/** Player events. */
public final class PlayerEvents {
    private PlayerEvents() {}
    /** A player is about to break a block; cancel to prevent it. */
    public static final EventKey<BlockBreak> BLOCK_BREAK = EventKey.of(Identifier.of("keystone", "player/block_break"), BlockBreak.class);
    /** A player joined the server. */
    public static final EventKey<Join> JOIN = EventKey.of(Identifier.of("keystone", "player/join"), Join.class);

    /** A player is leaving the server (disconnect or kick); the player is still in the world. @since 0.1.0-dev4 */
    public static final EventKey<Leave> LEAVE = EventKey.of(Identifier.of("keystone", "player/leave"), Leave.class);

    /** Block break. */
    public interface BlockBreak extends Cancellable {
        /**
         * @return the player
         */ Player player();
        /**
         * @return the world
         */ World world();
        /**
         * @return position
         */ BlockPos pos();
        /**
         * @return state being broken
         */ BlockState state();
    }
    /** Join. */
    public interface Join extends Event { /** @return the player */ Player player(); }
    /** Leave. */
    public interface Leave extends Event { /** @return the player */ Player player(); }
}
