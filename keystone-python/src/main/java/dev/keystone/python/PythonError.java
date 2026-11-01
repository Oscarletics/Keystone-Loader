package dev.keystone.python;

import java.io.PrintStream;
import java.io.PrintWriter;

/** A Python exception from a mod; prints the Python traceback instead of Java frames. */
public final class PythonError extends RuntimeException {
    private static final long serialVersionUID = 1L;
    private final String modId, traceback;

    /** @param modId mod @param summary last traceback line, e.g. {@code NameError: ... (at mymod/main.py:3)} @param traceback full traceback */
    public PythonError(String modId, String summary, String traceback) {
        super(summary, null, false, false);
        this.modId = modId; this.traceback = traceback;
    }
    /** @return mod id */ public String modId() { return modId; }
    /** @return the formatted Python traceback */ public String traceback() { return traceback; }
    @Override public String toString() { return "PythonError in mod " + modId + ": " + getMessage(); }
    @Override public void printStackTrace(PrintWriter w) { w.println(this); w.print("Python traceback (mod " + modId + "):\n" + traceback); w.flush(); }
    @Override public void printStackTrace(PrintStream s) { PrintWriter w = new PrintWriter(s); printStackTrace(w); }
}
