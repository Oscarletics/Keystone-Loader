package net.fabricmc.fabric.api.transfer.v1.transaction;

/** A (possibly nested) transaction that participants can join. */
public interface TransactionContext {
    int nestingDepth();
    TransactionContext getOpenTransaction(int nestingDepth);
    Transaction openNested();
    void addCloseCallback(CloseCallback callback);
    void addOuterCloseCallback(OuterCloseCallback callback);

    enum Result { ABORTED, COMMITTED; public boolean wasAborted() { return this == ABORTED; } public boolean wasCommitted() { return this == COMMITTED; } }
    @FunctionalInterface interface CloseCallback { void onClose(TransactionContext transaction, Result result); }
    @FunctionalInterface interface OuterCloseCallback { void afterOuterClose(Result result); }
}
