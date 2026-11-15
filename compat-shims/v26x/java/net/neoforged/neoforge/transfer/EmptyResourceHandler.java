package net.neoforged.neoforge.transfer;

import net.neoforged.neoforge.transfer.resource.Resource;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/** A handler with no indices. */
public final class EmptyResourceHandler<T extends Resource> implements ResourceHandler<T> {
    @SuppressWarnings("rawtypes") private static final EmptyResourceHandler INSTANCE = new EmptyResourceHandler<>();
    private EmptyResourceHandler() {}
    @SuppressWarnings("unchecked") public static <T extends Resource> EmptyResourceHandler<T> instance() { return INSTANCE; }
    @Override public int size() { return 0; }
    @Override public int insert(int index, T resource, int amount, TransactionContext tx) { return 0; }
    @Override public int extract(int index, T resource, int amount, TransactionContext tx) { return 0; }
    @Override public T getResource(int index) { throw new IndexOutOfBoundsException(index); }
    @Override public long getAmountAsLong(int index) { return 0; }
    @Override public long getCapacityAsLong(int index, T resource) { return 0; }
    @Override public boolean isValid(int index, T resource) { return false; }
    @Override public String toString() { return "EmptyResourceHandler"; }
}
