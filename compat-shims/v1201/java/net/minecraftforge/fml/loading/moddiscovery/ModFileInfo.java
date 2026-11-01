package net.minecraftforge.fml.loading.moddiscovery;

import java.util.*;
import net.minecraftforge.forgespi.language.*;
public class ModFileInfo implements IModFileInfo {
    private final List<IModInfo> mods;
    public ModFileInfo(ModInfo mod) { mods = Collections.<IModInfo>singletonList(mod); mod.owner = this; }
    public List<IModInfo> getMods() { return mods; }
    public String getFile() { return moduleName(); }
}
