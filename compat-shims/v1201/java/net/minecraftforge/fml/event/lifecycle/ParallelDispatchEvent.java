package net.minecraftforge.fml.event.lifecycle;

import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import net.minecraftforge.fml.ModContainer;
/** Keystone runs these on the main thread, so enqueueWork runs at once. */
public abstract class ParallelDispatchEvent extends ModLifecycleEvent {
    protected ParallelDispatchEvent(ModContainer c) { super(c); }
    public CompletableFuture<Void> enqueueWork(Runnable r) { r.run(); return CompletableFuture.completedFuture(null); }
    public <T> CompletableFuture<T> enqueueWork(Supplier<T> s) { return CompletableFuture.completedFuture(s.get()); }
}
