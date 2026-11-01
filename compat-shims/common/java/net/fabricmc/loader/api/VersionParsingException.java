package net.fabricmc.loader.api;

/** Bad version string. */
public class VersionParsingException extends Exception {
    private static final long serialVersionUID = 1L;
    public VersionParsingException() {}
    public VersionParsingException(String s) { super(s); }
    public VersionParsingException(Throwable t) { super(t); }
    public VersionParsingException(String s, Throwable t) { super(s, t); }
}
