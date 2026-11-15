package net.neoforged.neoforge.event;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;

/**
 * Mod-bus event posted once after registration: changes items' default data components. On 26.x item components are
 * built from registered initializers when registries load, so Keystone adds the mods' changes as vanilla initializers
 * (run after the item's own).
 */
public final class ModifyDefaultComponentsEvent extends Event implements IModBusEvent {
    public ModifyDefaultComponentsEvent() {}

    public void modify(ItemLike item, Initializer init) {
        Item it = item.asItem();
        BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.add(it.builtInRegistryHolder().key(), (b, p, k) -> init.run(b, p, it));
    }

    public void modifyMatching(ItemWithComponentsPredicate predicate, Initializer init) {
        for (Item it : BuiltInRegistries.ITEM)
            BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.add(it.builtInRegistryHolder().key(), (b, p, k) -> {
                DataComponentMap now;
                try { now = b.build(); } catch (RuntimeException e) { return; }
                if (predicate.test(it, now)) init.run(b, p, it);
            });
    }

    @FunctionalInterface
    public interface Initializer {
        void run(DataComponentMap.Builder builder, HolderLookup.Provider registries, Item item);
        default Initializer andThen(Initializer next) { return (b, p, i) -> { run(b, p, i); next.run(b, p, i); }; }
    }

    @FunctionalInterface
    public interface ItemWithComponentsPredicate {
        boolean test(Item item, DataComponentGetter components);
    }
}
