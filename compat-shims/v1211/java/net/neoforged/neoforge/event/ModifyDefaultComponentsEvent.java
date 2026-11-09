package net.neoforged.neoforge.event;

import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.PatchedDataComponentMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;

/** Mod-bus event posted once after registration: changes the default data components of items (all sides run it). */
public final class ModifyDefaultComponentsEvent extends Event implements IModBusEvent {
    public ModifyDefaultComponentsEvent() {}
    public void modify(ItemLike item, Consumer<DataComponentPatch.Builder> patch) {
        Item it = item.asItem();
        DataComponentPatch.Builder b = DataComponentPatch.builder();
        patch.accept(b);
        DataComponentPatch p = b.build();
        if (p.isEmpty()) return;
        PatchedDataComponentMap m = PatchedDataComponentMap.fromPatch(it.components(), p);
        it.components = net.minecraft.core.component.DataComponentMap.builder().addAll(m).build(); // not26x
        //26x it.builtInRegistryHolder().bindComponents(net.minecraft.core.component.DataComponentMap.builder().addAll(m).build());
    }
    public void modifyMatching(Predicate<? super Item> predicate, Consumer<DataComponentPatch.Builder> patch) {
        getAllItems().filter(predicate).forEach(i -> modify(i, patch));
    }
    public Stream<Item> getAllItems() { return BuiltInRegistries.ITEM.stream(); }
}
