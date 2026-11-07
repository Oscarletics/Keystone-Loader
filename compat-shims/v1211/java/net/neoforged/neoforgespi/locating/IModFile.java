package net.neoforged.neoforgespi.locating;

import java.nio.file.Path;
import net.neoforged.neoforgespi.language.IModFileInfo;

/** A mod's jar (Keystone: the converted jar, read through a zip file system). */
public interface IModFile {
    /** The path of an entry inside the jar (it may not exist, as in NeoForge). */
    Path findResource(String... pathName);
    Path getFilePath();
    IModFileInfo getModFileInfo();
}
