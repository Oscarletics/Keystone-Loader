package main

import (
	"fmt"
	"os"
	"path/filepath"
	"strings"
)

// cli mirrors the Java installer's command line. Returns the exit code.
func cli(args []string) int {
	attachConsole()
	env := SystemEnv()
	target, dir, mc := "official", "", ""
	profile, ifMissing, example, pyExample := true, false, false, false
	for i := 0; i < len(args); i++ {
		switch args[i] {
		case "--cli":
		case "--official", "--prism", "--prism-zip", "--server":
			target = args[i][2:]
		case "--dir":
			if i+1 >= len(args) {
				fmt.Fprintln(os.Stderr, "--dir needs a path")
				return 2
			}
			i++
			dir = args[i]
		case "--minecraft", "--mc":
			if i+1 >= len(args) {
				fmt.Fprintln(os.Stderr, args[i]+" needs a version")
				return 2
			}
			i++
			mc = args[i]
		case "--if-missing":
			ifMissing = true
		case "--no-profile":
			profile = false
		case "--example":
			example = true
		case "--python-example":
			pyExample = true
		case "--help", "-h", "/?":
			help(env)
			return 0
		default:
			fmt.Fprintln(os.Stderr, "Unknown option "+args[i])
			help(env)
			return 2
		}
	}
	in, err := NewInstaller(func(s string) { fmt.Println(s); logf("%s", s) })
	if err != nil {
		fmt.Fprintln(os.Stderr, err)
		return 1
	}
	in.IncludeExample = example
	in.IncludePythonExample = pyExample
	if mc != "" {
		if err := in.Select(mc); err != nil {
			fmt.Fprintln(os.Stderr, err)
			return 2
		}
	}
	fmt.Printf("Keystone installer %s for Minecraft %s (Java %d)\n", in.Version, in.Minecraft, in.Java())
	or := func(def string) string {
		if dir != "" {
			return dir
		}
		return def
	}
	switch target {
	case "official":
		err = in.InstallOfficial(or(DefaultMinecraftDir(env)), profile)
	case "prism":
		_, err = in.InstallPrism(or(DefaultPrismDir(env)))
	case "server":
		err = in.InstallServer(or("."), ifMissing)
	default:
		err = in.ExportPrismZip(or("Keystone-" + in.Minecraft + "-prism.zip"))
	}
	if err != nil {
		logf("install failed: %v", err)
		fmt.Fprintln(os.Stderr, "Install failed: "+err.Error())
		return 1
	}
	return 0
}

func help(env Env) {
	exe := filepath.Base(os.Args[0])
	fmt.Printf("Usage: %s [--official | --prism | --prism-zip | --server] [--minecraft VERSION] [--dir PATH] [--no-profile] [--example] [--python-example]\n"+
		"  --minecraft  Minecraft version: "+strings.Join(supported(), ", ")+" (default: the first)\n"+
		"  --official   install into the Minecraft Launcher (default); --dir = .minecraft folder (default %s)\n"+
		"  --prism      create a Prism Launcher instance; --dir = Prism data folder (default %s)\n"+
		"  --prism-zip  write an importable Prism instance zip; --dir = zip file\n"+
		"  --server     set up a dedicated server (downloads it from Mojang); --dir = server folder (default .)\n"+
		"  --no-profile don't add a profile to launcher_profiles.json\n"+
		"  --example    also install the example mods Glow Berries and Starloom\n"+
		"  --python-example  also install the Python example mods Python Berries and Starloom (Python) (downloads GraalPy, ~200 MB, on first start)\n"+
		"Without options the installer window opens. Log: %s\n", exe, DefaultMinecraftDir(env), DefaultPrismDir(env), logPath())
}

func supported() []string {
	in, err := NewInstaller(func(string) {})
	if err != nil {
		return nil
	}
	return in.Supported
}
