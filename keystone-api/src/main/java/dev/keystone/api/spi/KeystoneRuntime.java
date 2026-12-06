package dev.keystone.api.spi;

import dev.keystone.api.Identifier;
import dev.keystone.api.block.Block;
import dev.keystone.api.block.BlockDefinition;
import dev.keystone.api.effect.MobEffect;
import dev.keystone.api.effect.MobEffectDefinition;
import dev.keystone.api.entity.Entity;
import dev.keystone.api.entity.EntityDefinition;
import dev.keystone.api.entity.EntityType;
import dev.keystone.api.entity.Player;
import dev.keystone.api.gui.HudOverlay;
import dev.keystone.api.gui.MenuDefinition;
import dev.keystone.api.gui.MenuType;
import dev.keystone.api.gui.SimpleScreen;
import dev.keystone.api.item.Item;
import dev.keystone.api.item.ItemDefinition;
import dev.keystone.api.particle.ParticleDefinition;
import dev.keystone.api.particle.ParticleType;
import dev.keystone.api.sound.SoundDefinition;
import dev.keystone.api.sound.SoundEvent;
import dev.keystone.api.item.ItemStack;
import dev.keystone.api.registry.Registry;
import dev.keystone.api.text.Text;
import dev.keystone.api.world.BlockPos;
import java.util.Iterator;
import java.util.ServiceLoader;
import java.util.function.Function;

/**
 * Service-provider interface implemented by each version adapter. Mods do not call this
 * directly; static helpers such as {@code Registries} delegate to it.
 */
public interface KeystoneRuntime {
    /**
     * @return the block registry
     */
    Registry<BlockDefinition, Block> blocks();
    /**
     * @return the item registry
     */
    Registry<ItemDefinition, Item> items();
    /**
     * @return the container menu registry
     */
    Registry<MenuDefinition, MenuType> menus();
    /**
     * @return the sound-event registry
     */
    Registry<SoundDefinition, SoundEvent> sounds();
    /**
     * @return the mob-effect registry
     */
    Registry<MobEffectDefinition, MobEffect> effects();
    /**
     * @return the particle-type registry
     */
    Registry<ParticleDefinition, ParticleType> particles();
    /**
     * @param item the item
     * @param count stack size
     * @return a new stack
     */
    ItemStack createStack(Item item, int count);

    /**
     * @param player the player
     * @param type bound menu type
     * @param title window title
     * @param pos optional block position
     */
    void openMenu(Player player, MenuType type, Text title, BlockPos pos);
    /**
     * @param player the player
     * @param id registered simple-screen id
     * @param title title
     */
    void openSimpleScreen(Player player, Identifier id, Text title);
    /**
     * @param id screen id
     * @param factory factory
     */
    void registerSimpleScreen(Identifier id, Function<Text, SimpleScreen> factory);
    /**
     * @param overlay HUD overlay
     */
    void registerHud(HudOverlay overlay);
    /**
     * @param screen screen to open on the client
     */
    void openClientScreen(SimpleScreen screen);
    /**
     * @param world world
     * @param x x
     * @param y y
     * @param z z
     * @param sound sound id
     * @param volume volume
     * @param pitch pitch
     */
    void playSound(dev.keystone.api.world.World world, double x, double y, double z, Identifier sound, float volume, float pitch);
    /**
     * @param player player
     * @param sound sound id
     * @param volume volume
     * @param pitch pitch
     */
    void playSound(Player player, Identifier sound, float volume, float pitch);
    /**
     * @param world world
     * @param type particle type id
     * @param x x
     * @param y y
     * @param z z
     * @param count count
     * @param vx x spread
     * @param vy y spread
     * @param vz z spread
     * @param speed speed
     */
    void spawnParticles(dev.keystone.api.world.World world, Identifier type, double x, double y, double z, int count, double vx, double vy, double vz, double speed);
    /**
     * @param id binding id
     * @param defaultKey default key name
     * @param category grouping label
     * @param onPress press callback
     */
    void registerKeyBinding(Identifier id, String defaultKey, String category, Runnable onPress);

    /**
     * Finds the active runtime via {@link ServiceLoader}.
     * @return the runtime
     * @throws IllegalStateException if no adapter is installed (e.g. running outside the game)
     */
    static KeystoneRuntime get() { return Holder.INSTANCE; }

    /** Lazy holder. */
    final class Holder {
        private Holder() {}
        static final KeystoneRuntime INSTANCE = load();
        private static KeystoneRuntime load() {
            Iterator<KeystoneRuntime> it = ServiceLoader.load(KeystoneRuntime.class).iterator();
            if (!it.hasNext()) throw new IllegalStateException("No Keystone runtime found: is this running inside the Keystone loader?");
            return it.next();
        }
    }

