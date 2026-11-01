package net.neoforged.neoforge.energy;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.*;
import net.neoforged.neoforge.common.util.INBTSerializable;
public class EnergyStorage implements IEnergyStorage, INBTSerializable<Tag> {
    protected int energy, capacity, maxReceive, maxExtract;
    public EnergyStorage(int capacity) { this(capacity, capacity, capacity, 0); }
    public EnergyStorage(int capacity, int maxTransfer) { this(capacity, maxTransfer, maxTransfer, 0); }
    public EnergyStorage(int capacity, int maxReceive, int maxExtract) { this(capacity, maxReceive, maxExtract, 0); }
    public EnergyStorage(int capacity, int maxReceive, int maxExtract, int energy) { this.capacity = capacity; this.maxReceive = maxReceive; this.maxExtract = maxExtract; this.energy = Math.max(0, Math.min(capacity, energy)); }
    public int receiveEnergy(int v, boolean sim) { if (!canReceive() || v <= 0) return 0; int r = Math.min(capacity - energy, Math.min(maxReceive, v)); if (!sim) energy += r; return r; }
    public int extractEnergy(int v, boolean sim) { if (!canExtract() || v <= 0) return 0; int r = Math.min(energy, Math.min(maxExtract, v)); if (!sim) energy -= r; return r; }
    public int getEnergyStored() { return energy; }
    public int getMaxEnergyStored() { return capacity; }
    public boolean canExtract() { return maxExtract > 0; }
    public boolean canReceive() { return maxReceive > 0; }
    public Tag serializeNBT(HolderLookup.Provider p) { return IntTag.valueOf(energy); }
    public void deserializeNBT(HolderLookup.Provider p, Tag t) { if (t instanceof IntTag i) energy = i.getAsInt(); }
}
