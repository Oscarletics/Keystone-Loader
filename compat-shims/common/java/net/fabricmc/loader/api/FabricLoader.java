package net.fabricmc.loader.api;

import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.entrypoint.EntrypointContainer;

import java.io.File;
import java.nio.file.Path;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** Fabric Loader's public API, answered by Keystone. */
public interface FabricLoader {
    static FabricLoader getInstance() { return dev.keystone.compat.fabric.FabricLoaderImpl.INSTANCE; }
    <T> List<T> getEntrypoints(String key, Class<T> type);
    <T> List<EntrypointContainer<T>> getEntrypointContainers(String key, Class<T> type);
    default <T> void invokeEntrypoints(String key, Class<T> type, java.util.function.Consumer<? super T> invoker) { for (T t : getEntrypoints(key, type)) invoker.accept(t); }
    ObjectShare getObjectShare();
    MappingResolver getMappingResolver();
    Optional<ModContainer> getModContainer(String id);
    Collection<ModContainer> getAllMods();
    boolean isModLoaded(String id);
    boolean isDevelopmentEnvironment();
    EnvType getEnvironmentType();
    Object getGameInstance();
    Path getGameDir();
    @Deprecated default File getGameDirectory() { return getGameDir().toFile(); }
    Path getConfigDir();
    @Deprecated default File getConfigDirectory() { return getConfigDir().toFile(); }
    String[] getLaunchArguments(boolean sanitize);
}
