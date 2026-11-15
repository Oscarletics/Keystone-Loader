package org.apache.maven.artifact.versioning;

/** Thrown for a malformed version range (same name as Maven's, which mods catch). Keystone's own implementation. */
public class InvalidVersionSpecificationException extends Exception {
    public InvalidVersionSpecificationException(String message) { super(message); }
}
