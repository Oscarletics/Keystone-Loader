package net.neoforged.neoforge.transfer;

import java.util.function.Predicate;
import net.neoforged.neoforge.transfer.resource.Resource;
import net.neoforged.neoforge.transfer.resource.ResourceStack;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/** Common operations on resource handlers. */
public final class ResourceHandlerUtil {
    private ResourceHandlerUtil() {}

    public static boolean isEmpty(Resource resource, int amount) { return resource.isEmpty() || amount == 0; }

    public static boolean isEmpty(ResourceHandler<? extends Resource> h) {
        for (int i = 0; i < h.size(); i++) if (h.getAmountAsLong(i) > 0 && !h.getResource(i).isEmpty()) return false;
        return true;
    }

    public static <T extends Resource> boolean isFull(ResourceHandler<T> h) {
        for (int i = 0; i < h.size(); i++) { T r = h.getResource(i); if (r.isEmpty() || h.getAmountAsLong(i) < h.getCapacityAsLong(i, r)) return false; }
        return true;
    }

    public static <T extends Resource> boolean isValid(ResourceHandler<T> h, T resource) {
        for (int i = 0; i < h.size(); i++) if (h.isValid(i, resource)) return true;
        return false;
    }

    /** Comparator-style signal 0..15 from how full the handler is. */
    public static <T extends Resource> int getRedstoneSignalFromResourceHandler(ResourceHandler<T> h) {
        if (h.size() == 0) return 0;
        double fill = 0; boolean any = false;
        for (int i = 0; i < h.size(); i++) {
            T r = h.getResource(i); long amount = h.getAmountAsLong(i);
            if (r.isEmpty() || amount == 0) continue;
            long cap = h.getCapacityAsLong(i, r);
            if (cap > 0) fill += (double) amount / cap;
            any = true;
        }
        return any ? (int) Math.floor(1 + fill / h.size() * 14) : 0;
    }

    /** Inserts into indices that already hold the resource first, then anywhere. */
    public static <T extends Resource> int insertStacking(ResourceHandler<T> h, T resource, int amount, TransactionContext tx) {
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        int done = 0;
        for (int i = 0; i < h.size() && done < amount; i++) if (h.getAmountAsLong(i) > 0 && resource.equals(h.getResource(i))) done += h.insert(i, resource, amount - done, tx);
        for (int i = 0; i < h.size() && done < amount; i++) if (h.getAmountAsLong(i) == 0 || h.getResource(i).isEmpty()) done += h.insert(i, resource, amount - done, tx);
        return done;
    }

    public static <T extends Resource> ResourceStack<T> extractFirst(ResourceHandler<T> h, Predicate<T> filter, int amount, TransactionContext tx) {
        TransferPreconditions.checkNonNegative(amount);
        for (int i = 0; i < h.size(); i++) {
            T r = h.getResource(i);
            if (r.isEmpty() || !filter.test(r)) continue;
            int n = h.extract(r, amount, tx);
            if (n > 0) return new ResourceStack<>(r, n);
        }
        return null;
    }

    public static <T extends Resource> int move(ResourceHandler<T> from, ResourceHandler<T> to, Predicate<T> filter, int amount, TransactionContext tx) { return move(from, to, filter, amount, tx, false); }
    public static <T extends Resource> int moveStacking(ResourceHandler<T> from, ResourceHandler<T> to, Predicate<T> filter, int amount, TransactionContext tx) { return move(from, to, filter, amount, tx, true); }

    private static <T extends Resource> int move(ResourceHandler<T> from, ResourceHandler<T> to, Predicate<T> filter, int amount, TransactionContext tx, boolean stacking) {
        TransferPreconditions.checkNonNegative(amount);
        int moved = 0;
        for (int i = 0; i < from.size() && moved < amount; i++) {
            T r = from.getResource(i);
            if (r.isEmpty() || !filter.test(r)) continue;
            moved += moveIndex(from, i, to, r, amount - moved, tx, stacking);
        }
        return moved;
    }

    public static <T extends Resource> ResourceStack<T> moveFirst(ResourceHandler<T> from, ResourceHandler<T> to, Predicate<T> filter, int amount, TransactionContext tx) { return moveFirst(from, to, filter, amount, tx, false); }
    public static <T extends Resource> ResourceStack<T> moveFirstStacking(ResourceHandler<T> from, ResourceHandler<T> to, Predicate<T> filter, int amount, TransactionContext tx) { return moveFirst(from, to, filter, amount, tx, true); }

    private static <T extends Resource> ResourceStack<T> moveFirst(ResourceHandler<T> from, ResourceHandler<T> to, Predicate<T> filter, int amount, TransactionContext tx, boolean stacking) {
        TransferPreconditions.checkNonNegative(amount);
        for (int i = 0; i < from.size(); i++) {
            T r = from.getResource(i);
            if (r.isEmpty() || !filter.test(r)) continue;
            int n = moveIndex(from, i, to, r, amount, tx, stacking);
            if (n > 0) return new ResourceStack<>(r, n);
        }
        return null;
    }

    private static <T extends Resource> int moveIndex(ResourceHandler<T> from, int index, ResourceHandler<T> to, T r, int amount, TransactionContext tx, boolean stacking) {
        try (Transaction t = Transaction.open(tx)) {
            int out = from.extract(index, r, amount, t);
            if (out == 0) return 0;
            int in = stacking ? insertStacking(to, r, out, t) : to.insert(r, out, t);
            if (in == 0) return 0;
            // give back what did not fit (it just came out of this index, so it goes back in)
            if (in < out && from.insert(index, r, out - in, t) != out - in) return 0;
            t.commit();
            return in;
        }
    }

    public static <T extends Resource> boolean contains(ResourceHandler<T> h, T resource) { return indexOf(h, resource) >= 0; }

    public static <T extends Resource> int indexOf(ResourceHandler<T> h, T resource) {
        for (int i = 0; i < h.size(); i++) if (h.getAmountAsLong(i) > 0 && resource.equals(h.getResource(i))) return i;
        return -1;
    }

    /** The first resource that can actually be extracted (checked in a transaction that is rolled back), or null. */
    public static <T extends Resource> T findExtractableResource(ResourceHandler<T> h, Predicate<T> filter, TransactionContext tx) {
        for (int i = 0; i < h.size(); i++) {
            T r = h.getResource(i);
            if (r.isEmpty() || !filter.test(r)) continue;
            try (Transaction t = Transaction.open(tx)) { if (h.extract(i, r, 1, t) > 0) return r; }
        }
        return null;
    }
}
