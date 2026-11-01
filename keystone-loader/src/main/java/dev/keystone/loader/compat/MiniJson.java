package dev.keystone.loader.compat;

import java.util.*;

/** A small JSON reader (objects to LinkedHashMap, arrays to ArrayList) for fabric.mod.json and refmaps; runs before the game's Gson is available. */
public final class MiniJson {
    private final String s; private int i;
    private MiniJson(String s) { this.s = s; }

    /** @param text JSON (comments allowed) @return Map, List, String, Number, Boolean or null */
    public static Object parse(String text) {
        MiniJson p = new MiniJson(text);
        p.ws();
        Object v = p.value();
        return v;
    }

    private void ws() {
        while (i < s.length()) {
            char c = s.charAt(i);
            if (Character.isWhitespace(c)) i++;
            else if (c == '/' && i + 1 < s.length() && s.charAt(i + 1) == '/') { while (i < s.length() && s.charAt(i) != '\n') i++; }
            else if (c == '/' && i + 1 < s.length() && s.charAt(i + 1) == '*') { int e = s.indexOf("*/", i + 2); i = e < 0 ? s.length() : e + 2; }
            else break;
        }
    }

    private Object value() {
        if (i >= s.length()) throw new IllegalArgumentException("unexpected end of JSON");
        char c = s.charAt(i);
        if (c == '{') {
            i++; Map<String, Object> m = new LinkedHashMap<String, Object>(); ws();
            if (s.charAt(i) == '}') { i++; return m; }
            while (true) {
                ws(); String k = str(); ws(); expect(':'); ws(); m.put(k, value()); ws();
                if (s.charAt(i) == ',') { i++; ws(); if (s.charAt(i) == '}') { i++; return m; } continue; }
                expect('}'); return m;
            }
        }
        if (c == '[') {
            i++; List<Object> l = new ArrayList<Object>(); ws();
            if (s.charAt(i) == ']') { i++; return l; }
            while (true) {
                ws(); l.add(value()); ws();
                if (s.charAt(i) == ',') { i++; ws(); if (s.charAt(i) == ']') { i++; return l; } continue; }
                expect(']'); return l;
            }
        }
        if (c == '"') return str();
        if (s.startsWith("true", i)) { i += 4; return Boolean.TRUE; }
        if (s.startsWith("false", i)) { i += 5; return Boolean.FALSE; }
        if (s.startsWith("null", i)) { i += 4; return null; }
        int st = i;
        while (i < s.length() && "+-0123456789.eE".indexOf(s.charAt(i)) >= 0) i++;
        if (st == i) throw new IllegalArgumentException("bad JSON at " + i);
        return Double.parseDouble(s.substring(st, i));
    }

    private void expect(char c) { if (s.charAt(i) != c) throw new IllegalArgumentException("expected '" + c + "' at " + i); i++; }

    private String str() {
        expect('"');
        StringBuilder b = new StringBuilder();
        while (true) {
            char c = s.charAt(i++);
            if (c == '"') return b.toString();
            if (c == '\\') {
                char e = s.charAt(i++);
                switch (e) {
                    case 'n': b.append('\n'); break; case 't': b.append('\t'); break; case 'r': b.append('\r'); break;
                    case 'b': b.append('\b'); break; case 'f': b.append('\f'); break;
                    case 'u': b.append((char) Integer.parseInt(s.substring(i, i + 4), 16)); i += 4; break;
                    default: b.append(e);
                }
            } else b.append(c);
        }
    }

    /** Writes a value back as JSON. */
    /** @param v value @return JSON text */
    public static String write(Object v) {
        StringBuilder b = new StringBuilder(); write(v, b); return b.toString();
    }

    @SuppressWarnings("unchecked")
    private static void write(Object v, StringBuilder b) {
        if (v == null) b.append("null");
        else if (v instanceof String) quote((String) v, b);
        else if (v instanceof Map) {
            b.append('{'); boolean f = true;
            for (Map.Entry<String, Object> e : ((Map<String, Object>) v).entrySet()) { if (!f) b.append(','); f = false; quote(e.getKey(), b); b.append(':'); write(e.getValue(), b); }
            b.append('}');
        } else if (v instanceof List) {
            b.append('['); boolean f = true;
            for (Object o : (List<Object>) v) { if (!f) b.append(','); f = false; write(o, b); }
            b.append(']');
        } else if (v instanceof Double && ((Double) v) == Math.rint((Double) v) && !Double.isInfinite((Double) v)) b.append(((Double) v).longValue());
        else b.append(v);
    }

    private static void quote(String s, StringBuilder b) {
        b.append('"');
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"': b.append("\\\""); break; case '\\': b.append("\\\\"); break; case '\n': b.append("\\n"); break;
                case '\r': b.append("\\r"); break; case '\t': b.append("\\t"); break;
                default: if (c < 0x20) b.append(String.format("\\u%04x", (int) c)); else b.append(c);
            }
        }
        b.append('"');
    }
}
