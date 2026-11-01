package dev.keystone.compat.fabric;

import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.ModMetadata;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.nio.file.*;
import java.util.*;

/** A mod as Fabric sees it: a converted Fabric mod, a Keystone mod, or one of the built-in ids (minecraft, fabric-api...). */
final class Container implements ModContainer {
    final Meta meta; final File jar; final dev.keystone.loader.compat.ConvertedMod converted;
    private List<Path> roots;

    Container(Meta meta, File jar, dev.keystone.loader.compat.ConvertedMod converted) { this.meta = meta; this.jar = jar; this.converted = converted; }

    @Override public ModMetadata getMetadata() { return meta; }

    @Override public synchronized List<Path> getRootPaths() {
        if (roots != null) return roots;
        if (jar == null) return roots = Collections.singletonList(Paths.get(".").toAbsolutePath());
        try {
            URI uri = URI.create("jar:" + jar.toURI());
            FileSystem fs;
            try { fs = FileSystems.newFileSystem(uri, Collections.<String, Object>emptyMap()); }
            catch (FileSystemAlreadyExistsException e) { fs = FileSystems.getFileSystem(uri); }
            return roots = Collections.singletonList(fs.getPath("/"));
        } catch (IOException e) { throw new java.io.UncheckedIOException(e); }
    }

    @Override public String toString() { return meta.getId() + " " + meta.getVersion(); }
}
