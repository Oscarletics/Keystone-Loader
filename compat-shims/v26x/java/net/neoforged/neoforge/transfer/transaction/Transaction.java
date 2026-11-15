package net.neoforged.neoforge.transfer.transaction;

import java.util.ArrayList;
import java.util.List;

/**
 * A (possibly nested) transaction: changes made through it are kept on {@link #commit()} and rolled back on
 * {@link #close()} without a commit. Use with try-with-resources. Keystone's implementation of NeoForge's transfer API.
 */
public final class Transaction implements AutoCloseable, TransactionContext {
    /** Where the current thread is in the transaction lifecycle. */
    public enum Lifecycle { NONE, OPEN, CLOSING, ROOT_CLOSING }

    final TransactionManager manager;
    private final int depth;
    boolean open = true;
    final List<SnapshotJournal<?>> journalsToClose = new ArrayList<>();
    Class<?> callerClass;

    Transaction(TransactionManager manager, int depth, Class<?> callerClass) { this.manager = manager; this.depth = depth; this.callerClass = callerClass; }

    /** Opens the outermost transaction; fails if this thread already has one open. */
    public static Transaction openRoot() {
        TransactionManager m = TransactionManager.get();
        if (!m.stack.isEmpty()) throw new IllegalStateException("A root transaction is already open on this thread: " + m.innermost().getDebugName());
        if (m.lifecycle == Lifecycle.CLOSING || m.lifecycle == Lifecycle.ROOT_CLOSING) throw new IllegalStateException("Cannot open a transaction while one is closing");
        return push(m);
    }

    /** Opens a nested transaction inside {@code parent} (which must be the innermost open one), or a root one when null. */
    public static Transaction open(TransactionContext parent) {
        if (parent == null) return openRoot();
        TransactionManager m = TransactionManager.get();
        Transaction p = (Transaction) parent;
        p.validateOpen();
        if (m.innermost() != p) throw new IllegalStateException("Transaction " + p.getDebugName() + " is not the innermost open transaction");
        return push(m);
    }

    private static Transaction push(TransactionManager m) {
        Transaction t = new Transaction(m, m.stack.size(), null);
        m.stack.add(t);
        m.lifecycle = Lifecycle.OPEN;
        return t;
    }

    public static Lifecycle getLifecycle() { return TransactionManager.get().lifecycle; }

    public static TransactionContext getCurrentOpenedTransaction() { return TransactionManager.get().innermost(); }

    public void commit() { finish(true); }

    @Override public void close() { if (open) finish(false); }

    private void finish(boolean success) {
        validateOpen();
        if (manager.innermost() != this) throw new IllegalStateException("Transaction " + getDebugName() + " is not the innermost open transaction");
        manager.lifecycle = depth == 0 ? Lifecycle.ROOT_CLOSING : Lifecycle.CLOSING;
        List<SnapshotJournal<?>> journals = new ArrayList<>(journalsToClose);
        journalsToClose.clear();
        RuntimeException failure = null;
        try {
            for (int i = journals.size() - 1; i >= 0; i--) {
                try { journals.get(i).onClose(this, success); } catch (RuntimeException e) { if (failure == null) failure = e; else failure.addSuppressed(e); }
            }
        } finally {
            open = false;
            manager.stack.remove(manager.stack.size() - 1);
            manager.lifecycle = manager.stack.isEmpty() ? Lifecycle.NONE : Lifecycle.OPEN;
        }
        if (success && depth == 0) {
            for (SnapshotJournal<?> j : journals) {
                try { j.callOnRootCommit(); } catch (RuntimeException e) { if (failure == null) failure = e; else failure.addSuppressed(e); }
            }
        }
        if (failure != null) throw failure;
    }

    @Override public int depth() { return depth; }

    void validateOpen() { if (!open) throw new IllegalStateException("Transaction " + getDebugName() + " is closed"); }

    String getDebugName() { return "Transaction[depth=" + depth + "]"; }

    @Override public String toString() { return getDebugName() + (open ? "" : " (closed)"); }
}
