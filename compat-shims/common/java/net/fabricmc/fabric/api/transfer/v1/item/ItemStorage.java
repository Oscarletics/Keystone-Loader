package net.fabricmc.fabric.api.transfer.v1.item;

import net.fabricmc.fabric.api.lookup.v1.block.BlockApiLookup;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;

/** Item storage lookups (Keystone registers no vanilla providers; mods' own providers work between Fabric mods). */
public final class ItemStorage {
    private ItemStorage() {}
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static final BlockApiLookup<Storage<ItemVariant>, Direction> SIDED =
            BlockApiLookup.get(ResourceLocation.tryParse("fabric:sided_item_storage"), (Class<Storage<ItemVariant>>) (Class) Storage.class, Direction.class);
}
