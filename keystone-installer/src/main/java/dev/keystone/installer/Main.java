package dev.keystone.installer;

import java.awt.GraphicsEnvironment;
import java.io.File;

/** Entry point: GUI by default, CLI with --cli (or when there is no display). */
public final class Main {
    private Main() {}

    /** @param args command line */
    public static void main(String[] args) throws Exception {
        boolean cli = args.length > 0 || GraphicsEnvironment.isHeadless();
        if (!cli) { InstallerGui.open(); return; }
        Installer.Target target = Installer.Target.OFFICIAL;
        File dir = null;
        String mc = null;
        boolean profile = true, ifMissing = false, example = false, pyExample = false;
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--cli": break;
                case "--official": target = Installer.Target.OFFICIAL; break;
                case "--prism": target = Installer.Target.PRISM; break;
                case "--prism-zip": target = Installer.Target.PRISM_ZIP; break;
                case "--dir": dir = new File(args[++i]); break;
                case "--minecraft": case "--mc": mc = args[++i]; break;
                case "--server": target = Installer.Target.SERVER; break;
                case "--if-missing": ifMissing = true; break;
                case "--no-profile": profile = false; break;
                case "--example": example = true; break;
                case "--python-example": pyExample = true; break;
                case "--help": case "-h": help(); return;
                default: System.err.println("Unknown option " + args[i]); help(); System.exit(2);
            }
        }
        Installer in = new Installer(System.out);
        in.includeExample = example;
        in.includePythonExample = pyExample;
        if (mc != null) {
            try { in.select(mc); } catch (IllegalArgumentException e) { System.err.println(e.getMessage()); System.exit(2); }
        }
        System.out.println("Keystone installer " + in.version + " for Minecraft " + in.minecraft + " (Java " + in.java() + ")");
        try {
            switch (target) {
                case OFFICIAL: in.installOfficial(dir != null ? dir : Installer.defaultMinecraftDir(), profile); break;
                case PRISM: in.installPrism(dir != null ? dir : Installer.defaultPrismDir()); break;
                case SERVER: in.installServer(dir != null ? dir : new File("."), ifMissing); break;
                default: in.exportPrismZip(dir != null ? dir : new File("Keystone-" + in.minecraft + "-prism.zip"));
            }
        } catch (java.io.IOException e) {
            System.err.println("Install failed: " + e.getMessage());
            System.exit(1);
        }
    }

    private static String supported() {
        try { return String.join(", ", new Installer(System.out).supported); } catch (java.io.IOException e) { return "?"; }
    }

    private static void help() {
        System.out.println("Usage: java -jar keystone-installer.jar [--cli] [--official | --prism | --prism-zip | --server] [--minecraft VERSION] [--dir PATH] [--no-profile] [--example] [--python-example]\n"
                + "  --minecraft  Minecraft version: " + supported() + " (default: the first)\n"
                + "  --official   install into the Minecraft Launcher (default); --dir = .minecraft folder (default " + Installer.defaultMinecraftDir() + ")\n"
                + "  --prism      create a Prism Launcher instance; --dir = Prism data folder (default " + Installer.defaultPrismDir() + ")\n"
                + "  --prism-zip  write an importable Prism instance zip; --dir = zip file\n"
                + "  --server     set up a dedicated server (downloads it from Mojang); --dir = server folder (default .)\n"
                + "  --no-profile don't add a profile to launcher_profiles.json\n"
                + "  --example    also install the example mods Glow Berries and Starloom\n"
                + "  --python-example  also install the Python example mods Python Berries and Starloom (Python) (downloads GraalPy, ~200 MB, on first start)\n"
                + "Without options (and with a display) the installer window opens.");
    }
}
