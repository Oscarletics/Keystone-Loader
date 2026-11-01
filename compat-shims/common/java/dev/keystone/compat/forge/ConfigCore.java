package dev.keystone.compat.forge;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Storage behind the Forge {@code ForgeConfigSpec} and NeoForge {@code ModConfigSpec} shims: typed entries with
 * defaults, ranges and comments, saved as a small TOML file in {@code config/}. Invalid or missing values fall back to
 * the default and the file is rewritten.
 */
public final class ConfigCore {
    /** One value. */
    public static final class Entry {
        public final List<String> path; public final Object def; public final String comment; public final Predicate<Object> valid;
        public final Object min, max;
        volatile Object value; Spec spec;
        public Entry(List<String> path, Object def, String comment, Predicate<Object> valid, Object min, Object max) {
            this.path = path; this.def = def; this.comment = comment; this.valid = valid; this.min = min; this.max = max; this.value = def;
        }
        public Object get() { return value; }
        public void set(Object v) { value = v; }
        public void save() { if (spec != null) spec.save(); }
        public String key() { return String.join(".", path); }
    }

    /** A whole config file. */
    public static final class Spec {
        public final List<Entry> entries = new ArrayList<>();
        private Path file;
        public boolean loaded() { return file != null; }
        public Entry add(Entry e) { e.spec = this; entries.add(e); return e; }

        /** Reads (creating or fixing) the file. */
        public synchronized void load(Path f) {
            file = f;
            Map<String, String> raw = new LinkedHashMap<>();
            boolean dirty = !Files.exists(f);
            if (!dirty) {
                try {
                    String section = "";
                    for (String line : Files.readAllLines(f, StandardCharsets.UTF_8)) {
                        String l = stripComment(line).trim();
                        if (l.isEmpty()) continue;
                        if (l.startsWith("[")) { section = l.replaceAll("^\\[+|\\]+$", "").trim(); continue; }
                        int eq = l.indexOf('=');
                        if (eq < 0) continue;
                        String k = unquote(l.substring(0, eq).trim());
                        raw.put(section.isEmpty() ? k : section + "." + k, l.substring(eq + 1).trim());
                    }
                } catch (IOException e) { dirty = true; }
            }
            for (Entry e : entries) {
                String r = raw.get(e.key());
                Object v = r == null ? null : coerce(parse(r), e.def);
                if (v == null || !ok(e, v)) { v = e.def; dirty = true; }
                e.value = v;
            }
            if (dirty) save();
        }

        public synchronized void save() {
            if (file == null) return;
            StringBuilder b = new StringBuilder();
            String section = null;
            for (Entry e : entries) {
                String sec = String.join(".", e.path.subList(0, e.path.size() - 1));
                if (!sec.equals(section)) { if (!sec.isEmpty()) b.append(b.length() == 0 ? "" : "\n").append('[').append(sec).append("]\n"); section = sec; }
                if (e.comment != null && !e.comment.isEmpty()) for (String c : e.comment.split("\n")) b.append("#").append(c.isEmpty() ? "" : " " + c).append('\n');
                if (e.min != null) b.append("# Range: ").append(e.min).append(" ~ ").append(e.max).append('\n');
                if (e.def instanceof Enum) { b.append("# Allowed:"); for (Object c : ((Enum<?>) e.def).getDeclaringClass().getEnumConstants()) b.append(' ').append(c); b.append('\n'); }
                b.append(e.path.get(e.path.size() - 1)).append(" = ").append(write(e.value)).append('\n');
            }
            try { Files.createDirectories(file.getParent()); Files.write(file, b.toString().getBytes(StandardCharsets.UTF_8)); }
            catch (IOException x) { dev.keystone.loader.KeystoneLoader.logError("Could not write config " + file + ": " + x); }
        }
    }

    private static boolean ok(Entry e, Object v) {
        try {
            if (e.min != null && v instanceof Comparable && (cmp(v, e.min) < 0 || cmp(v, e.max) > 0)) return false;
            return e.valid == null || e.valid.test(v);
        } catch (RuntimeException x) { return false; }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static int cmp(Object a, Object b) { return ((Comparable) a).compareTo(b); }

    private static String stripComment(String l) {
        boolean q = false;
        for (int i = 0; i < l.length(); i++) { char c = l.charAt(i); if (c == '"') q = !q; else if (c == '#' && !q) return l.substring(0, i); }
        return l;
    }

    private static String unquote(String s) { return s.length() >= 2 && s.startsWith("\"") && s.endsWith("\"") ? s.substring(1, s.length() - 1).replace("\\\"", "\"").replace("\\\\", "\\") : s; }

    private static Object parse(String s) {
        if (s.startsWith("[")) {
            List<Object> l = new ArrayList<>();
            String in = s.substring(1, s.lastIndexOf(']') < 0 ? s.length() : s.lastIndexOf(']')).trim();
            StringBuilder cur = new StringBuilder(); boolean q = false;
            for (char c : in.toCharArray()) {
                if (c == '"') q = !q;
                if (c == ',' && !q) { if (cur.toString().trim().length() > 0) l.add(parse(cur.toString().trim())); cur.setLength(0); } else cur.append(c);
            }
            if (cur.toString().trim().length() > 0) l.add(parse(cur.toString().trim()));
            return l;
        }
        if (s.startsWith("\"")) return unquote(s);
        if (s.equals("true") || s.equals("false")) return Boolean.valueOf(s);
        try { return s.contains(".") || s.contains("e") || s.contains("E") ? (Object) Double.valueOf(s) : (Object) Long.valueOf(s); } catch (NumberFormatException e) { return s; }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Object coerce(Object v, Object def) {
        if (def instanceof Boolean) return v instanceof Boolean ? v : null;
        if (def instanceof Integer) return v instanceof Number && ((Number) v).longValue() == ((Number) v).intValue() ? ((Number) v).intValue() : null;
        if (def instanceof Long) return v instanceof Number ? ((Number) v).longValue() : null;
        if (def instanceof Double) return v instanceof Number ? ((Number) v).doubleValue() : null;
        if (def instanceof Enum) { try { return Enum.valueOf(((Enum) def).getDeclaringClass(), String.valueOf(v)); } catch (IllegalArgumentException e) { return null; } }
        if (def instanceof List) return v instanceof List ? v : null;
        if (def instanceof String) return v instanceof String ? v : null;
        return v;
    }

    private static String write(Object v) {
        if (v instanceof String || v instanceof Enum) return "\"" + String.valueOf(v).replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
        if (v instanceof List) { StringBuilder b = new StringBuilder("["); for (Object o : (List<?>) v) b.append(b.length() == 1 ? "" : ", ").append(write(o)); return b.append(']').toString(); }
        return String.valueOf(v);
    }
}
