package dev.keystone.loader.compat;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Command-line dry run of the converter, for mod authors and testing:
 * {@code java -cp keystone-loader.jar:<libs> dev.keystone.loader.compat.ConvertTool <mc> <client|server> <classpath> <adapter.jar> <mod.jar>...}
 * where classpath lists the Mojang-named game jar and its libraries. Prints the report; converted jars go to the cache.
 */
public final class ConvertTool {
    private ConvertTool() {}

    /** @param args see class doc @throws Exception on failure */
    public static void main(String[] args) throws Exception {
        if (args.length < 5) { System.err.println("usage: ConvertTool <mc> <client|server> <classpath> <adapter.jar> <mod.jar>..."); System.exit(2); }
        List<File> cp = new ArrayList<File>();
        for (String p : args[2].split(File.pathSeparator)) if (!p.isEmpty()) cp.add(new File(p));
        File adapter = new File(args[3]);
        cp.add(adapter);
        ModConverter c = CompatSupport.converter(args[0], args[1], cp, adapter);
        for (int i = 4; i < args.length; i++) {
            long t = System.currentTimeMillis();
            ConvertedMod m = c.convert(new File(args[i]));
            CompatSupport.record(m);
            System.out.println("[" + (System.currentTimeMillis() - t) + " ms] " + m.summary());
        }
        System.out.println();
        System.out.println(CompatSupport.report());
    }
}
