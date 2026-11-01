package main

import (
	"os"
	"path/filepath"
	"regexp"
	"sort"
	"strconv"
	"strings"
)

// Env is the environment the default paths and Java detection look at (tests use a fake one).
type Env struct {
	Home   string
	Getenv func(string) string
	// ExeDir is the folder of the running installer (Prism portable installs are often next to it).
	ExeDir string
}

// SystemEnv is the real environment.
func SystemEnv() Env {
	home, _ := os.UserHomeDir()
	exe, _ := os.Executable()
	return Env{Home: home, Getenv: os.Getenv, ExeDir: filepath.Dir(exe)}
}

func (e Env) appData() string {
	if v := e.Getenv("APPDATA"); v != "" {
		return v
	}
	return filepath.Join(e.Home, "AppData", "Roaming")
}

// DefaultMinecraftDir is the default .minecraft folder for this OS.
func DefaultMinecraftDir(e Env) string {
	switch goos {
	case "windows":
		return filepath.Join(e.appData(), ".minecraft")
	case "darwin":
		return filepath.Join(e.Home, "Library", "Application Support", "minecraft")
	}
	return filepath.Join(e.Home, ".minecraft")
}

// PrismCandidates lists possible Prism Launcher data folders, most likely first.
func PrismCandidates(e Env) []string {
	switch goos {
	case "windows":
		c := []string{filepath.Join(e.appData(), "PrismLauncher")}
		// portable installs keep their data next to prismlauncher.exe (portable.txt marks them)
		if la := e.Getenv("LOCALAPPDATA"); la != "" {
			c = append(c, filepath.Join(la, "Programs", "PrismLauncher"))
		}
		c = append(c, filepath.Join(e.Home, "scoop", "persist", "prismlauncher"), filepath.Join(e.Home, "Desktop", "PrismLauncher"))
		if e.ExeDir != "" {
			c = append(c, filepath.Join(e.ExeDir, "PrismLauncher"), e.ExeDir)
		}
		return c
	case "darwin":
		return []string{filepath.Join(e.Home, "Library", "Application Support", "PrismLauncher")}
	}
	xdg := e.Getenv("XDG_DATA_HOME")
	if xdg == "" {
		xdg = filepath.Join(e.Home, ".local", "share")
	}
	return []string{filepath.Join(xdg, "PrismLauncher"), filepath.Join(e.Home, ".var", "app", "org.prismlauncher.PrismLauncher", "data", "PrismLauncher")}
}

// DefaultPrismDir is the first candidate with an instances folder, else the first candidate.
func DefaultPrismDir(e Env) string {
	c := PrismCandidates(e)
	for _, d := range c {
		if isDir(filepath.Join(d, "instances")) {
			return d
		}
	}
	return c[0]
}

// JavaFound is an installed Java runtime.
type JavaFound struct {
	Home  string
	Major int
}

var javaVerRe = regexp.MustCompile(`JAVA_VERSION="(\d+)(?:\.(\d+))?`)

// javaMajor reads <home>/release (nothing is executed).
func javaMajor(home string) int {
	b, err := os.ReadFile(filepath.Join(home, "release"))
	if err != nil {
		return -1
	}
	m := javaVerRe.FindStringSubmatch(string(b))
	if m == nil {
		return -1
	}
	a, _ := strconv.Atoi(m[1])
	if a == 1 && m[2] != "" {
		a, _ = strconv.Atoi(m[2])
	}
	return a
}

// FindJava lists Java installations, newest first.
func FindJava(e Env) []JavaFound {
	var roots []string
	if jh := e.Getenv("JAVA_HOME"); jh != "" {
		roots = append(roots, jh)
	}
	for _, p := range filepath.SplitList(e.Getenv("PATH")) {
		if isFile(filepath.Join(p, "java")) || isFile(filepath.Join(p, "java.exe")) {
			if r, err := filepath.EvalSymlinks(p); err == nil {
				p = r
			}
			roots = append(roots, filepath.Dir(p))
		}
	}
	parents := []string{"/usr/lib/jvm", "/opt", "/Library/Java/JavaVirtualMachines", filepath.Join(e.Home, ".jdks"),
		filepath.Join(e.Home, ".sdkman", "candidates", "java"), filepath.Join(e.Home, ".local", "share", "PrismLauncher", "java"), e.Home}
	for _, env := range []string{"ProgramFiles", "ProgramFiles(x86)", "LOCALAPPDATA"} {
		if v := e.Getenv(env); v != "" {
			for _, vendor := range []string{"Java", "Eclipse Adoptium", "Microsoft", "Zulu", "Amazon Corretto", "BellSoft", `Programs\Eclipse Adoptium`} {
				parents = append(parents, filepath.Join(v, vendor))
			}
		}
	}
	if goos == "windows" {
		parents = append(parents, filepath.Join(e.appData(), "PrismLauncher", "java"), filepath.Join(e.appData(), ".minecraft", "runtime"))
	}
	for _, p := range parents {
		es, _ := os.ReadDir(p)
		for _, k := range es {
			if k.IsDir() {
				roots = append(roots, filepath.Join(p, k.Name()), filepath.Join(p, k.Name(), "Contents", "Home"))
			}
		}
	}
	seen := map[string]bool{}
	var out []JavaFound
	for _, r := range roots {
		m := javaMajor(r)
		key := strings.ToLower(filepath.Clean(r))
		if m > 0 && !seen[key] {
			seen[key] = true
			out = append(out, JavaFound{r, m})
		}
	}
	sort.SliceStable(out, func(i, j int) bool { return out[i].Major > out[j].Major })
	return out
}
