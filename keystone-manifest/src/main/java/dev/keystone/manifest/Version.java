package dev.keystone.manifest;

import java.util.ArrayList;
import java.util.List;

/**
 * A dotted numeric version such as {@code 1.21.1}, {@code 26.1} or {@code 2.0.0-beta.1}.
 * Missing trailing parts count as zero, and a pre-release suffix sorts before the release.
 */
public final class Version implements Comparable<Version> {
    private final int[] parts;
    private final String pre;
    private final String text;

    private Version(int[] parts, String pre, String text) { this.parts = parts; this.pre = pre; this.text = text; }

    /**
     * @param text version text
     * @return the parsed version
     * @throws IllegalArgumentException if it is not a dotted numeric version
     */
    public static Version parse(String text) {
        if (text == null || text.isEmpty()) throw new IllegalArgumentException("empty version");
        String main = text, pre = null;
        int plus = main.indexOf('+');
        if (plus >= 0) main = main.substring(0, plus);
        int dash = main.indexOf('-');
        if (dash >= 0) { pre = main.substring(dash + 1); main = main.substring(0, dash); }
        String[] bits = main.split("\\.", -1);
        List<Integer> nums = new ArrayList<Integer>();
        for (String b : bits) {
            if (b.isEmpty() || !b.chars().allMatch(Character::isDigit)) throw new IllegalArgumentException("not a version: " + text);
            nums.add(Integer.parseInt(b));
        }
        int[] p = new int[nums.size()];
        for (int i = 0; i < p.length; i++) p[i] = nums.get(i);
        return new Version(p, pre, text);
    }

    @Override public int compareTo(Version o) {
        int n = Math.max(parts.length, o.parts.length);
        for (int i = 0; i < n; i++) {
            int a = i < parts.length ? parts[i] : 0, b = i < o.parts.length ? o.parts[i] : 0;
            if (a != b) return Integer.compare(a, b);
        }
        if (pre == null) return o.pre == null ? 0 : 1;
        if (o.pre == null) return -1;
        return pre.compareTo(o.pre);
    }
    @Override public boolean equals(Object o) { return o instanceof Version && compareTo((Version) o) == 0; }
    @Override public int hashCode() { int h = 0; for (int i = parts.length - 1; i >= 0; i--) if (parts[i] != 0 || h != 0) h = h * 31 + parts[i]; return h; }
    @Override public String toString() { return text; }
}
