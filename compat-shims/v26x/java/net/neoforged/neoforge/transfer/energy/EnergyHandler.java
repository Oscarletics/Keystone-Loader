package net.neoforged.neoforge.transfer.energy;

import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/** Stored energy (NeoForge 26.x transfer API). */
public interface EnergyHandler {
    long getAmountAsLong();
    default int getAmountAsInt() { return (int) Math.min(Integer.MAX_VALUE, getAmountAsLong()); }
    long getCapacityAsLong();
    default int getCapacityAsInt() { return (int) Math.min(Integer.MAX_VALUE, getCapacityAsLong()); }
    int insert(int amount, TransactionContext tx);
    int extract(int amount, TransactionContext tx);
}
