package net.neoforged.neoforge.transfer;

import net.neoforged.neoforge.transfer.resource.Resource;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/**
 * Indexed storage of resources (NeoForge 26.x transfer API, Keystone's implementation): items, fluids or anything
 * else. Changes go through a transaction and are undone if it is not committed.
 */
public interface ResourceHandler<T extends Resource> {
    int size();
    T getResource(int index);
    long getAmountAsLong(int index);
    default int getAmountAsInt(int index) { return (int) Math.min(Integer.MAX_VALUE, getAmountAsLong(index)); }
    long getCapacityAsLong(int index, T resource);
    default int getCapacityAsInt(int index, T resource) { return (int) Math.min(Integer.MAX_VALUE, getCapacityAsLong(index, resource)); }
    boolean isValid(int index, T resource);
    int insert(int index, T resource, int amount, TransactionContext transaction);
    /** Inserts into every index in order. */
    default int insert(T resource, int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        int done = 0;
        for (int i = 0, n = size(); i < n && done < amount; i++) done += insert(i, resource, amount - done, transaction);
        return done;
    }
    int extract(int index, T resource, int amount, TransactionContext transaction);
    /** Extracts from every index in order. */
    default int extract(T resource, int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        int done = 0;
        for (int i = 0, n = size(); i < n && done < amount; i++) done += extract(i, resource, amount - done, transaction);
        return done;
    }
    @SuppressWarnings({"unchecked", "rawtypes"})
    static <T extends Resource> Class<ResourceHandler<T>> asClass() { return (Class) ResourceHandler.class; }
}
