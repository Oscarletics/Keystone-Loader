package net.neoforged.neoforge.transfer.energy;

import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/** Holds no energy and accepts none. */
public final class EmptyEnergyHandler implements EnergyHandler {
    public static final EmptyEnergyHandler INSTANCE = new EmptyEnergyHandler();
    private EmptyEnergyHandler() {}
    @Override public long getAmountAsLong() { return 0; }
    @Override public long getCapacityAsLong() { return 0; }
    @Override public int insert(int amount, TransactionContext tx) { return 0; }
    @Override public int extract(int amount, TransactionContext tx) { return 0; }
}
