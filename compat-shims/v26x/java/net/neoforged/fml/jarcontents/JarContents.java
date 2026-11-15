package net.neoforged.fml.jarcontents;

import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.Optional;
import java.util.jar.Manifest;

/** The files of a mod jar (Keystone: a zip or a folder, read-only). */
public interface JarContents extends Closeable {
    static JarContents ofPath(Path p) throws IOException { return dev.keystone.compat.neoforge.PathJarContents.of(p); }
    static JarContents ofPaths(Collection<Path> paths) throws IOException {
        if (paths.size() != 1) throw new UnsupportedOperationException("Keystone supports single-path JarContents only");
        return ofPath(paths.iterator().next());
    }
    static JarContents empty(Path p) { return dev.keystone.compat.neoforge.PathJarContents.empty(p); }
    Optional<String> getChecksum();
    Path getPrimaryPath();
    Collection<Path> getContentRoots();
    JarResource get(String relativePath);
    Optional<URI> findFile(String relativePath);
    InputStream openFile(String relativePath) throws IOException;
    default byte[] readFile(String relativePath) throws IOException {
        try (InputStream in = openFile(relativePath)) { if (in == null) throw new java.nio.file.NoSuchFileException(relativePath); return in.readAllBytes(); }
    }
    boolean containsFile(String relativePath);
    Manifest getManifest();
    default void visitContent(JarResourceVisitor v) { visitContent("", v); }
    void visitContent(String startingFolder, JarResourceVisitor v);
}
