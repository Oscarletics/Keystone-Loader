package net.neoforged.fml.loading;

import java.util.*;
import net.neoforged.fml.loading.moddiscovery.*;
public class LoadingModList {
    private static final LoadingModList INSTANCE = new LoadingModList();
    public static LoadingModList get() { return INSTANCE; }
    public List<ModInfo> getMods() { List<ModInfo> r = new ArrayList<>(); for (ModFileInfo f : getModFiles()) r.add((ModInfo) f.getMods().get(0)); return r; }
    public List<ModFileInfo> getModFiles() { return dev.keystone.compat.neoforge.NeoForgeRuntime.files(); }
    public ModFileInfo getModFileById(String id) { for (ModFileInfo f : getModFiles()) if (f.moduleName().equals(id)) return f; return null; }
    public List<Object> getErrors() { return Collections.emptyList(); }
}
