package dev.keystone.api.spi;

import dev.keystone.api.Identifier;
import dev.keystone.api.block.Block;
import dev.keystone.api.block.BlockDefinition;
import dev.keystone.api.entity.Player;
import dev.keystone.api.gui.HudOverlay;
import dev.keystone.api.gui.MenuDefinition;
import dev.keystone.api.gui.MenuType;
import dev.keystone.api.gui.SimpleScreen;
import dev.keystone.api.item.Item;
import dev.keystone.api.item.ItemDefinition;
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
}
