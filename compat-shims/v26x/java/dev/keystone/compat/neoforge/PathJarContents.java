package dev.keystone.compat.neoforge;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URI;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.jar.Manifest;
import java.util.stream.Stream;
import net.neoforged.fml.jarcontents.JarContents;
import net.neoforged.fml.jarcontents.JarResource;
import net.neoforged.fml.jarcontents.JarResourceAttributes;
import net.neoforged.fml.jarcontents.JarResourceVisitor;

/** NeoForge's JarContents over a zip (through a zip file system) or a folder. */
public final class PathJarContents implements JarContents {
    private final Path primary;
    private final Path root; // null: empty
    private final FileSystem zip;

    private PathJarContents(Path primary, Path root, FileSystem zip) { this.primary = primary; this.root = root; this.zip = zip; }

    public static PathJarContents of(Path p) throws IOException {
        if (Files.isDirectory(p)) return new PathJarContents(p, p, null);
        FileSystem fs = FileSystems.newFileSystem(p, (ClassLoader) null);
        return new PathJarContents(p, fs.getPath("/"), fs);
    }
    private static final java.util.Map<Path, PathJarContents> CACHE = new java.util.concurrent.ConcurrentHashMap<>();
    /** One shared, never-closed instance per mod jar (IModFile.getContents). */
    public static PathJarContents cached(Path p) {
        return CACHE.computeIfAbsent(p, k -> { try { return of(k); } catch (IOException e) { throw new UncheckedIOException("Could not open " + k, e); } });
    }
    public static PathJarContents empty(Path p) { return new PathJarContents(p, null, null); }

    private Path resolve(String rel) {
        if (root == null) return null;
        String r = rel.replace('\\', '/');
        while (r.startsWith("/")) r = r.substring(1);
        if (r.contains("..")) return null;
        return r.isEmpty() ? root : root.resolve(r);
    }

    @Override public Optional<String> getChecksum() { return Optional.empty(); }
    @Override public Path getPrimaryPath() { return primary; }
    @Override public Collection<Path> getContentRoots() { return root == null ? List.of() : List.of(root); }
    @Override public JarResource get(String rel) { Path p = resolve(rel); return p != null && Files.isRegularFile(p) ? new Res(p) : null; }
    @Override public Optional<URI> findFile(String rel) { Path p = resolve(rel); return p != null && Files.isRegularFile(p) ? Optional.of(p.toUri()) : Optional.empty(); }
    @Override public InputStream openFile(String rel) throws IOException { Path p = resolve(rel); return p != null && Files.isRegularFile(p) ? Files.newInputStream(p) : null; }
    @Override public boolean containsFile(String rel) { Path p = resolve(rel); return p != null && Files.isRegularFile(p); }
    @Override public Manifest getManifest() {
        Path p = resolve("META-INF/MANIFEST.MF");
        if (p == null || !Files.isRegularFile(p)) return new Manifest();
        try (InputStream in = Files.newInputStream(p)) { return new Manifest(in); } catch (IOException e) { throw new UncheckedIOException(e); }
    }
    @Override public void visitContent(String start, JarResourceVisitor v) {
        Path base = resolve(start);
        if (base == null || !Files.isDirectory(base)) return;
        try (Stream<Path> s = Files.walk(base)) {
            s.filter(Files::isRegularFile).forEach(p -> v.visit(root.relativize(p).toString().replace('\\', '/'), new Res(p)));
        } catch (IOException e) { throw new UncheckedIOException(e); }
    }
    @Override public void close() throws IOException { if (zip != null) zip.close(); }

    private record Res(Path p) implements JarResource {
        @Override public InputStream open() throws IOException { return Files.newInputStream(p); }
        @Override public JarResourceAttributes attributes() throws IOException {
            BasicFileAttributes a = Files.readAttributes(p, BasicFileAttributes.class);
            return new JarResourceAttributes(a.lastModifiedTime(), a.size());
        }
        @Override public JarResource retain() { return this; }
    }
}
