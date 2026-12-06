package dev.keystone.loader.data;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** A tiny JSON writer for generated data (the loader has no JSON library). */
final class Json {
    private Json() {}

    /** Raw JSON spliced in as-is. */
    static final class Raw { final String json; Raw(String json) { this.json = json; } }

    static Map<String, Object> obj(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        for (int i = 0; i < kv.length; i += 2) if (kv[i + 1] != null) m.put((String) kv[i], kv[i + 1]);
        return m;
    }
    static List<Object> arr(Object... v) { return new ArrayList<Object>(Arrays.asList(v)); }

    static String write(Object o) { StringBuilder sb = new StringBuilder(); write(sb, o, 0); return sb.append('\n').toString(); }

    @SuppressWarnings("unchecked")
    private static void write(StringBuilder sb, Object o, int ind) {
        if (o == null) sb.append("null");
        else if (o instanceof Raw) sb.append(((Raw) o).json.trim());
        else if (o instanceof String) quote(sb, (String) o);
        else if (o instanceof Float || o instanceof Double) {
            double d = ((Number) o).doubleValue();
            sb.append(d == Math.rint(d) && !Double.isInfinite(d) ? String.valueOf((long) d) + ".0" : String.valueOf(o));
        }
        else if (o instanceof Number || o instanceof Boolean) sb.append(o);
        else if (o instanceof Map) {
            Map<String, Object> m = (Map<String, Object>) o;
            if (m.isEmpty()) { sb.append("{}"); return; }
            sb.append("{\n"); int i = 0;
            for (Map.Entry<String, Object> e : m.entrySet()) {
                pad(sb, ind + 1); quote(sb, e.getKey()); sb.append(": "); write(sb, e.getValue(), ind + 1);
                if (++i < m.size()) sb.append(','); sb.append('\n');
            }
            pad(sb, ind); sb.append('}');
        } else if (o instanceof List) {
            List<Object> l = (List<Object>) o;
            if (l.isEmpty()) { sb.append("[]"); return; }
            sb.append("[\n");
            for (int i = 0; i < l.size(); i++) { pad(sb, ind + 1); write(sb, l.get(i), ind + 1); if (i + 1 < l.size()) sb.append(','); sb.append('\n'); }
            pad(sb, ind); sb.append(']');
        } else throw new IllegalArgumentException("not JSON: " + o.getClass());
    }

    private static void pad(StringBuilder sb, int n) { for (int i = 0; i < n; i++) sb.append("  "); }

    static void quote(StringBuilder sb, String s) {
        sb.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default: if (c < 0x20) sb.append(String.format("\\u%04x", (int) c)); else sb.append(c);
            }
        }
        sb.append('"');
    }
}
