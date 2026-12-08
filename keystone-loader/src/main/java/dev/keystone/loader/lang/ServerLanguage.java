package dev.keystone.loader.lang;

import dev.keystone.loader.KeystoneLoader;
import dev.keystone.loader.discovery.ModDiscovery;

import java.io.File;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Enumeration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * A dedicated server never loads resource packs, so its console prints the translation keys of modded names
 * ("Summoned new entity.starloom.star_mite"). This reads the English language files that the Keystone mods ship
 * ({@code assets/<modid>/lang/en_us.json}); a mixin on the game's language table asks {@link #lookup} when the game
 * itself has no translation. It only runs on a dedicated server; clients load languages through their resource manager.
 */
public final class ServerLanguage {
    private ServerLanguage() {}

    private static final Pattern LANG_FILE = Pattern.compile("assets/[^/]+/lang/en_us\\.json");
    private static final Map<String, String> TRANSLATIONS = new ConcurrentHashMap<String, String>();
    private static boolean done;

    /** Called by the adapter mixins when the game's language table has no entry for {@code key}. */
    public static String lookup(String key) { return TRANSLATIONS.get(key); }

    /** Call once the dedicated server is up. Any failure is logged and ignored: names stay keys, nothing breaks. */
    public static synchronized void install(boolean dedicatedServer) {
        if (done || !dedicatedServer) return;
        done = true;
        try {
            for (ModDiscovery.Candidate c : KeystoneLoader.mods()) readJar(c.jar(), TRANSLATIONS);
            KeystoneLoader.log("Server language: " + TRANSLATIONS.size() + " mod translation(s) available for the console");
        } catch (Throwable t) {
            KeystoneLoader.log("Server language: could not read mod translations (" + t + ")");
        }
    }

    private static void readJar(File jar, Map<String, String> out) {
        if (jar == null || !jar.isFile()) return;
        try (ZipFile z = new ZipFile(jar)) {
            Enumeration<? extends ZipEntry> e = z.entries();
            while (e.hasMoreElements()) {
                ZipEntry ze = e.nextElement();
                if (!LANG_FILE.matcher(ze.getName()).matches()) continue;
                try (InputStream in = z.getInputStream(ze)) {
                    java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
                    byte[] buf = new byte[8192];
                    int r;
                    while ((r = in.read(buf)) > 0) bos.write(buf, 0, r);
                    parseFlatJson(new String(bos.toByteArray(), StandardCharsets.UTF_8), out);
                }
            }
        } catch (Exception ignored) { }
    }

    /** Reads a flat JSON object of string to string (a language file); nested values are skipped. */
    static void parseFlatJson(String text, Map<String, String> out) {
        int i = 0, n = text.length();
        while (i < n && text.charAt(i) != '{') i++;
        i++;
        while (i < n) {
            while (i < n && (Character.isWhitespace(text.charAt(i)) || text.charAt(i) == ',')) i++;
            if (i >= n || text.charAt(i) == '}') return;
            if (text.charAt(i) != '"') return;
            StringBuilder key = new StringBuilder();
            i = readString(text, i, key);
            while (i < n && Character.isWhitespace(text.charAt(i))) i++;
            if (i >= n || text.charAt(i) != ':') return;
            i++;
            while (i < n && Character.isWhitespace(text.charAt(i))) i++;
            if (i < n && text.charAt(i) == '"') {
                StringBuilder val = new StringBuilder();
                i = readString(text, i, val);
                out.put(key.toString(), val.toString());
            } else {
                // skip a non-string value
                int depth = 0;
                while (i < n) {
                    char c = text.charAt(i);
                    if (c == '{' || c == '[') depth++;
                    else if (c == '}' || c == ']') { if (depth == 0) break; depth--; }
                    else if (c == ',' && depth == 0) break;
                    i++;
                }
            }
        }
    }

    private static int readString(String t, int i, StringBuilder out) {
        i++; // opening quote
        while (i < t.length()) {
            char c = t.charAt(i++);
            if (c == '"') return i;
            if (c == '\\' && i < t.length()) {
                char e = t.charAt(i++);
                switch (e) {
                    case 'n': out.append('\n'); break;
                    case 't': out.append('\t'); break;
                    case 'r': out.append('\r'); break;
                    case 'u':
                        if (i + 4 <= t.length()) { out.append((char) Integer.parseInt(t.substring(i, i + 4), 16)); i += 4; }
                        break;
                    default: out.append(e);
                }
            } else out.append(c);
        }
        return i;
    }
}
