package net.fabricmc.fabric.api.transfer.v1.transaction;

import java.util.ArrayList;
import java.util.List;

/** A transaction: changes made inside it are undone unless it commits (single-threaded, like Fabric's). */
public final class Transaction implements AutoCloseable, TransactionContext {
    private static final ThreadLocal<List<Transaction>> STACK = ThreadLocal.withInitial(ArrayList::new);
    private final int depth;
    private final List<CloseCallback> close = new ArrayList<>();
    private final List<OuterCloseCallback> outer;
    private boolean open = true;

    private Transaction(int depth, List<OuterCloseCallback> outer) { this.depth = depth; this.outer = outer; }

    /** @return a new outermost transaction */
    public static Transaction openOuter() {
        if (!STACK.get().isEmpty()) throw new IllegalStateException("An outer transaction is already active on this thread");
        Transaction t = new Transaction(0, new ArrayList<>()); STACK.get().add(t); return t;
    }
    /** @return a nested transaction if one is open, else an outer one */
    public static Transaction openNested(TransactionContext maybeParent) { return maybeParent == null ? openOuter() : maybeParent.openNested(); }
    public static boolean isOpen() { return !STACK.get().isEmpty(); }
    public static TransactionContext getCurrentUnsafe() { List<Transaction> s = STACK.get(); return s.isEmpty() ? null : s.get(s.size() - 1); }

    @Override public Transaction openNested() {
        List<Transaction> s = STACK.get();
        if (s.get(s.size() - 1) != this) throw new IllegalStateException("Only the innermost open transaction can be nested");
        Transaction t = new Transaction(depth + 1, outer); s.add(t); return t;
    }
    @Override public int nestingDepth() { return depth; }
    @Override public TransactionContext getOpenTransaction(int d) { return STACK.get().get(d); }
    @Override public void addCloseCallback(CloseCallback c) { close.add(c); }
    @Override public void addOuterCloseCallback(OuterCloseCallback c) { outer.add(c); }

    public void commit() { end(Result.COMMITTED); }
    public void abort() { end(Result.ABORTED); }
    @Override public void close() { if (open) abort(); }

    private void end(Result r) {
        if (!open) throw new IllegalStateException("Transaction already closed");
        List<Transaction> s = STACK.get();
        if (s.get(s.size() - 1) != this) throw new IllegalStateException("Close nested transactions first");
        open = false;
        for (int i = close.size() - 1; i >= 0; i--) close.get(i).onClose(this, r);
        s.remove(s.size() - 1);
        if (depth == 0) for (OuterCloseCallback c : outer) c.afterOuterClose(r);
    }
}
