package net.fabricmc.fabric.api.transfer.v1.storage;

import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;

/** One slot-like view of a storage. */
public interface StorageView<T> {
    long extract(T resource, long maxAmount, TransactionContext transaction);
    boolean isResourceBlank();
    T getResource();
    long getAmount();
    long getCapacity();
}
