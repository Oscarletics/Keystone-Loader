package net.neoforged.neoforge.transfer.transaction;

/** An open transaction that resource changes are recorded in; {@link #depth()} 0 is the root. */
public interface TransactionContext {
    int depth();
}
