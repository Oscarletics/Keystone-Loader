package dev.keystone.api;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * A namespaced identifier such as {@code glowberries:glow_pie}. Equivalent to Minecraft's
 * resource location, but version independent.
 */
public final class Identifier implements Comparable<Identifier> {
    private static final Pattern NAMESPACE = Pattern.compile("[a-z0-9_.-]+");
    private static final Pattern PATH = Pattern.compile("[a-z0-9_./-]+");
    /** Namespace used for vanilla content. */
    public static final String MINECRAFT = "minecraft";

    private final String namespace;
    private final String path;

    private Identifier(String namespace, String path) {
        if (!NAMESPACE.matcher(namespace).matches()) throw new IllegalArgumentException("Invalid namespace: " + namespace);
        if (!PATH.matcher(path).matches()) throw new IllegalArgumentException("Invalid path: " + path);
        this.namespace = namespace;
        this.path = path;
    }

    /**
     * Creates an identifier from its two parts.
     * @param namespace the namespace, normally a mod id
     * @param path the path within the namespace
     * @return the identifier
     * @throws IllegalArgumentException if either part contains illegal characters
     */
    public static Identifier of(String namespace, String path) { return new Identifier(namespace, path); }

    /**
     * Parses {@code namespace:path}; a bare path uses the {@code minecraft} namespace.
     * @param text the text to parse
     * @return the identifier
     */
    public static Identifier parse(String text) {
        int i = Objects.requireNonNull(text, "text").indexOf(':');
        return i < 0 ? new Identifier(MINECRAFT, text) : new Identifier(text.substring(0, i), text.substring(i + 1));
    }

    /**
     * @return the namespace
     */
    public String namespace() { return namespace; }
    /**
     * @return the path
     */
    public String path() { return path; }

    @Override public boolean equals(Object o) {
        return o instanceof Identifier && ((Identifier) o).namespace.equals(namespace) && ((Identifier) o).path.equals(path);
    }
    @Override public int hashCode() { return 31 * namespace.hashCode() + path.hashCode(); }
    @Override public String toString() { return namespace + ":" + path; }
    @Override public int compareTo(Identifier o) { return toString().compareTo(o.toString()); }
}
