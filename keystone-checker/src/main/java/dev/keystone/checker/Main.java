package dev.keystone.checker;

import dev.keystone.manifest.Problem;
import java.io.File;
import java.util.List;

/**
 * Command line: {@code keystone-check <mod.jar>...}. Exit code 0 = OK (warnings allowed),
 * 1 = errors found, 2 = usage or I/O error.
 */
public final class Main {
    private Main() {}

    /**
     * @param args jar paths
     */
    public static void main(String[] args) { System.exit(run(args)); }

    /**
     * @param args jar paths
     * @return exit code
     */
    public static int run(String[] args) {
        if (args.length == 0) { System.err.println("usage: keystone-check <mod.jar>..."); return 2; }
        int code = 0;
        for (String a : args) {
            try {
                List<Problem> ps = JarChecker.check(new File(a));
                int errors = 0;
                for (Problem p : ps) { if (p.severity() == Problem.Severity.ERROR) errors++; System.out.println(a + ": " + p); }
                System.out.println(a + ": " + (errors == 0 ? "OK" : errors + " error(s)") + ", " + (ps.size() - errors) + " warning(s)");
                if (errors > 0) code = Math.max(code, 1);
            } catch (Exception e) {
                System.err.println(a + ": cannot read: " + e.getMessage());
                code = 2;
            }
        }
        return code;
    }
}
