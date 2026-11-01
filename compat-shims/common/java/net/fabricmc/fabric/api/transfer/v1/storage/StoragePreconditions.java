package net.fabricmc.fabric.api.transfer.v1.storage;

/** Argument checks used by storage implementations. */
public final class StoragePreconditions {
    private StoragePreconditions() {}
    public static void notNegative(long amount) { if (amount < 0) throw new IllegalArgumentException("Amount may not be negative, but it is: " + amount); }
    public static void notBlank(TransferVariant<?> v) { if (v.isBlank()) throw new IllegalArgumentException("Transfer variant may not be blank."); }
    public static void notBlankNotNegative(TransferVariant<?> v, long amount) { notBlank(v); notNegative(amount); }
}
