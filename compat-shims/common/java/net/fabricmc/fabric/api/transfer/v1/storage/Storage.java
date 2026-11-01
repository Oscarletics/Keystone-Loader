package net.fabricmc.fabric.api.transfer.v1.storage;

import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;

import java.util.Iterator;

/** Something resources can be inserted into and extracted from, inside a transaction. */
public interface Storage<T> extends Iterable<StorageView<T>> {
    default boolean supportsInsertion() { return true; }
    long insert(T resource, long maxAmount, TransactionContext transaction);
    default boolean supportsExtraction() { return true; }
    long extract(T resource, long maxAmount, TransactionContext transaction);
    @Override Iterator<StorageView<T>> iterator();
}
