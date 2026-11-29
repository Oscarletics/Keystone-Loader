package net.neoforged.fml.jarcontents;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

/** One file inside a mod jar. */
public interface JarResource {
    InputStream open() throws IOException;
    default BufferedReader bufferedReader() throws IOException { return bufferedReader(StandardCharsets.UTF_8); }
    default BufferedReader bufferedReader(Charset cs) throws IOException { return new BufferedReader(new InputStreamReader(open(), cs)); }
    default byte[] readAllBytes() throws IOException { try (InputStream in = open()) { return in.readAllBytes(); } }
    JarResourceAttributes attributes() throws IOException;
    /** A copy that stays valid after the visit returns. */
    JarResource retain();
}
