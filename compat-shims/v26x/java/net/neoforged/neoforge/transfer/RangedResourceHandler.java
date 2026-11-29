package net.neoforged.neoforge.transfer;

import java.util.function.Supplier;
import net.neoforged.neoforge.transfer.resource.Resource;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/** A view of indices [start, end) of another handler. */
public class RangedResourceHandler<T extends Resource> extends DelegatingResourceHandler<T> {
    protected int start, end;
    public static <T extends Resource> RangedResourceHandler<T> of(ResourceHandler<T> h, int start, int end) { return new RangedResourceHandler<>(h, start, end); }
    public static <T extends Resource> RangedResourceHandler<T> of(Supplier<ResourceHandler<T>> h, int start, int end) { return new RangedResourceHandler<>(h, start, end); }
    public static <T extends Resource> RangedResourceHandler<T> ofSingleIndex(ResourceHandler<T> h, int index) { return of(h, index, index + 1); }
    public static <T extends Resource> RangedResourceHandler<T> ofSingleIndex(Supplier<ResourceHandler<T>> h, int index) { return of(h, index, index + 1); }
    protected RangedResourceHandler(ResourceHandler<T> h, int start, int end) { this(() -> h, start, end); }
    protected RangedResourceHandler(Supplier<ResourceHandler<T>> h, int start, int end) {
        super(h);
        if (start < 0 || end < start) throw new IllegalArgumentException("Invalid range " + start + ".." + end);
        this.start = start; this.end = end;
    }
    @Override public int size() { return end - start; }
    @Override protected int convertIndex(int index) { if (index < 0 || index >= size()) throw new IndexOutOfBoundsException(index); return start + index; }
    @Override public int insert(T resource, int amount, TransactionContext tx) {
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        int done = 0;
        for (int i = 0; i < size() && done < amount; i++) done += insert(i, resource, amount - done, tx);
        return done;
    }
    @Override public int extract(T resource, int amount, TransactionContext tx) {
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        int done = 0;
        for (int i = 0; i < size() && done < amount; i++) done += extract(i, resource, amount - done, tx);
        return done;
    }
}