    /** @return entity-type registry */
    Registry<EntityDefinition, EntityType> entities();
    /**
     * Spawns an entity on the server. Returns null on the client or if the type is unknown.
     * @param world world @param type type id @param x x @param y y @param z z
     */
    Entity spawnEntity(dev.keystone.api.world.World world, dev.keystone.api.Identifier type, double x, double y, double z);
    /**
     * Throws a registered or vanilla entity from the player's look direction.
     * @param player thrower @param type type id @param speed speed
     * @return the entity, or {@code null}
     */
    default dev.keystone.api.entity.Entity shootEntity(dev.keystone.api.entity.Player player, dev.keystone.api.Identifier type, double speed) { return null; }

    /**
     * Opens the in-game config screen for a mod. No-op if the mod has no registered config.
     * @param player the player
     * @param modId the mod id
     */
    default void openConfigScreen(dev.keystone.api.entity.Player player, String modId) {}

    // ---- Stage 6: data, worldgen, enchantments, rendering ----

    /** @return the enchantment registry */
    default Registry<dev.keystone.api.enchantment.EnchantmentDefinition, dev.keystone.api.enchantment.Enchantment> enchantments() { throw unsupported("enchantments"); }
    /** @param stack stack @param id enchantment @return level */
    default int enchantmentLevel(ItemStack stack, Identifier id) { throw unsupported("enchantmentLevel"); }
    /** @param stack stack @param id enchantment @param level level @return whether it exists */
    default boolean enchant(ItemStack stack, Identifier id, int level) { throw unsupported("enchant"); }
    /** @param stack stack @param id enchantment @return whether the enchanting table, anvil and /enchant accept it on the stack */
    default boolean canEnchant(ItemStack stack, Identifier id) { throw unsupported("canEnchant"); }
    /** @param stack stack @return enchantments with levels */
    default java.util.Map<Identifier, Integer> enchantments(ItemStack stack) { throw unsupported("enchantments"); }
    /** @param id enchantment @param level level @return an enchanted book */
    default ItemStack enchantedBook(Identifier id, int level) { throw unsupported("enchantedBook"); }
    /** @param player player @param id advancement @return changed */
    default boolean grantAdvancement(Player player, Identifier id) { throw unsupported("grantAdvancement"); }
    /** @param player player @param id advancement @return changed */
    default boolean revokeAdvancement(Player player, Identifier id) { throw unsupported("revokeAdvancement"); }
    /** @param player player @param id advancement @return done */
    default boolean hasAdvancement(Player player, Identifier id) { throw unsupported("hasAdvancement"); }
    /** @param type registry @param tag tag @param entry entry @return membership */
    default boolean isInTag(dev.keystone.api.data.TagType type, Identifier tag, Identifier entry) { throw unsupported("isInTag"); }
    /** @param world world @param feature placed feature @param pos origin @return placed */
    default boolean placeFeature(dev.keystone.api.world.World world, Identifier feature, BlockPos pos) { throw unsupported("placeFeature"); }
    /** @param world world @param pos position @return biome id */
    default Identifier biomeAt(dev.keystone.api.world.World world, BlockPos pos) { throw unsupported("biomeAt"); }
    /** @param block block @param renderer renderer */
    default void registerBlockEntityRenderer(Identifier block, dev.keystone.api.client.render.BlockEntityRenderer renderer) { throw unsupported("registerBlockEntityRenderer"); }
    /** @param type entity type @param hook hook */
    default void registerEntityRenderHook(Identifier type, dev.keystone.api.client.render.EntityRenderHook hook) { throw unsupported("registerEntityRenderHook"); }
    /** @param id property id @param property value */
    default void registerItemProperty(Identifier id, dev.keystone.api.client.render.ItemProperty property) { throw unsupported("registerItemProperty"); }
    /** @param item item @param tint colour */
    default void registerItemTint(Identifier item, dev.keystone.api.client.render.ItemTint tint) { throw unsupported("registerItemTint"); }
    /** @param block block @param tint colour */
    default void registerBlockTint(Identifier block, dev.keystone.api.client.render.BlockTint tint) { throw unsupported("registerBlockTint"); }
    /** @param block block @param layer layer */
    default void setBlockRenderLayer(Identifier block, dev.keystone.api.client.render.RenderLayer layer) { throw unsupported("setBlockRenderLayer"); }

    /** @param what the method @return the exception */
    static UnsupportedOperationException unsupported(String what) { return new UnsupportedOperationException(what + " is not supported by this Keystone adapter"); }
}

