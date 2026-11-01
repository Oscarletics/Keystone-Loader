package net.fabricmc.fabric.api.resource;

import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/** Load-then-apply reload listener. */
public interface SimpleResourceReloadListener<T> extends IdentifiableResourceReloadListener {
    @Override
    default CompletableFuture<Void> reload(PreparationBarrier barrier, ResourceManager manager, ProfilerFiller prepareProfiler, ProfilerFiller applyProfiler, Executor prepareExecutor, Executor applyExecutor) {
        return load(manager, prepareProfiler, prepareExecutor).thenCompose(barrier::wait).thenCompose(d -> apply(d, manager, applyProfiler, applyExecutor));
    }
    CompletableFuture<T> load(ResourceManager manager, ProfilerFiller profiler, Executor executor);
    CompletableFuture<Void> apply(T data, ResourceManager manager, ProfilerFiller profiler, Executor executor);
}
