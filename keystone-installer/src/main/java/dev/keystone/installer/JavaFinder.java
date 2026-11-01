package dev.keystone.installer;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;
import java.util.regex.*;

/** Finds installed Java runtimes by reading their {@code release} file (nothing is executed). */
final class JavaFinder {
    private JavaFinder() {}

    /** A Java installation. */
    static final class Found {
        final File home; final int major;
        Found(File home, int major) { this.home = home; this.major = major; }
    }

    static List<Found> find() {
        Set<File> roots = new LinkedHashSet<>();
        String jh = System.getenv("JAVA_HOME");
        if (jh != null) roots.add(new File(jh));
        String path = System.getenv("PATH");
        if (path != null) for (String p : path.split(File.pathSeparator)) {
            File bin = new File(p);
            if (new File(bin, "java").isFile() || new File(bin, "java.exe").isFile()) roots.add(canon(bin).getParentFile());
        }
        String home = System.getProperty("user.home");
        List<File> parents = new ArrayList<>(Arrays.asList(new File("/usr/lib/jvm"), new File("/opt"), new File("/Library/Java/JavaVirtualMachines"),
                new File(home, ".jdks"), new File(home, ".sdkman/candidates/java"), new File(home, ".local/share/PrismLauncher/java"), new File(home)));
        for (String env : new String[]{"ProgramFiles", "ProgramFiles(x86)", "LOCALAPPDATA"}) {
            String v = System.getenv(env);
            if (v == null) continue;
            for (String vendor : new String[]{"Java", "Eclipse Adoptium", "Microsoft", "Zulu", "Amazon Corretto", "BellSoft", "Programs\\Eclipse Adoptium"})
                parents.add(new File(v, vendor));
        }
        String appdata = System.getenv("APPDATA");
        if (appdata != null) parents.add(new File(appdata, "PrismLauncher\\java"));
        for (File p : parents) {
            File[] kids = p.listFiles(File::isDirectory);
            if (kids == null) continue;
            for (File k : kids) { roots.add(k); roots.add(new File(k, "Contents/Home")); }
        }
        List<Found> out = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (File r : roots) {
            int m = major(r);
            if (m > 0 && seen.add(canon(r).getPath())) out.add(new Found(r, m));
        }
        out.sort((a, b) -> b.major - a.major);
        return out;
    }

    static int major(File home) {
        File rel = new File(home, "release");
        if (!rel.isFile()) return -1;
        try {
            Matcher m = Pattern.compile("JAVA_VERSION=\"(\\d+)(?:\\.(\\d+))?").matcher(new String(Files.readAllBytes(rel.toPath()), StandardCharsets.UTF_8));
            if (!m.find()) return -1;
            int a = Integer.parseInt(m.group(1));
            return a == 1 && m.group(2) != null ? Integer.parseInt(m.group(2)) : a;
        } catch (IOException | NumberFormatException e) { return -1; }
    }

    private static File canon(File f) { try { return f.getCanonicalFile(); } catch (IOException e) { return f.getAbsoluteFile(); } }
}
