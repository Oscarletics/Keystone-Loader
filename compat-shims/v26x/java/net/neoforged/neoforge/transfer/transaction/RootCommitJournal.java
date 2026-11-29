package net.neoforged.neoforge.transfer.transaction;

/** Runs an action once, when the outermost transaction it was used in commits. */
public final class RootCommitJournal extends SnapshotJournal<Void> {
    private final Runnable action;
    public RootCommitJournal(Runnable action) { this.action = action; }
    @Override protected Void createSnapshot() { return null; }
    @Override protected void revertToSnapshot(Void snapshot) {}
    @Override protected void onRootCommit(Void snapshot) { action.run(); }
}
