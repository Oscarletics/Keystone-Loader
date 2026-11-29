package net.neoforged.neoforge.transfer.item;

import net.minecraft.core.Direction;
import net.minecraft.world.WorldlyContainer;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.TransferPreconditions;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/** The slots of a {@link WorldlyContainer} reachable from one side, with its insert/extract rules. */
public class WorldlyContainerWrapper implements ResourceHandler<ItemResource> {
    private final WorldlyContainer container;
    private final Direction side;
    private final ResourceHandler<ItemResource> all;
    public WorldlyContainerWrapper(WorldlyContainer container, Direction side) { this.container = container; this.side = side; this.all = VanillaContainerWrapper.of(container); }
    private int slot(int index) { return container.getSlotsForFace(side)[index]; }
    @Override public int size() { return container.getSlotsForFace(side).length; }
    @Override public ItemResource getResource(int index) { return all.getResource(slot(index)); }
    @Override public long getAmountAsLong(int index) { return all.getAmountAsLong(slot(index)); }
    @Override public long getCapacityAsLong(int index, ItemResource r) { return all.getCapacityAsLong(slot(index), r); }
    @Override public boolean isValid(int index, ItemResource r) { return all.isValid(slot(index), r); }
    @Override public int insert(int index, ItemResource r, int amount, TransactionContext tx) {
        TransferPreconditions.checkNonEmptyNonNegative(r, amount);
        int s = slot(index);
        return container.canPlaceItemThroughFace(s, r.toStack(), side) ? all.insert(s, r, amount, tx) : 0;
    }
    @Override public int extract(int index, ItemResource r, int amount, TransactionContext tx) {
        TransferPreconditions.checkNonEmptyNonNegative(r, amount);
        int s = slot(index);
        return container.canTakeItemThroughFace(s, container.getItem(s), side) ? all.extract(s, r, amount, tx) : 0;
    }
}
