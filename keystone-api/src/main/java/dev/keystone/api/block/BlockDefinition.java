package dev.keystone.api.block;

import dev.keystone.api.entity.Player;
import dev.keystone.api.item.ItemStack;
import dev.keystone.api.world.Hand;
import dev.keystone.api.world.Interaction;
import dev.keystone.api.world.World;
import dev.keystone.api.world.BlockPos;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Version-independent description of a new block. Create with {@link #builder()}. */
public final class BlockDefinition {
    /** Broad material class; adapters map it to sounds, tool and map colour. */
    public enum Material { /** */ STONE, /** */ WOOD, /** */ GLASS, /** */ METAL, /** */ PLANT, /** */ SOIL }
    private final Material material; private final float hardness, resistance; private final int light; private final boolean withItem, requiresTool;
    private final List<StateProperty<?>> properties;
    private final BlockEntityDefinition blockEntity;
    private final UseHandler onUse;
    private BlockDefinition(Builder b) {
        material = b.material; hardness = b.hardness; resistance = b.resistance; light = b.light;
        withItem = b.withItem; requiresTool = b.requiresTool;
        properties = Collections.unmodifiableList(new ArrayList<StateProperty<?>>(b.properties));
        blockEntity = b.blockEntity; onUse = b.onUse;
    }
    /**
     * @return a builder with stone defaults
     */
    public static Builder builder() { return new Builder(); }
    /**
     * @return material
     */ public Material material() { return material; }
    /**
     * @return hardness
     */ public float hardness() { return hardness; }
    /**
     * @return blast resistance
     */ public float resistance() { return resistance; }
    /**
     * @return light level 0-15
     */ public int light() { return light; }
    /**
     * @return whether a matching block item is registered
     */ public boolean withItem() { return withItem; }
    /**
     * @return whether the correct tool is needed for drops
     */ public boolean requiresTool() { return requiresTool; }
    /**
     * @return state properties, possibly empty
     */ public List<StateProperty<?>> properties() { return properties; }
    /**
     * @return block entity definition, or {@code null}
     */ public BlockEntityDefinition blockEntity() { return blockEntity; }
    /**
     * @return use/interact handler, or {@code null}
     */ public UseHandler onUse() { return onUse; }

    /**
     * Called when a player uses (right-clicks) this block. Returning {@link Interaction#PASS}
     * falls through to the default (e.g. opening a block-entity menu).
     */
    @FunctionalInterface
    public interface UseHandler {
        /**
         * @param world world
         * @param pos position
         * @param state the state at {@code pos}
         * @param player the player
         * @param hand the hand used
         * @param stack the held stack (never null; may be empty)
         * @return how the click was handled
         */
        Interaction use(World world, BlockPos pos, BlockState state, Player player, Hand hand, ItemStack stack);
    }

    /** Builder. */
    public static final class Builder {
        private Material material = Material.STONE; private float hardness = 1.5f, resistance = 6f; private int light; private boolean withItem, requiresTool;
        private final List<StateProperty<?>> properties = new ArrayList<StateProperty<?>>();
        private BlockEntityDefinition blockEntity;
        private UseHandler onUse;
        private Builder() {}
        /**
         * @param m material
         * @return this
         */ public Builder material(Material m) { material = m; return this; }
        /**
         * @param h hardness (resistance defaults to the same)
         * @return this
         */ public Builder strength(float h) { hardness = h; resistance = h; return this; }
        /**
         * @param h hardness
         * @param r resistance
         * @return this
         */ public Builder strength(float h, float r) { hardness = h; resistance = r; return this; }
        /**
         * @param level 0-15
         * @return this
         */
        public Builder light(int level) { if (level < 0 || level > 15) throw new IllegalArgumentException("light must be 0-15"); light = level; return this; }
        /**
         * @return this, also registering a block item
         */ public Builder withItem() { withItem = true; return this; }
        /**
         * @return this
         */ public Builder requiresTool() { requiresTool = true; return this; }
        /**
         * @param property a boolean or int property
         * @return this
         */ public Builder property(StateProperty<?> property) { properties.add(property); return this; }
        /**
         * @param def block entity to attach
         * @return this
         */ public Builder blockEntity(BlockEntityDefinition def) { blockEntity = def; return this; }
        /**
         * @param handler called on right-click
         * @return this
         */ public Builder onUse(UseHandler handler) { onUse = handler; return this; }
        /**
         * @return the definition
         */ public BlockDefinition build() { return new BlockDefinition(this); }
    }
}
