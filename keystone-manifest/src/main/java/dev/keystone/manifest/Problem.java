package dev.keystone.manifest;

/** A validation finding, with a JSON path and a message written for players and developers. */
public final class Problem {
    /** Severity. */
    public enum Severity {
        /** The mod cannot load. */
        ERROR,
        /** The mod loads, but something is off. */
        WARNING
    }
    private final Severity severity; private final String path; private final String message;
    /**
     * @param severity severity
     * @param path JSON path such as {@code depends.otherlib}
     * @param message human-readable message
     */
    public Problem(Severity severity, String path, String message) { this.severity = severity; this.path = path; this.message = message; }
    /** @return severity */ public Severity severity() { return severity; }
    /** @return JSON path */ public String path() { return path; }
    /** @return message */ public String message() { return message; }
    @Override public String toString() { return severity + " " + path + ": " + message; }
}
