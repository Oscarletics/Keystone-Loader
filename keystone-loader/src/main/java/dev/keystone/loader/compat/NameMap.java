package dev.keystone.loader.compat;

import dev.keystone.loader.remap.ProguardMappings;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Translates the names other loaders use for Minecraft at runtime into Mojang's names, which Keystone runs with.
 * <ul>
 *   <li><b>Fabric (intermediary)</b>: {@code net/minecraft/class_1234}, {@code method_1234}, {@code field_1234}</li>
 *   <li><b>Forge 1.20.1 (SRG)</b>: Mojang class names, members {@code m_1234_} and {@code f_1234_}</li>
 * </ul>
 * Both schemes give every member one globally unique name (overrides share it), so a plain name table is enough:
 * no class hierarchy is needed, and strings (refmaps, reflection) can be rewritten token by token.
 */
public final class NameMap {
    /** Matches every token either scheme produces. */
    static final Pattern TOKEN = Pattern.compile("net[/.]minecraft[/.]class_\\d+(?:\\$class_\\d+)*|\\b(?:method|field|comp)_\\d+\\b|\\b[mf]_\\d+_\\b");
    final Map<String, String> classes = new HashMap<String, String>(); // internal name -> internal name
    final Map<String, String> members = new HashMap<String, String>(); // method_1/field_1/m_1_/f_1_ -> named
    final Map<String, String> methodDescs = new HashMap<String, String>(); // method_1 -> Mojang-named descriptor (intermediary only)
    /** "intermediary", "srg" or "mojang" (identity). */
    public final String namespace;

    private NameMap(String ns) { namespace = ns; }

    /** @return a map that changes nothing (NeoForge and 26.x mods already use Mojang names) */
    public static NameMap identity() { return new NameMap("mojang"); }

    /**
     * @param tinyV2Jar Fabric's {@code intermediary-<mc>-v2.jar}
     * @param mojang Mojang's mappings for the same version
     * @return intermediary to Mojang
     * @throws IOException on read failure
     */
    public static NameMap intermediary(File tinyV2Jar, ProguardMappings mojang) throws IOException {
        NameMap n = new NameMap("intermediary");
        try (ZipFile z = new ZipFile(tinyV2Jar)) {
            ZipEntry e = z.getEntry("mappings/mappings.tiny");
            if (e == null) throw new IOException("no mappings/mappings.tiny in " + tinyV2Jar);
            try (BufferedReader r = new BufferedReader(new InputStreamReader(z.getInputStream(e), StandardCharsets.UTF_8))) {
                String line = r.readLine(), owner = null;
                if (line == null || !line.startsWith("tiny\t2\t0\tofficial\tintermediary")) throw new IOException("unexpected tiny header: " + line);
                while ((line = r.readLine()) != null) {
                    String[] p = line.split("\t");
                    if (line.startsWith("c\t")) {
                        owner = p[1];
                        String named = mojang.className(owner);
                        if (named != null) n.classes.put(p[2], named);
                    } else if (owner != null && p.length == 5 && (p[1].equals("m") || p[1].equals("f"))) {
                        String named = p[1].equals("m") ? mojang.methodName(owner, p[3], p[2]) : mojang.fieldName(owner, p[3], p[2]);
                        if (named != null) {
                            n.members.put(p[4], named);
                            if (p[1].equals("m")) n.methodDescs.put(p[4], mojangDesc(p[2], mojang));
                        }
                    }
                }
            }
        }
        return n;
    }

