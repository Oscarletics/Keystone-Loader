package net.neoforged.neoforge.transfer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.SequencedCollection;
import net.neoforged.neoforge.transfer.resource.Resource;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/** Several handlers seen as one, their indices one after another. */
public class CombinedResourceHandler<T extends Resource> implements ResourceHandler<T> {
    private final List<ResourceHandler<T>> handlers;
    private final int[] baseIndex;
    private final int size;
    public CombinedResourceHandler(SequencedCollection<? extends ResourceHandler<T>> handlers) {
        this.handlers = new ArrayList<>(handlers);
        baseIndex = new int[this.handlers.size()];
        int s = 0;
        for (int i = 0; i < baseIndex.length; i++) { baseIndex[i] = s; s += this.handlers.get(i).size(); }
        size = s;
    }
    @SafeVarargs public CombinedResourceHandler(ResourceHandler<T>... handlers) { this(new ArrayList<>(Arrays.asList(handlers))); }
    protected int getHandlerIndex(int index) {
        if (index < 0 || index >= size) throw new IndexOutOfBoundsException(index);
        int lo = 0, hi = baseIndex.length - 1;
        while (lo < hi) { int mid = (lo + hi + 1) >>> 1; if (baseIndex[mid] <= index) lo = mid; else hi = mid - 1; }
        while (lo < baseIndex.length - 1 && baseIndex[lo + 1] == baseIndex[lo] && handlers.get(lo).size() == 0) lo++;
        return lo;
    }
    protected ResourceHandler<T> getHandlerFromIndex(int handlerIndex) { return handlers.get(handlerIndex); }
    protected int getSlotFromIndex(int index, int handlerIndex) { return index - baseIndex[handlerIndex]; }
    @Override public final int size() { return size; }
    @Override public T getResource(int index) { int h = getHandlerIndex(index); return handlers.get(h).getResource(getSlotFromIndex(index, h)); }
    @Override public long getAmountAsLong(int index) { int h = getHandlerIndex(index); return handlers.get(h).getAmountAsLong(getSlotFromIndex(index, h)); }
    @Override public long getCapacityAsLong(int index, T r) { int h = getHandlerIndex(index); return handlers.get(h).getCapacityAsLong(getSlotFromIndex(index, h), r); }
    @Override public boolean isValid(int index, T r) { int h = getHandlerIndex(index); return handlers.get(h).isValid(getSlotFromIndex(index, h), r); }
    @Override public int insert(int index, T r, int amount, TransactionContext tx) { int h = getHandlerIndex(index); return handlers.get(h).insert(getSlotFromIndex(index, h), r, amount, tx); }
    @Override public int insert(T r, int amount, TransactionContext tx) {
        TransferPreconditions.checkNonEmptyNonNegative(r, amount);
        int done = 0;
        for (ResourceHandler<T> h : handlers) { if (done >= amount) break; done += h.insert(r, amount - done, tx); }
        return done;
    }
    @Override public int extract(int index, T r, int amount, TransactionContext tx) { int h = getHandlerIndex(index); return handlers.get(h).extract(getSlotFromIndex(index, h), r, amount, tx); }
    @Override public int extract(T r, int amount, TransactionContext tx) {
        TransferPreconditions.checkNonEmptyNonNegative(r, amount);
        int done = 0;
        for (ResourceHandler<T> h : handlers) { if (done >= amount) break; done += h.extract(r, amount - done, tx); }
        return done;
    }
}
