package dev.keystone.loader.compat;

import java.util.ArrayList;
import java.util.List;

/** Version-range checks in Fabric's (semver-like) and Forge's (Maven) syntax, just for "is this the right Minecraft". */
final class CompatVersions {
    private CompatVersions() {}

    /** Fabric and NeoForge compatibility on the 26 year-line, in release order. 26.5 and other unlisted releases stay refused. */
    private static final String[] COMPAT_26 = {"26.1", "26.1.1", "26.1.2", "26.2", "26.3", "26.4", "26.4.1"};

    /** @return the supported 26.x versions, for player-facing messages */
    static String supported26Line() {
        return "26.1, 26.1.1, 26.1.2, 26.2, 26.3, 26.4 and 26.4.1";
    }

    /**
     * Fabric and NeoForge compatibility on the 26 year-line covers every version Keystone itself runs.
     * A mod whose declared range excludes the running version is still refused by {@link #matches}.
     */
    static boolean compatLayerSupported(String loader, String mc) {
        if (!"fabric".equals(loader) && !"neoforge".equals(loader)) return true;
        if (!mc.startsWith("26.")) return true;
        for (String v : COMPAT_26) if (v.equals(mc)) return true;
        return false;
    }

    static boolean matches(String loader, String range, String version) {
        range = range.trim();
        if (range.isEmpty() || range.equals("*")) return true;
        if (range.startsWith("[") || range.startsWith("(")) return maven(range, version);
        for (String alt : range.split("\\|\\|")) if (fabricAll(alt.trim(), version)) return true;
        return false;
    }

    private static boolean fabricAll(String alt, String v) {
        for (String c : alt.split("\\s+")) if (!c.isEmpty() && !fabricOne(c, v)) return false;
        return true;
    }

    private static boolean fabricOne(String c, String v) {
        if (c.equals("*")) return true;
        if (c.startsWith(">=")) return cmp(v, c.substring(2)) >= 0;
        if (c.startsWith("<=")) return cmp(v, c.substring(2)) <= 0;
        if (c.startsWith(">")) return cmp(v, c.substring(1)) > 0;
        if (c.startsWith("<")) return cmp(v, c.substring(1)) < 0;
        if (c.startsWith("=")) return cmp(v, c.substring(1)) == 0;
        if (c.startsWith("~")) { String b = c.substring(1); int[] p = nums(b); return cmp(v, b) >= 0 && cmp(v, p[0] + "." + (p.length > 1 ? p[1] + 1 : 0)) < 0; }
        if (c.startsWith("^")) { String b = c.substring(1); int[] p = nums(b); return cmp(v, b) >= 0 && cmp(v, (p[0] + 1) + ".0") < 0; }
        if (c.contains("x") || c.contains("X") || c.endsWith(".*")) {
            String prefix = c.replaceAll("[.](x|X|\\*).*$", "");
            return v.equals(prefix) || v.startsWith(prefix + ".");
        }
        return cmp(v, c) == 0;
    }

    private static boolean maven(String range, String v) {
        for (String part : splitMaven(range)) {
            part = part.trim();
            boolean lo = part.startsWith("["), hi = part.endsWith("]");
            String inner = part.substring(1, part.length() - 1);
            int comma = inner.indexOf(',');
            if (comma < 0) { if (cmp(v, inner.trim()) == 0) return true; continue; }
            String a = inner.substring(0, comma).trim(), b = inner.substring(comma + 1).trim();
            boolean ok = true;
            if (!a.isEmpty()) ok = lo ? cmp(v, a) >= 0 : cmp(v, a) > 0;
            if (ok && !b.isEmpty()) ok = hi ? cmp(v, b) <= 0 : cmp(v, b) < 0;
            if (ok) return true;
        }
        return false;
    }

    private static List<String> splitMaven(String r) {
        List<String> out = new ArrayList<String>();
        int depth = 0, st = 0;
        for (int i = 0; i < r.length(); i++) {
            char ch = r.charAt(i);
            if (ch == '[' || ch == '(') { if (depth++ == 0) st = i; }
            else if (ch == ']' || ch == ')') { if (--depth == 0) out.add(r.substring(st, i + 1)); }
        }
        return out;
    }

    private static int[] nums(String v) {
        String[] p = v.split("[-+]")[0].split("\\.");
        int[] r = new int[p.length];
        for (int i = 0; i < p.length; i++) try { r[i] = Integer.parseInt(p[i].replaceAll("\\D.*", "")); } catch (NumberFormatException e) { r[i] = 0; }
        return r;
    }

    /** Numeric compare; pre-release suffixes ("-beta") sort before the release. */
    static int cmp(String a, String b) {
        int[] x = nums(a), y = nums(b);
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            int p = i < x.length ? x[i] : 0, q = i < y.length ? y[i] : 0;
            if (p != q) return Integer.compare(p, q);
        }
        boolean pa = a.contains("-") && !a.startsWith("-"), pb = b.contains("-") && !b.startsWith("-");
        return pa == pb ? 0 : pa ? -1 : 1;
    }
}