    /**
     * @param mcpConfigZip MCPConfig zip ({@code config/joined.tsrg}, tsrg2 obf to SRG)
     * @param mojang Mojang's mappings for the same version
     * @return SRG to Mojang (classes are already Mojang-named on Forge 1.17+)
     * @throws IOException on read failure
     */
    public static NameMap srg(File mcpConfigZip, ProguardMappings mojang) throws IOException {
        NameMap n = new NameMap("srg");
        try (ZipFile z = new ZipFile(mcpConfigZip)) {
            ZipEntry e = z.getEntry("config/joined.tsrg");
            if (e == null) throw new IOException("no config/joined.tsrg in " + mcpConfigZip);
            try (BufferedReader r = new BufferedReader(new InputStreamReader(z.getInputStream(e), StandardCharsets.UTF_8))) {
                String line = r.readLine(), owner = null;
                while ((line = r.readLine()) != null) {
                    if (line.startsWith("\t\t")) continue; // parameters
                    String[] p = line.trim().split(" ");
                    if (!line.startsWith("\t")) { owner = p[0]; continue; }
                    if (owner == null) continue;
                    String named = null;
                    if (p.length >= 3 && p[1].startsWith("(")) { if (p[2].startsWith("m_")) named = mojang.methodName(owner, p[0], p[1]); }
                    else if (p.length >= 2 && p[1].startsWith("f_")) named = mojang.fieldNameAnyDesc(owner, p[0]);
                    if (named != null) n.members.put(p[p[1].startsWith("(") ? 2 : 1], named);
                }
            }
        }
        return n;
    }

    private static String mojangDesc(String officialDesc, ProguardMappings mojang) {
        Matcher m = Pattern.compile("L([^;]+);").matcher(officialDesc);
        StringBuffer b = new StringBuffer();
        while (m.find()) { String c = mojang.className(m.group(1)); m.appendReplacement(b, Matcher.quoteReplacement("L" + (c != null ? c : m.group(1)) + ";")); }
        m.appendTail(b);
        return b.toString();
    }

    /**
     * A bare Mixin target selector ({@code method_1234}) names one method exactly, but its Mojang name can be overloaded
     * (e.g. {@code blitToScreen(II)} and {@code blitToScreen(IIZ)}); the descriptor is added so Mixin picks the right one.
     * @param sel selector @return Mojang selector
     */
    public String mapSelector(String sel) {
        String d = methodDescs.get(sel);
        return d != null ? mapMember(sel) + d : mapString(sel);
    }

    /** @param sel bare intermediary selector @return selector with its (Mojang-named) descriptor appended, still unmapped */
    public String selectorWithDesc(String sel) { String d = methodDescs.get(sel); return d != null ? sel + d : sel; }

    /** @return number of names known */ public int size() { return classes.size() + members.size(); }

    /**
     * @param internal internal class name
     * @return Mojang name, or the input
     */
    public String mapClass(String internal) {
        String r = classes.get(internal);
        if (r != null) return r;
        int d = internal.indexOf('$');
        if (d > 0 && internal.startsWith("net/minecraft/class_")) { // inner classes are listed with their full name; this is a fallback
            String outer = classes.get(internal.substring(0, d));
            if (outer != null) return outer + internal.substring(d);
        }
        return internal;
    }

    /** @param name member name @return Mojang name, or the input */
    public String mapMember(String name) { String r = members.get(name); return r != null ? r : name; }

    /**
     * Rewrites every token in a string: refmaps, reflection names, descriptors, dotted or slashed class names.
     * @param s text
     * @return text with Mojang names
     */
    public String mapString(String s) {
        if (namespace.equals("mojang") || s == null) return s;
        Matcher m = TOKEN.matcher(s);
        if (!m.find()) return s;
        StringBuffer b = new StringBuffer();
        do {
            String t = m.group();
            String r;
            if (t.startsWith("net")) { boolean dot = t.charAt(3) == '.'; r = mapClass(t.replace('.', '/')); if (dot) r = r.replace('/', '.'); }
            else r = mapMember(t);
            m.appendReplacement(b, Matcher.quoteReplacement(r));
        } while (m.find());
        m.appendTail(b);
        return b.toString();
    }

    /** @param s text @return true if it still contains a foreign token (an unmappable name) */
    public boolean hasForeignToken(String s) { return !namespace.equals("mojang") && TOKEN.matcher(s).find(); }
}
