package net.minecraftforge.fml;

import java.util.*;
import java.util.function.Consumer;
import net.minecraftforge.forgespi.language.IModInfo;
import net.minecraftforge.fml.loading.moddiscovery.ModFileInfo;
import dev.keystone.compat.forge.ForgeRuntime;
/** Every mod the game loaded (Forge, Fabric and Keystone mods all count as loaded). */
public class ModList {
    private static final ModList INSTANCE = new ModList();
    public static ModList get() { return INSTANCE; }
    public boolean isLoaded(String id) { return ForgeRuntime.isLoaded(id); }
    public Optional<? extends ModContainer> getModContainerById(String id) { return Optional.ofNullable(ForgeRuntime.container(id)); }
    public List<IModInfo> getMods() { List<IModInfo> r = new ArrayList<>(); for (ModContainer c : ForgeRuntime.containers()) r.add(c.getModInfo()); return r; }
    public List<ModFileInfo> getModFiles() { return ForgeRuntime.files(); }
    public ModFileInfo getModFileById(String id) { return net.minecraftforge.fml.loading.LoadingModList.get().getModFileById(id); }
    public int size() { return ForgeRuntime.containers().size(); }
    public void forEachModContainer(java.util.function.BiConsumer<String, ModContainer> c) { for (ModContainer m : ForgeRuntime.containers()) c.accept(m.getModId(), m); }
    public void forEachModFile(Consumer<ModFileInfo> c) { for (ModFileInfo f : ForgeRuntime.files()) c.accept(f); }
    public boolean isLoading() { return false; }
}
