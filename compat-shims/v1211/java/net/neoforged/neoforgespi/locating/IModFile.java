package net.neoforged.neoforgespi.locating;

import java.nio.file.Path;
import net.neoforged.neoforgespi.language.IModFileInfo;

/** A mod's jar (Keystone: the converted jar, read through a zip file system). */
public interface IModFile {
    /** The path of an entry inside the jar (it may not exist, as in NeoForge). */
    Path findResource(String... pathName);
    Path getFilePath();
    IModFileInfo getModFileInfo();
    /** 26.x: the jar's files (opened once and kept). */
//26x     default net.neoforged.fml.jarcontents.JarContents getContents() { return dev.keystone.compat.neoforge.PathJarContents.cached(getFilePath()); }
    default String getFileName() { return getFilePath().getFileName().toString(); }
    default java.util.List<net.neoforged.neoforgespi.language.IModInfo> getModInfos() { return getModFileInfo().getMods(); }
}
