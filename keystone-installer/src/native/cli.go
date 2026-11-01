package main

import (
	"fmt"
	"os"
	"path/filepath"
)

// cli mirrors the Java installer's command line. Returns the exit code.
func cli(args []string) int {
	attachConsole()
	env := SystemEnv()
	target, dir := "official", ""
	profile, ifMissing, example := true, false, false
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
		case "--if-missing":
			ifMissing = true
		case "--no-profile":
			profile = false
		case "--example":
			example = true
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
	fmt.Printf("Keystone installer %s (Minecraft %s)\n", in.Version, in.Minecraft)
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
	fmt.Printf("Usage: %s [--official | --prism | --prism-zip | --server] [--dir PATH] [--no-profile] [--example]\n"+
		"  --official   install into the Minecraft Launcher (default); --dir = .minecraft folder (default %s)\n"+
		"  --prism      create a Prism Launcher instance; --dir = Prism data folder (default %s)\n"+
		"  --prism-zip  write an importable Prism instance zip; --dir = zip file\n"+
		"  --server     set up a dedicated server (downloads it from Mojang); --dir = server folder (default .)\n"+
		"  --no-profile don't add a profile to launcher_profiles.json\n"+
		"  --example    also install the Glow Berries example mod\n"+
		"Without options the installer window opens. Log: %s\n", exe, DefaultMinecraftDir(env), DefaultPrismDir(env), logPath())
}
