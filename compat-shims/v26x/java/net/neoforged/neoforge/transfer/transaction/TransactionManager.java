package net.neoforged.neoforge.transfer.transaction;

import java.util.ArrayList;
import java.util.List;

/** Per-thread stack of open transactions (Keystone's implementation). */
final class TransactionManager {
    private static final ThreadLocal<TransactionManager> CURRENT = ThreadLocal.withInitial(TransactionManager::new);
    final List<Transaction> stack = new ArrayList<>();
    Transaction.Lifecycle lifecycle = Transaction.Lifecycle.NONE;
    static TransactionManager get() { return CURRENT.get(); }
    Transaction innermost() { return stack.isEmpty() ? null : stack.get(stack.size() - 1); }
}
