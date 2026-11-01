package net.fabricmc.fabric.api.transfer.v1.transaction.base;

import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;

import java.util.ArrayList;
import java.util.List;

/** Saves a snapshot before the first change in each transaction level and restores it if that level aborts. */
public abstract class SnapshotParticipant<T> implements TransactionContext.CloseCallback, TransactionContext.OuterCloseCallback {
    private final List<T> snapshots = new ArrayList<>();

    protected abstract T createSnapshot();
    protected abstract void readSnapshot(T snapshot);
    protected void releaseSnapshot(T snapshot) {}
    protected void onFinalCommit() {}

    /** Call before every change. */
    public void updateSnapshots(TransactionContext tx) {
        while (snapshots.size() <= tx.nestingDepth()) snapshots.add(null);
        if (snapshots.get(tx.nestingDepth()) == null) {
            snapshots.set(tx.nestingDepth(), createSnapshot());
            tx.addCloseCallback(this);
        }
    }

    @Override public void onClose(TransactionContext tx, TransactionContext.Result result) {
        int d = tx.nestingDepth();
        T snap = snapshots.set(d, null);
        if (result.wasAborted()) { readSnapshot(snap); releaseSnapshot(snap); }
        else if (d > 0) {
            if (snapshots.get(d - 1) == null) { snapshots.set(d - 1, snap); tx.getOpenTransaction(d - 1).addCloseCallback(this); }
            else releaseSnapshot(snap);
        } else { releaseSnapshot(snap); tx.addOuterCloseCallback(this); }
    }

    @Override public void afterOuterClose(TransactionContext.Result result) { onFinalCommit(); }
}
