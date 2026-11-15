package net.neoforged.fml;

import java.util.*;
import java.util.function.Consumer;
import net.neoforged.neoforgespi.language.IModInfo;
import net.neoforged.fml.loading.moddiscovery.ModFileInfo;
import dev.keystone.compat.neoforge.NeoForgeRuntime;
/** Every mod the game loaded (NeoForge, Fabric and Keystone mods all count as loaded). */
public class ModList {
    private static final ModList INSTANCE = new ModList();
    public static ModList get() { return INSTANCE; }
    public boolean isLoaded(String id) { return NeoForgeRuntime.isLoaded(id); }
    public Optional<? extends ModContainer> getModContainerById(String id) { return Optional.ofNullable(NeoForgeRuntime.container(id)); }
    public List<IModInfo> getMods() { List<IModInfo> r = new ArrayList<>(); for (ModContainer c : NeoForgeRuntime.containers()) r.add(c.getModInfo()); return r; }
    public List<ModFileInfo> getModFiles() { return NeoForgeRuntime.files(); }
    public ModFileInfo getModFileById(String id) { return net.neoforged.fml.loading.LoadingModList.get().getModFileById(id); } // not26x
//26x     public net.neoforged.neoforgespi.language.IModFileInfo getModFileById(String id) { return net.neoforged.fml.loading.LoadingModList.get().getModFileById(id); }
    public int size() { return NeoForgeRuntime.containers().size(); }
    public void forEachModContainer(java.util.function.BiConsumer<String, ModContainer> c) { for (ModContainer m : NeoForgeRuntime.containers()) c.accept(m.getModId(), m); }
    public void forEachModFile(Consumer<ModFileInfo> c) { for (ModFileInfo f : NeoForgeRuntime.files()) c.accept(f); }
    public boolean isLoading() { return false; }
    public List<net.neoforged.neoforgespi.language.ModFileScanData> getAllScanData() { return dev.keystone.compat.neoforge.ScanData.all(); }
}
