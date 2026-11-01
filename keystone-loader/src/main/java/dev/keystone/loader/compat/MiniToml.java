package dev.keystone.loader.compat;

import java.util.*;

/**
 * Just enough TOML for {@code mods.toml} / {@code neoforge.mods.toml}: tables, arrays of tables, strings (basic, literal,
 * multi-line), numbers, booleans and inline arrays of strings. Returns nested maps; arrays of tables become lists of maps.
 */
final class MiniToml {
    private MiniToml() {}

    @SuppressWarnings("unchecked")
    static Map<String, Object> parse(String text) {
        Map<String, Object> root = new LinkedHashMap<String, Object>();
        Map<String, Object> cur = root;
        String[] lines = text.replace("\r", "").split("\n");
        for (int n = 0; n < lines.length; n++) {
            String line = stripComment(lines[n]).trim();
            if (line.isEmpty()) continue;
            if (line.startsWith("[[")) {
                String path = line.substring(2, line.indexOf("]]")).trim();
                Map<String, Object> parent = table(root, path, true);
                String last = lastKey(path);
                List<Object> list = (List<Object>) parent.get(last);
                if (list == null) parent.put(last, list = new ArrayList<Object>());
                list.add(cur = new LinkedHashMap<String, Object>());
                continue;
            }
            if (line.startsWith("[")) { cur = table(root, line.substring(1, line.indexOf(']')).trim(), false); continue; }
            int eq = line.indexOf('=');
            if (eq < 0) continue;
            String key = unquote(line.substring(0, eq).trim());
            String v = line.substring(eq + 1).trim();
            String q = v.startsWith("\"\"\"") ? "\"\"\"" : v.startsWith("'''") ? "'''" : null;
            if (q != null) {
                StringBuilder b = new StringBuilder(v.substring(3));
                while (b.indexOf(q) < 0 && n + 1 < lines.length) b.append('\n').append(lines[++n]);
                int end = b.indexOf(q);
                cur.put(key, end < 0 ? b.toString() : b.substring(0, end));
                continue;
            }
            if (v.startsWith("[") && !v.contains("]")) { // multi-line inline array
                StringBuilder b = new StringBuilder(v);
                while (b.indexOf("]") < 0 && n + 1 < lines.length) b.append(stripComment(lines[++n]));
                v = b.toString();
            }
            cur.put(key, value(v));
        }
        return root;
    }

    private static Object value(String v) {
        if (v.startsWith("\"") || v.startsWith("'")) return unquote(v);
        if (v.startsWith("[")) {
            List<Object> l = new ArrayList<Object>();
            for (String p : v.substring(1, v.lastIndexOf(']')).split(",")) if (!p.trim().isEmpty()) l.add(value(p.trim()));
            return l;
        }
        if (v.startsWith("{")) return v; // inline tables are kept as text
        if (v.equals("true") || v.equals("false")) return Boolean.valueOf(v);
        return v;
    }

    private static String unquote(String v) {
        if (v.length() >= 2 && (v.charAt(0) == '"' || v.charAt(0) == '\'')) {
            char q = v.charAt(0);
            int end = v.indexOf(q, 1);
            return v.substring(1, end < 0 ? v.length() : end).replace("\\\"", "\"");
        }
        return v;
    }

    private static String stripComment(String l) {
        boolean inS = false; char q = 0;
        for (int i = 0; i < l.length(); i++) {
            char c = l.charAt(i);
            if (inS) { if (c == q) inS = false; }
            else if (c == '"' || c == '\'') { inS = true; q = c; }
            else if (c == '#') return l.substring(0, i);
        }
        return l;
    }

    private static String lastKey(String path) { String[] p = path.split("\\."); return unquote(p[p.length - 1].trim()); }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> table(Map<String, Object> root, String path, boolean parentOnly) {
        String[] parts = path.split("\\.");
        Map<String, Object> m = root;
        for (int i = 0; i < parts.length - (parentOnly ? 1 : 0); i++) {
            String k = unquote(parts[i].trim());
            Object o = m.get(k);
            if (o instanceof List) { List<Object> l = (List<Object>) o; o = l.get(l.size() - 1); }
            if (!(o instanceof Map)) { o = new LinkedHashMap<String, Object>(); m.put(k, o); }
            m = (Map<String, Object>) o;
        }
        return m;
    }
}
