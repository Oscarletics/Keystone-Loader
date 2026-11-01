package dev.keystone.loader.remap;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;

/**
 * Mojang's official mappings (ProGuard text format), read in the obfuscated-to-named direction.
 * Member keys use obfuscated names and descriptors: {@code name + desc} for methods, {@code name + ':' + desc} for fields.
 */
public final class ProguardMappings {
    final Map<String, String> classes = new HashMap<String, String>();
    final Map<String, Map<String, String>> methods = new HashMap<String, Map<String, String>>();
    final Map<String, Map<String, String>> fields = new HashMap<String, Map<String, String>>();

    private ProguardMappings() {}

    /**
     * @param file client_mappings.txt or server_mappings.txt
     * @return parsed mappings
     * @throws IOException on read failure
     */
    public static ProguardMappings read(File file) throws IOException {
        ProguardMappings m = new ProguardMappings();
        Map<String, String> namedToObf = new HashMap<String, String>();
        List<String[]> members = new ArrayList<String[]>(); // obfOwner, line
        try (BufferedReader r = new BufferedReader(new InputStreamReader(Files.newInputStream(file.toPath()), StandardCharsets.UTF_8))) {
            String line, owner = null;
            while ((line = r.readLine()) != null) {
                if (line.isEmpty() || line.trim().startsWith("#")) continue;
                if (!Character.isWhitespace(line.charAt(0))) {
                    int arrow = line.indexOf(" -> ");
                    String named = line.substring(0, arrow).replace('.', '/');
                    owner = line.substring(arrow + 4, line.length() - 1).replace('.', '/');
                    m.classes.put(owner, named);
                    namedToObf.put(named, owner);
                } else if (owner != null) {
                    members.add(new String[]{owner, line.trim()});
                }
            }
        }
        for (String[] e : members) {
            String l = e[1];
            int arrow = l.indexOf(" -> ");
            String obf = l.substring(arrow + 4), left = l.substring(0, arrow);
            int sp = left.indexOf(' ');
            String type = left.substring(0, sp), rest = left.substring(sp + 1);
            int colon = type.lastIndexOf(':');
            if (colon >= 0) type = type.substring(colon + 1); // line numbers "1:5:void"
            int paren = rest.indexOf('(');
            if (paren < 0) {
                put(m.fields, e[0], obf + ":" + desc(type, namedToObf), rest);
            } else {
                String name = rest.substring(0, paren);
                if (name.startsWith("<")) continue;
                String args = rest.substring(paren + 1, rest.indexOf(')'));
                StringBuilder d = new StringBuilder("(");
                if (!args.isEmpty()) for (String a : args.split(",")) d.append(desc(a, namedToObf));
                d.append(')').append(desc(type, namedToObf));
                put(m.methods, e[0], obf + d, name);
            }
        }
        return m;
    }

    private static void put(Map<String, Map<String, String>> map, String owner, String key, String value) {
        Map<String, String> x = map.get(owner);
        if (x == null) map.put(owner, x = new HashMap<String, String>());
        x.put(key, value);
    }

    /** Java source type to an obfuscated descriptor. */
    private static String desc(String type, Map<String, String> namedToObf) {
        StringBuilder dims = new StringBuilder();
        while (type.endsWith("[]")) { dims.append('['); type = type.substring(0, type.length() - 2); }
        String d;
        switch (type) {
            case "void": d = "V"; break; case "boolean": d = "Z"; break; case "byte": d = "B"; break;
            case "char": d = "C"; break; case "short": d = "S"; break; case "int": d = "I"; break;
            case "long": d = "J"; break; case "float": d = "F"; break; case "double": d = "D"; break;
            default:
                String internal = type.replace('.', '/');
                String obf = namedToObf.get(internal);
                d = "L" + (obf != null ? obf : internal) + ";";
        }
        return dims + d;
    }

    /** @param obf obfuscated class @return Mojang name or null */
    public String className(String obf) { return classes.get(obf); }
    /** @param owner obf owner @param name obf name @param desc obf descriptor @return Mojang name or null */
    public String methodName(String owner, String name, String desc) { Map<String, String> m = methods.get(owner); return m == null ? null : m.get(name + desc); }
    /** @param owner obf owner @param name obf name @param desc obf descriptor @return Mojang name or null */
    public String fieldName(String owner, String name, String desc) { Map<String, String> m = fields.get(owner); return m == null ? null : m.get(name + ":" + desc); }
    /** @param owner obf owner @param name obf field name (field names are unique per class) @return Mojang name or null */
    public String fieldNameAnyDesc(String owner, String name) {
        Map<String, String> m = fields.get(owner);
        if (m != null) for (Map.Entry<String, String> e : m.entrySet()) if (e.getKey().startsWith(name + ":")) return e.getValue();
        return null;
    }

    /** @return number of mapped classes */
    public int classCount() { return classes.size(); }
}
