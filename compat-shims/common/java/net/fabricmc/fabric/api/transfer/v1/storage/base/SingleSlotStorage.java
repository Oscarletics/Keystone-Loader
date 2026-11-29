package net.fabricmc.fabric.api.transfer.v1.storage.base;

import java.util.Collections;
import java.util.Iterator;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;

/** A storage that is a single slot (its own only view). */
public interface SingleSlotStorage<T> extends Storage<T>, StorageView<T> {
    @Override default Iterator<StorageView<T>> iterator() { return Collections.<StorageView<T>>singletonList(this).iterator(); }
    @Override long extract(T resource, long maxAmount, net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext transaction);
}
