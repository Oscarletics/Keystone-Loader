package dev.keystone.manifest;

import java.util.ArrayList;
import java.util.List;

/**
 * A version predicate. Syntax: {@code *}, an exact version ({@code 1.21.1}), or space-separated
 * comparators that must all match ({@code >=1.20.1 <1.21}). Alternatives are joined with
 * {@code ||}.
 */
public final class VersionRange {
    private static final class Cmp {
        final String op; final Version v;
        Cmp(String op, Version v) { this.op = op; this.v = v; }
        boolean test(Version x) {
            int c = x.compareTo(v);
            switch (op) {
                case ">=": return c >= 0;
                case ">": return c > 0;
                case "<=": return c <= 0;
                case "<": return c < 0;
                default: return c == 0;
            }
        }
    }
    private final List<List<Cmp>> alternatives;
    private final String text;
    private VersionRange(List<List<Cmp>> alts, String text) { this.alternatives = alts; this.text = text; }

    /**
     * @param text range text
     * @return the range
     * @throws IllegalArgumentException on bad syntax
     */
    public static VersionRange parse(String text) {
        if (text == null || text.trim().isEmpty()) throw new IllegalArgumentException("empty version range");
        List<List<Cmp>> alts = new ArrayList<List<Cmp>>();
        for (String alt : text.split("\\|\\|")) {
            List<Cmp> all = new ArrayList<Cmp>();
            String t = alt.trim();
            if (t.isEmpty()) throw new IllegalArgumentException("empty alternative in: " + text);
            if (!t.equals("*")) {
                for (String tok : t.split("\\s+")) {
                    String op = tok.startsWith(">=") || tok.startsWith("<=") ? tok.substring(0, 2)
                            : tok.startsWith(">") || tok.startsWith("<") || tok.startsWith("=") ? tok.substring(0, 1) : "=";
                    String v = tok.startsWith(op) ? tok.substring(op.length()) : tok;
                    all.add(new Cmp(op, Version.parse(v)));
                }
            }
            alts.add(all);
        }
        return new VersionRange(alts, text.trim());
    }

    /**
     * @param v version
     * @return whether it is in range
     */
    public boolean contains(Version v) {
        for (List<Cmp> alt : alternatives) {
            boolean ok = true;
            for (Cmp c : alt) if (!c.test(v)) { ok = false; break; }
            if (ok) return true;
        }
        return false;
    }

    /**
     * @param v version text
     * @return whether it is in range
     */
    public boolean contains(String v) { return contains(Version.parse(v)); }
    @Override public String toString() { return text; }
}
