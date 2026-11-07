package net.neoforged.neoforge.common.util;

import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;

/** Order-independent matching of inputs to ingredient tests (shapeless recipes). */
public final class RecipeMatcher {
    private RecipeMatcher() {}

    /**
     * @return {@code r} with {@code r[i]} = index of the test matched by input {@code i}, using every input and
     *         every test exactly once; or {@code null} when no such assignment exists
     */
    public static <T> int[] findMatches(List<T> inputs, List<? extends Predicate<T>> tests) {
        int n = inputs.size();
        if (n != tests.size()) return null;
        boolean[][] ok = new boolean[n][n];
        for (int i = 0; i < n; i++) for (int j = 0; j < n; j++) ok[i][j] = tests.get(j).test(inputs.get(i));
        int[] testOwner = new int[n];
        Arrays.fill(testOwner, -1);
        for (int i = 0; i < n; i++) if (!augment(i, ok, testOwner, new boolean[n])) return null;
        int[] r = new int[n];
        for (int j = 0; j < n; j++) r[testOwner[j]] = j;
        return r;
    }

    /** Kuhn's augmenting-path step for bipartite matching. */
    private static boolean augment(int i, boolean[][] ok, int[] testOwner, boolean[] seen) {
        for (int j = 0; j < ok.length; j++) {
            if (!ok[i][j] || seen[j]) continue;
            seen[j] = true;
            if (testOwner[j] < 0 || augment(testOwner[j], ok, testOwner, seen)) { testOwner[j] = i; return true; }
        }
        return false;
    }
}
