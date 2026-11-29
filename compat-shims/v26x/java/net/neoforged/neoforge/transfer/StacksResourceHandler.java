package net.neoforged.neoforge.transfer;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.NonNullList;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.common.util.ValueIOSerializable;
import net.neoforged.neoforge.transfer.resource.Resource;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/**
 * A handler backed by a list of stacks (S, for example ItemStack) holding resources (T). Each index is journaled on
 * its own, so a transaction only snapshots the indices it touches; {@link #onContentsChanged} runs once the outermost
 * transaction committed, with the index's contents before the change.
 */
public abstract class StacksResourceHandler<S, T extends Resource> implements ResourceHandler<T>, ValueIOSerializable {
    public static final String VALUE_IO_KEY = "stacks";
    protected final S emptyStack;
    protected NonNullList<S> stacks;
    protected final Codec<NonNullList<S>> codec;
    private final List<IndexJournal> journals = new ArrayList<>();

    protected StacksResourceHandler(int size, S emptyStack, Codec<S> stackCodec) { this(NonNullList.withSize(size, emptyStack), emptyStack, stackCodec); }

    protected StacksResourceHandler(NonNullList<S> stacks, S emptyStack, Codec<S> stackCodec) {
        this.emptyStack = emptyStack;
        this.stacks = stacks;
        this.codec = stackCodec.listOf().xmap(l -> { NonNullList<S> n = NonNullList.withSize(l.size(), emptyStack); for (int i = 0; i < l.size(); i++) n.set(i, l.get(i)); return n; }, ArrayList::new);
    }

    protected void setStacks(NonNullList<S> stacks) { this.stacks = stacks; journals.clear(); }

    @Override public void serialize(ValueOutput output) { output.store(VALUE_IO_KEY, codec, stacks); }

    @Override public void deserialize(ValueInput input) {
        input.read(VALUE_IO_KEY, codec).ifPresent(loaded -> {
            for (int i = 0; i < stacks.size(); i++) stacks.set(i, i < loaded.size() ? loaded.get(i) : emptyStack);
        });
    }

    /** Sets an index directly (no transaction). */
    public void set(int index, T resource, int amount) {
        S before = stacks.get(index);
        stacks.set(index, amount <= 0 || resource.isEmpty() ? emptyStack : getStackFrom(resource, amount));
        onContentsChanged(index, before);
    }

    protected abstract T getResourceFrom(S stack);
    protected abstract int getAmountFrom(S stack);
    protected abstract S getStackFrom(T resource, int amount);
    protected abstract S copyOf(S stack);
    protected boolean matches(S stack, T resource) { return getResourceFrom(stack).equals(resource); }
    @Override public boolean isValid(int index, T resource) { return true; }
    protected abstract int getCapacity(int index, T resource);
    protected void onContentsChanged(int index, S previousContents) {}

    public NonNullList<S> copyToList() {
        NonNullList<S> l = NonNullList.withSize(stacks.size(), emptyStack);
        for (int i = 0; i < stacks.size(); i++) l.set(i, copyOf(stacks.get(i)));
        return l;
    }

    @Override public int size() { return stacks.size(); }
    @Override public T getResource(int index) { return getResourceFrom(stacks.get(index)); }
    @Override public long getAmountAsLong(int index) { return getAmountFrom(stacks.get(index)); }
    @Override public long getCapacityAsLong(int index, T resource) { return getCapacity(index, resource); }

    @Override public int insert(int index, T resource, int amount, TransactionContext tx) {
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        if (amount == 0 || !isValid(index, resource)) return 0;
        S cur = stacks.get(index);
        int have = getAmountFrom(cur);
        if (have > 0 && !matches(cur, resource)) return 0;
        int n = Math.min(amount, getCapacity(index, resource) - have);
        if (n <= 0) return 0;
        journal(index).updateSnapshots(tx);
        stacks.set(index, getStackFrom(resource, have + n));
        return n;
    }

    @Override public int extract(int index, T resource, int amount, TransactionContext tx) {
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        if (amount == 0) return 0;
        S cur = stacks.get(index);
        int have = getAmountFrom(cur);
        if (have == 0 || !matches(cur, resource)) return 0;
        int n = Math.min(amount, have);
        journal(index).updateSnapshots(tx);
        stacks.set(index, have - n == 0 ? emptyStack : getStackFrom(resource, have - n));
        return n;
    }

    private IndexJournal journal(int index) {
        while (journals.size() <= index) journals.add(new IndexJournal(journals.size()));
        return journals.get(index);
    }

    private final class IndexJournal extends SnapshotJournal<S> {
        private final int index;
        IndexJournal(int index) { this.index = index; }
        @Override protected S createSnapshot() { return copyOf(stacks.get(index)); }
        @Override protected void revertToSnapshot(S snapshot) { stacks.set(index, snapshot); }
        @Override protected void onRootCommit(S originalState) { onContentsChanged(index, originalState); }
    }
}
