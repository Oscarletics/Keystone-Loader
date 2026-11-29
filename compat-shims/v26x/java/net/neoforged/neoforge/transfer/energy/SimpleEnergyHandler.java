package net.neoforged.neoforge.transfer.energy;

import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.common.util.ValueIOSerializable;
import net.neoforged.neoforge.transfer.TransferPreconditions;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/** An energy buffer with a capacity and per-operation insert/extract limits; {@link #onEnergyChanged} runs after the outermost commit. */
public class SimpleEnergyHandler implements EnergyHandler, ValueIOSerializable {
    protected int energy, capacity, maxInsert, maxExtract;
    private final SnapshotJournal<Integer> journal = new SnapshotJournal<>() {
        @Override protected Integer createSnapshot() { return energy; }
        @Override protected void revertToSnapshot(Integer s) { energy = s; }
        @Override protected void onRootCommit(Integer before) { if (before != energy) onEnergyChanged(before); }
    };
    public SimpleEnergyHandler(int capacity) { this(capacity, capacity, capacity, 0); }
    public SimpleEnergyHandler(int capacity, int maxTransfer) { this(capacity, maxTransfer, maxTransfer, 0); }
    public SimpleEnergyHandler(int capacity, int maxInsert, int maxExtract) { this(capacity, maxInsert, maxExtract, 0); }
    public SimpleEnergyHandler(int capacity, int maxInsert, int maxExtract, int energy) {
        if (capacity < 0 || maxInsert < 0 || maxExtract < 0) throw new IllegalArgumentException("Negative energy limits");
        this.capacity = capacity; this.maxInsert = maxInsert; this.maxExtract = maxExtract; this.energy = Math.max(0, Math.min(capacity, energy));
    }
    @Override public void serialize(ValueOutput out) { out.putInt("energy", energy); }
    @Override public void deserialize(ValueInput in) { energy = Math.max(0, Math.min(capacity, in.getIntOr("energy", 0))); }
    /** Sets the stored energy directly (no transaction). */
    public void set(int amount) { int before = energy; energy = Math.max(0, Math.min(capacity, amount)); if (before != energy) onEnergyChanged(before); }
    protected void onEnergyChanged(int previousAmount) {}
    @Override public long getAmountAsLong() { return energy; }
    @Override public long getCapacityAsLong() { return capacity; }
    @Override public int insert(int amount, TransactionContext tx) {
        TransferPreconditions.checkNonNegative(amount);
        int n = Math.min(amount, Math.min(maxInsert, capacity - energy));
        if (n <= 0) return 0;
        journal.updateSnapshots(tx); energy += n; return n;
    }
    @Override public int extract(int amount, TransactionContext tx) {
        TransferPreconditions.checkNonNegative(amount);
        int n = Math.min(amount, Math.min(maxExtract, energy));
        if (n <= 0) return 0;
        journal.updateSnapshots(tx); energy -= n; return n;
    }
}
