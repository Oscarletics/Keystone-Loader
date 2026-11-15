package net.neoforged.neoforge.transfer.transaction;

import java.util.ArrayList;
import java.util.List;

/**
 * Something that changes inside transactions: call {@link #updateSnapshots} before each change; the journal snapshots
 * itself once per transaction depth and is reverted to that snapshot if the transaction is aborted.
 * {@link #onRootCommit} runs once the outermost transaction committed (for example to mark a block entity dirty).
 * Keystone's implementation of NeoForge's transfer API.
 */
public abstract class SnapshotJournal<T> {
    private static final Object NONE = new Object();
    private final List<Object> snapshots = new ArrayList<>(); // by depth; NONE where none
    private Object rootCommitted = NONE;

    public SnapshotJournal() {}

    protected abstract T createSnapshot();
    protected abstract void revertToSnapshot(T snapshot);
    protected void releaseSnapshot(T snapshot) {}
    protected void onRootCommit(T originalState) {}

    public final boolean isInTransaction() { for (Object o : snapshots) if (o != NONE) return true; return false; }

    public void updateSnapshots(TransactionContext ctx) {
        Transaction t = (Transaction) ctx;
        t.validateOpen();
        if (t.manager.innermost() != t) throw new IllegalStateException("Changes must be made in the innermost open transaction");
        int d = t.depth();
        while (snapshots.size() <= d) snapshots.add(NONE);
        if (snapshots.get(d) != NONE) return;
        snapshots.set(d, createSnapshot());
        t.journalsToClose.add(this);
    }

    @SuppressWarnings("unchecked")
    void onClose(Transaction t, boolean success) {
        int d = t.depth();
        Object snap = snapshots.get(d);
        snapshots.set(d, NONE);
        if (!success) { revertToSnapshot((T) snap); releaseSnapshot((T) snap); return; }
        if (d > 0) {
            if (snapshots.get(d - 1) == NONE) {
                snapshots.set(d - 1, snap);
                t.manager.stack.get(d - 1).journalsToClose.add(this);
            } else releaseSnapshot((T) snap);
            return;
        }
        rootCommitted = snap;
    }

    @SuppressWarnings("unchecked")
    void callOnRootCommit() {
        Object snap = rootCommitted;
        rootCommitted = NONE;
        if (snap == NONE) return;
        try { onRootCommit((T) snap); } finally { releaseSnapshot((T) snap); }
    }
}
