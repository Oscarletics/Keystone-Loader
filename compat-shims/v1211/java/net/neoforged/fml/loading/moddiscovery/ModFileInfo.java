package net.neoforged.fml.loading.moddiscovery;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import net.neoforged.neoforgespi.language.*;
import net.neoforged.neoforgespi.locating.IModFile;
public class ModFileInfo implements IModFileInfo {
    private final List<IModInfo> mods;
    private final IModFile file;
    public ModFileInfo(ModInfo mod) { this(mod, null); }
    public ModFileInfo(ModInfo mod, java.io.File jar) { mods = Collections.<IModInfo>singletonList(mod); mod.owner = this; file = jar == null ? null : new JarFile(jar.toPath()); }
    public List<IModInfo> getMods() { return mods; }
    public IModFile getFile() { return file; }

    private final class JarFile implements IModFile {
        private final Path jar; private FileSystem fs;
        JarFile(Path jar) { this.jar = jar; }
        public synchronized Path findResource(String... path) {
            try {
                if (fs == null) fs = FileSystems.newFileSystem(jar, (ClassLoader) null);
            } catch (IOException e) { throw new java.io.UncheckedIOException("Could not open " + jar, e); }
            return fs.getPath("/" + String.join("/", path));
        }
        public Path getFilePath() { return jar; }
        public IModFileInfo getModFileInfo() { return ModFileInfo.this; }
    }
}
