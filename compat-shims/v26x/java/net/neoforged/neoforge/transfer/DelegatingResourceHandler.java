package net.neoforged.neoforge.transfer;

import java.util.function.Supplier;
import net.neoforged.neoforge.transfer.resource.Resource;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/** Forwards everything to another handler (subclasses override what they change). */
public class DelegatingResourceHandler<T extends Resource> implements ResourceHandler<T> {
    protected final Supplier<ResourceHandler<T>> delegate;
    public DelegatingResourceHandler(ResourceHandler<T> delegate) { this(() -> delegate); }
    public DelegatingResourceHandler(Supplier<ResourceHandler<T>> delegate) { this.delegate = delegate; }
    public ResourceHandler<T> getDelegate() { return delegate.get(); }
    protected int convertIndex(int index) { return index; }
    @Override public int size() { return getDelegate().size(); }
    @Override public T getResource(int index) { return getDelegate().getResource(convertIndex(index)); }
    @Override public long getAmountAsLong(int index) { return getDelegate().getAmountAsLong(convertIndex(index)); }
    @Override public long getCapacityAsLong(int index, T resource) { return getDelegate().getCapacityAsLong(convertIndex(index), resource); }
    @Override public boolean isValid(int index, T resource) { return getDelegate().isValid(convertIndex(index), resource); }
    @Override public int insert(int index, T resource, int amount, TransactionContext tx) { return getDelegate().insert(convertIndex(index), resource, amount, tx); }
    @Override public int insert(T resource, int amount, TransactionContext tx) { return getDelegate().insert(resource, amount, tx); }
    @Override public int extract(int index, T resource, int amount, TransactionContext tx) { return getDelegate().extract(convertIndex(index), resource, amount, tx); }
    @Override public int extract(T resource, int amount, TransactionContext tx) { return getDelegate().extract(resource, amount, tx); }
}
