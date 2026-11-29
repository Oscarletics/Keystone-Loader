package dev.keystone.api.event;

import dev.keystone.api.Identifier;
import dev.keystone.api.block.BlockState;
import dev.keystone.api.entity.DamageSource;
import dev.keystone.api.entity.Entity;
import dev.keystone.api.entity.LivingEntity;
import dev.keystone.api.entity.Player;
import dev.keystone.api.item.ItemStack;
import dev.keystone.api.world.BlockPos;
import dev.keystone.api.world.Direction;
import dev.keystone.api.world.Hand;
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
    /** A player used (right-clicked) an item in air or in general; cancel to prevent vanilla use. @since 0.1.0 */
    public static final EventKey<UseItem> USE_ITEM = EventKey.of(Identifier.of("keystone", "player/use_item"), UseItem.class);
    /** A player right-clicked a block; cancel to prevent vanilla handling. @since 0.1.0 */
    public static final EventKey<BlockInteract> BLOCK_INTERACT = EventKey.of(Identifier.of("keystone", "player/block_interact"), BlockInteract.class);
    /** A player right-clicked an entity; cancel to prevent vanilla handling. @since 0.1.0 */
    public static final EventKey<EntityInteract> ENTITY_INTERACT = EventKey.of(Identifier.of("keystone", "player/entity_interact"), EntityInteract.class);
    /** A living entity (including players) is about to take damage; cancel to prevent it. @since 0.1.0 */
    public static final EventKey<Damage> DAMAGE = EventKey.of(Identifier.of("keystone", "entity/damage"), Damage.class);
    /** A living entity died. @since 0.1.0 */
    public static final EventKey<Death> DEATH = EventKey.of(Identifier.of("keystone", "entity/death"), Death.class);
    /** A player sent a chat message; cancel to drop it. @since 0.1.0 */
    public static final EventKey<Chat> CHAT = EventKey.of(Identifier.of("keystone", "player/chat"), Chat.class);
    /** A player took a crafted item from a result slot. @since 0.1.0 */
    public static final EventKey<Craft> CRAFT = EventKey.of(Identifier.of("keystone", "player/craft"), Craft.class);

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

    /** Item use. */
    public interface UseItem extends Cancellable {
        /** @return the player */ Player player();
        /** @return the world */ World world();
        /** @return the stack being used */ ItemStack stack();
        /** @return the hand */ Hand hand();
    }
    /** Block right-click. */
    public interface BlockInteract extends Cancellable {
        /** @return the player */ Player player();
        /** @return the world */ World world();
        /** @return the block position */ BlockPos pos();
        /** @return the state at {@link #pos()} */ BlockState state();
        /** @return the held stack (may be empty) */ ItemStack stack();
        /** @return the hand */ Hand hand();
        /** @return the clicked face, or {@code null} if unknown */ Direction face();
    }
    /** Entity right-click. */
    public interface EntityInteract extends Cancellable {
        /** @return the player */ Player player();
        /** @return the world */ World world();
        /** @return the target */ Entity target();
        /** @return the held stack (may be empty) */ ItemStack stack();
        /** @return the hand */ Hand hand();
    }
    /** Incoming damage. */
    public interface Damage extends Cancellable {
        /** @return the entity being hurt */ LivingEntity entity();
        /** @return the source */ DamageSource source();
        /** @return incoming amount */ float amount();
        /** @param amount new amount */ void setAmount(float amount);
    }
    /** Death. */
    public interface Death extends Event {
        /** @return the entity that died */ LivingEntity entity();
        /** @return the source */ DamageSource source();
    }
    /** Chat. */
    public interface Chat extends Cancellable {
        /** @return the speaker */ Player player();
        /** @return the message */ String message();
        /** @param message replacement (experimental; adapters may ignore it) */ void setMessage(String message);
    }
    /** Crafting result taken. */
    public interface Craft extends Event {
        /** @return the crafter */ Player player();
        /** @return the result stack */ ItemStack result();
    }
}
