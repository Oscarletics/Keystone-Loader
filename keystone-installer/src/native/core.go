// Package main is the native Keystone installer (Windows GUI + CLI on any OS). The install logic is a line-by-line
// port of the Java installer (dev.keystone.installer.Installer); install_test.go checks both write the same files.
package main

import (
	"archive/zip"
	"bytes"
	"crypto/sha1"
	"embed"
	"encoding/hex"
	"errors"
	"fmt"
	"io"
	"io/fs"
	"net/http"
	"os"
	"path"
	"path/filepath"
	"regexp"
	"sort"
	"strconv"
	"strings"
	"time"
)

// assets/keystone-install is copied from the Java installer's resources by Gradle (task nativeInstaller).
//
//go:embed all:assets/keystone-install
var assets embed.FS

// Installer installs Keystone into the official launcher, Prism or a server folder.
type Installer struct {
	Version, Minecraft string
	Libraries          []string
	Supported          []string
	// JavaFor maps a Minecraft version to the Java major version it needs.
	JavaFor              map[string]int
	IncludeExample       bool
	IncludePythonExample bool
	Log                  func(string)
	// MojangManifest is the version manifest URL (tests point it at a local server).
	MojangManifest string
	now            func() time.Time
}

// NewInstaller reads the embedded index.properties.
func NewInstaller(log func(string)) (*Installer, error) {
	b, err := res("index.properties")
	if err != nil {
		return nil, err
	}
	p := map[string]string{}
	for _, l := range strings.Split(string(b), "\n") {
		if k, v, ok := strings.Cut(strings.TrimRight(l, "\r"), "="); ok && !strings.HasPrefix(k, "#") {
			p[strings.TrimSpace(k)] = strings.TrimSpace(v)
		}
	}
	in := &Installer{Version: p["version"], Minecraft: p["minecraft"], Libraries: strings.Split(p["libraries"], ","), Log: log,
		MojangManifest: "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json", now: time.Now}
	in.Supported = []string{in.Minecraft}
	in.JavaFor = map[string]int{}
	for k, v := range p {
		if mc, ok := strings.CutPrefix(k, "java."); ok {
			if n, err := strconv.Atoi(v); err == nil {
				in.JavaFor[mc] = n
			}
		}
	}
	if s := p["supported"]; s != "" {
		in.Supported = strings.Split(s, ",")
	}
	return in, nil
}

func res(name string) ([]byte, error) {
	b, err := assets.ReadFile("assets/keystone-install/" + name)
	if err != nil {
		return nil, fmt.Errorf("installer resource missing: %s", name)
	}
	return b, nil
}

var coordRe = regexp.MustCompile(`^(.+?)-(\d+\.[\w.\-+]*)\.jar$`)

func coords(file, fallback string) [3]string {
	if m := coordRe.FindStringSubmatch(file); m != nil {
		return [3]string{"dev.keystone.local", m[1], m[2]}
	}
	return [3]string{"dev.keystone.local", strings.ReplaceAll(file, ".jar", ""), fallback}
}

func q(s string) string {
	return `"` + strings.ReplaceAll(strings.ReplaceAll(s, `\`, `\\`), `"`, `\"`) + `"`
}

// Select chooses the Minecraft version to install for (one of Supported).
func (in *Installer) Select(mc string) error {
	for _, s := range in.Supported {
		if s == mc {
			in.Minecraft = mc
			return nil
		}
	}
	return fmt.Errorf("Keystone %s supports Minecraft %s, not %s", in.Version, strings.Join(in.Supported, ", "), mc)
}

// Java is the Java major version the selected Minecraft version needs.
func (in *Installer) Java() int {
	if n, ok := in.JavaFor[in.Minecraft]; ok {
		return n
	}
	return 25
}

// jvmArgs: Java 25 (Minecraft 26.x) needs the native-access flags; Java 17/21 would refuse to start with them.
func (in *Installer) jvmArgs() string {
	a := "-Dkeystone.gameVersion=" + in.Minecraft
	if in.Java() >= 25 {
		a += " --enable-native-access=ALL-UNNAMED --sun-misc-unsafe-memory-access=allow"
	}
	return a
}

// VersionID is the official-launcher version id, e.g. keystone-0.1.0-26.3.
func (in *Installer) VersionID() string { return "keystone-" + in.Version + "-" + in.Minecraft }

func isDir(p string) bool  { st, err := os.Stat(p); return err == nil && st.IsDir() }
func isFile(p string) bool { st, err := os.Stat(p); return err == nil && st.Mode().IsRegular() }

func (in *Installer) timestamp() string {
	// same as Java's yyyy-MM-dd'T'HH:mm:ss.SSSXXX
	s := in.now().Format("2006-01-02T15:04:05.000-07:00")
	return strings.Replace(s, "+00:00", "Z", 1)
}

// InstallOfficial writes the version JSON + libraries into the .minecraft folder and optionally a profile.
func (in *Installer) InstallOfficial(mcDir string, profile bool) error {
	if !isDir(mcDir) {
		return fmt.Errorf("%s does not exist. Start the Minecraft Launcher once, or choose the right folder.", mcDir)
	}
	var libs []string
	for _, f := range in.Libraries {
		c := coords(f, in.Version)
		out := filepath.Join(mcDir, "libraries", filepath.FromSlash(strings.ReplaceAll(c[0], ".", "/")), c[1], c[2], c[1]+"-"+c[2]+".jar")
		if err := copyRes("libraries/"+f, out); err != nil {
			return err
		}
		libs = append(libs, `    {"name": `+q(c[0]+":"+c[1]+":"+c[2])+"}")
	}
	var jvm []string
	for _, a := range strings.Split(in.jvmArgs(), " ") {
		jvm = append(jvm, q(a))
	}
	now := in.timestamp()
	json := "{\n  \"id\": " + q(in.VersionID()) + ",\n  \"inheritsFrom\": " + q(in.Minecraft) + ",\n  \"type\": \"release\",\n" +
		"  \"time\": " + q(now) + ",\n  \"releaseTime\": " + q(now) + ",\n" +
		"  \"mainClass\": \"dev.keystone.loader.launch.KeystoneLauncher\",\n" +
		"  \"arguments\": {\"game\": [], \"jvm\": [" + strings.Join(jvm, ", ") + "]},\n  \"libraries\": [\n" + strings.Join(libs, ",\n") + "\n  ]\n}\n"
	vdir := filepath.Join(mcDir, "versions", in.VersionID())
	os.MkdirAll(vdir, 0o755)
	vf := filepath.Join(vdir, in.VersionID()+".json")
	if err := os.WriteFile(vf, []byte(json), 0o644); err != nil {
		return err
	}
	in.Log("Wrote " + vf)
	if err := in.example(filepath.Join(mcDir, "mods")); err != nil {
		return err
	}
	if profile {
		if err := in.addProfile(mcDir, now); err != nil {
			return err
		}
	}
	in.Log("Done. Open the Minecraft Launcher and pick the \"Keystone " + in.Minecraft + "\" installation. Put mods in " + filepath.Join(mcDir, "mods"))
	return nil
}

var profilesRe = regexp.MustCompile(`"profiles"\s*:\s*\{`)

func (in *Installer) addProfile(mcDir, now string) error {
	f := filepath.Join(mcDir, "launcher_profiles.json")
	text := "{\n  \"profiles\": {\n  },\n  \"version\": 3\n}\n"
	old, err := os.ReadFile(f)
	exists := err == nil
	if exists {
		text = string(old)
	}
	key := "keystone-" + in.Minecraft
	profile := q(key) + ": {\n      \"name\": " + q("Keystone "+in.Minecraft) + ",\n      \"type\": \"custom\",\n      \"created\": " + q(now) +
		",\n      \"lastUsed\": " + q(now) + ",\n      \"icon\": \"Furnace\",\n      \"lastVersionId\": " + q(in.VersionID()) + "\n    }"
	// Replace an existing Keystone profile for this Minecraft version, else insert as the first profile.
	existing := regexp.MustCompile(regexp.QuoteMeta(q(key)) + `\s*:\s*\{[^{}]*\}`)
	if loc := existing.FindStringIndex(text); loc != nil {
		text = text[:loc[0]] + profile + text[loc[1]:]
	} else {
		loc := profilesRe.FindStringIndex(text)
		if loc == nil {
			return errors.New(`launcher_profiles.json has no "profiles" object; is it a Minecraft Launcher file?`)
		}
		rest := text[loc[1]:]
		sep := ","
		if strings.HasPrefix(strings.TrimSpace(rest), "}") {
			sep = "\n  "
		}
		text = text[:loc[1]] + "\n    " + profile + sep + rest
	}
	if exists {
		if err := os.WriteFile(filepath.Join(mcDir, "launcher_profiles.json.keystone-backup"), old, 0o644); err != nil {
			return err
		}
	}
	if err := os.WriteFile(f, []byte(text), 0o644); err != nil {
		return err
	}
	in.Log("Added the \"Keystone " + in.Minecraft + "\" profile to " + f)
	return nil
}

// InstallPrism creates a ready instance folder inside the Prism data folder and returns it.
func (in *Installer) InstallPrism(prismDir string) (string, error) {
	instances := filepath.Join(prismDir, "instances")
	if !isDir(instances) {
		return "", fmt.Errorf("%s does not exist. Start Prism Launcher once, or choose its data folder.", instances)
	}
	base := "Keystone " + in.Minecraft
	name := base
	dir := filepath.Join(instances, name)
	for i := 2; exists(dir); i++ {
		name = fmt.Sprintf("%s (%d)", base, i)
		dir = filepath.Join(instances, name)
	}
	files, order, err := in.prismFiles(name)
	if err != nil {
		return "", err
	}
	for _, k := range order {
		out := filepath.Join(dir, filepath.FromSlash(k))
		os.MkdirAll(filepath.Dir(out), 0o755)
		if err := os.WriteFile(out, files[k], 0o644); err != nil {
			return "", err
		}
	}
	mods := filepath.Join(dir, "minecraft", "mods")
	if err := in.example(mods); err != nil {
		return "", err
	}
	in.Log("Created Prism instance " + dir)
	in.Log("Done. Restart Prism Launcher (or press F5) and launch \"" + name + "\". Put mods in " + mods)
	return dir, nil
}

func exists(p string) bool { _, err := os.Stat(p); return err == nil }

// ExportPrismZip writes an importable Prism instance zip (Add Instance > Import).
func (in *Installer) ExportPrismZip(zipPath string) error {
	if d := filepath.Dir(zipPath); d != "" {
		os.MkdirAll(d, 0o755)
	}
	files, order, err := in.prismFiles("Keystone " + in.Minecraft)
	if err != nil {
		return err
	}
	var buf bytes.Buffer
	z := zip.NewWriter(&buf)
	put := func(name string, b []byte) error {
		w, err := z.CreateHeader(&zip.FileHeader{Name: name, Method: zip.Deflate, Modified: in.now()})
		if err == nil && b != nil {
			_, err = w.Write(b)
		}
		return err
	}
	for _, k := range order {
		if err := put(k, files[k]); err != nil {
			return err
		}
	}
	put("minecraft/mods/", nil)
	if in.IncludeExample {
		b, err := res("example/glowberries.jar")
		if err != nil {
			return err
		}
		put("minecraft/mods/glowberries.jar", b)
	}
	if in.IncludeExample {
		b, err := res("example/starloom.jar")
		if err != nil {
			return err
		}
		put("minecraft/mods/starloom.jar", b)
	}
	if in.IncludePythonExample {
		b, err := res("example/pythonberries.jar")
		if err != nil {
			return err
		}
		put("minecraft/mods/pythonberries.jar", b)
	}
	if in.IncludePythonExample {
		b, err := res("example/starloom-python.jar")
		if err != nil {
			return err
		}
		put("minecraft/mods/starloom-python.jar", b)
	}
	if err := z.Close(); err != nil {
		return err
	}
	if err := os.WriteFile(zipPath, buf.Bytes(), 0o644); err != nil {
		return err
	}
	in.Log("Wrote " + zipPath + ". In Prism Launcher: Add Instance > Import > choose this file.")
	return nil
}

var (
	versionURLRe = func(mc string) *regexp.Regexp {
		return regexp.MustCompile(`\{\s*"id"\s*:\s*"` + regexp.QuoteMeta(mc) + `"[^}]*?"url"\s*:\s*"([^"]+)"`)
	}
	serverRe = regexp.MustCompile(`"server"\s*:\s*\{\s*"sha1"\s*:\s*"(\w+)"[^}]*?"url"\s*:\s*"([^"]+)"`)
)

// InstallServer downloads the vanilla server from Mojang (SHA-1 checked), unpacks it into .keystone/minecraft,
// copies Keystone into .keystone/libraries and writes .keystone/server.args plus start scripts.
func (in *Installer) InstallServer(dir string, onlyIfMissing bool) error {
	ks := filepath.Join(dir, ".keystone")
	args := filepath.Join(ks, "server.args")
	if onlyIfMissing && isFile(args) {
		return nil
	}
	mc := filepath.Join(ks, "minecraft")
	game := filepath.Join(mc, "game.jar")
	if !isFile(game) {
		os.MkdirAll(dir, 0o755)
		in.Log("Downloading the Minecraft " + in.Minecraft + " server from Mojang...")
		manifest, err := httpGet(in.MojangManifest)
		if err != nil {
			return err
		}
		v := versionURLRe(in.Minecraft).FindSubmatch(manifest)
		if v == nil {
			return fmt.Errorf("Minecraft %s is not in Mojang's version list", in.Minecraft)
		}
		meta, err := httpGet(string(v[1]))
		if err != nil {
			return err
		}
		sv := serverRe.FindSubmatch(meta)
		if sv == nil {
			return fmt.Errorf("No server download for Minecraft %s", in.Minecraft)
		}
		bundle, err := httpGet(string(sv[2]))
		if err != nil {
			return err
		}
		sum := sha1.Sum(bundle)
		if !strings.EqualFold(hex.EncodeToString(sum[:]), string(sv[1])) {
			return errors.New("Download corrupted (SHA-1 mismatch); try again")
		}
		in.Log(fmt.Sprintf("Downloaded %d bytes, SHA-1 OK", len(bundle)))
		zr, err := zip.NewReader(bytes.NewReader(bundle), int64(len(bundle)))
		if err != nil {
			return fmt.Errorf("server download is not a jar: %w", err)
		}
		os.MkdirAll(mc, 0o755)
		for _, e := range zr.File {
			if e.FileInfo().IsDir() {
				continue
			}
			var out string
			if strings.HasPrefix(e.Name, "META-INF/versions/") && strings.HasSuffix(e.Name, ".jar") {
				out = filepath.Join(mc, "game.jar.part")
			} else if rel, ok := strings.CutPrefix(e.Name, "META-INF/libraries/"); ok && !strings.Contains(rel, "..") {
				out = filepath.Join(mc, "libraries", filepath.FromSlash(rel))
			} else {
				continue
			}
			if err := extractTo(e, out); err != nil {
				return err
			}
		}
		if err := os.Rename(filepath.Join(mc, "game.jar.part"), game); err != nil {
			return fmt.Errorf("the server download has no game jar: %w", err)
		}
	}
	cp := []string{}
	for _, f := range in.Libraries {
		if err := copyRes("libraries/"+f, filepath.Join(ks, "libraries", f)); err != nil {
			return err
		}
		cp = append(cp, ".keystone/libraries/"+f)
	}
	cp = append(cp, ".keystone/minecraft/game.jar")
	var mcLibs []string
	collectJars(filepath.Join(mc, "libraries"), ".keystone/minecraft/libraries", &mcLibs)
	sort.Strings(mcLibs)
	cp = append(cp, mcLibs...)
	var a strings.Builder
	a.WriteString("-Xmx2G\n")
	for _, j := range strings.Split(in.jvmArgs(), " ") {
		a.WriteString(j + "\n")
	}
	a.WriteString("-Dkeystone.mainClass=net.minecraft.server.Main\n-Dkeystone.modsDir=mods\n")
	a.WriteString("-cp\n\"" + strings.Join(cp, string(os.PathListSeparator)) + "\"\n")
	a.WriteString("dev.keystone.loader.launch.KeystoneLauncher\n")
	if err := os.WriteFile(args, []byte(a.String()), 0o644); err != nil {
		return err
	}
	mods := filepath.Join(dir, "mods")
	if err := in.example(mods); err != nil {
		return err
	}
	if sh := filepath.Join(dir, "start.sh"); !exists(sh) {
		os.WriteFile(sh, []byte("#!/bin/sh\ncd \"$(dirname \"$0\")\"\nexec java @.keystone/server.args nogui \"$@\"\n"), 0o755)
	}
	if bat := filepath.Join(dir, "start.bat"); !exists(bat) {
		os.WriteFile(bat, []byte("@echo off\r\ncd /d \"%~dp0\"\r\njava @.keystone/server.args nogui %*\r\npause\r\n"), 0o644)
	}
	in.Log("Done. Start the server with ./start.sh (or start.bat). Put mods in " + mods + ". On first start, accept the Minecraft EULA in eula.txt.")
	return nil
}

func extractTo(e *zip.File, out string) error {
	os.MkdirAll(filepath.Dir(out), 0o755)
	r, err := e.Open()
	if err != nil {
		return err
	}
	defer r.Close()
	w, err := os.Create(out)
	if err != nil {
		return err
	}
	if _, err := io.Copy(w, r); err != nil {
		w.Close()
		return err
	}
	return w.Close()
}

func (in *Installer) example(mods string) error {
	os.MkdirAll(mods, 0o755)
	if in.IncludeExample {
		if err := copyRes("example/glowberries.jar", filepath.Join(mods, "glowberries.jar")); err != nil {
			return err
		}
		in.Log("Added the Glow Berries example mod to " + mods)
	}
	if in.IncludeExample {
		if err := copyRes("example/starloom.jar", filepath.Join(mods, "starloom.jar")); err != nil {
			return err
		}
		in.Log("Added the Starloom example mod to " + mods)
	}
	if in.IncludePythonExample {
		if err := copyRes("example/pythonberries.jar", filepath.Join(mods, "pythonberries.jar")); err != nil {
			return err
		}
		in.Log("Added the Python Berries example mod to " + mods)
	}
	if in.IncludePythonExample {
		if err := copyRes("example/starloom-python.jar", filepath.Join(mods, "starloom-python.jar")); err != nil {
			return err
		}
		in.Log("Added the Starloom (Python) example mod to " + mods)
	}
	return nil
}

func collectJars(d, rel string, out *[]string) {
	es, err := os.ReadDir(d)
	if err != nil {
		return
	}
	for _, e := range es {
		if e.IsDir() {
			collectJars(filepath.Join(d, e.Name()), rel+"/"+e.Name(), out)
		} else if strings.HasSuffix(e.Name(), ".jar") {
			*out = append(*out, rel+"/"+e.Name())
		}
	}
}

var client = &http.Client{Timeout: 10 * time.Minute}

func httpGet(url string) ([]byte, error) {
	r, err := client.Get(url)
	if err != nil {
		return nil, fmt.Errorf("download failed (%s): %w", url, err)
	}
	defer r.Body.Close()
	if r.StatusCode != 200 {
		return nil, fmt.Errorf("download failed (%s): HTTP %d", url, r.StatusCode)
	}
	return io.ReadAll(r.Body)
}

func (in *Installer) prismFiles(name string) (map[string][]byte, []string, error) {
	out := map[string][]byte{}
	var order, libs []string
	for _, f := range in.Libraries {
		c := coords(f, in.Version)
		b, err := res("libraries/" + f)
		if err != nil {
			return nil, nil, err
		}
		k := "libraries/" + c[1] + "-" + c[2] + ".jar"
		out[k] = b
		order = append(order, k)
		libs = append(libs, `    {"name": `+q(c[0]+":"+c[1]+":"+c[2])+`, "MMC-hint": "local"}`)
	}
	req := `[{"uid": "net.minecraft", "equals": ` + q(in.Minecraft) + `}]`
	add := func(k, v string) { out[k] = []byte(v); order = append(order, k) }
	add("patches/dev.keystone.loader.json", "{\n  \"formatVersion\": 1,\n  \"uid\": \"dev.keystone.loader\",\n  \"name\": \"Keystone Loader\",\n  \"version\": "+
		q(in.Version)+",\n  \"requires\": "+req+",\n  \"mainClass\": \"dev.keystone.loader.launch.KeystoneLauncher\",\n  \"libraries\": [\n"+strings.Join(libs, ",\n")+"\n  ]\n}\n")
	add("mmc-pack.json", "{\n  \"formatVersion\": 1,\n  \"components\": [\n    {\"uid\": \"net.minecraft\", \"version\": "+q(in.Minecraft)+", \"important\": true},\n"+
		"    {\"uid\": \"dev.keystone.loader\", \"version\": "+q(in.Version)+", \"cachedName\": \"Keystone Loader\", \"cachedVersion\": "+q(in.Version)+
		", \"cachedRequires\": "+req+"}\n  ]\n}\n")
	add("instance.cfg", "[General]\nConfigVersion=1.2\nInstanceType=OneSix\nname="+name+"\niconKey=default\nnotes=Keystone "+in.Version+
		" for Minecraft "+in.Minecraft+". Needs Java "+strconv.Itoa(in.Java())+".\nOverrideJavaArgs=true\nJvmArgs="+in.jvmArgs()+"\n")
	return out, order, nil
}

func copyRes(name, out string) error {
	b, err := res(name)
	if err != nil {
		return err
	}
	os.MkdirAll(filepath.Dir(out), 0o755)
	return os.WriteFile(out, b, 0o644)
}

var _ = fs.ValidPath
var _ = path.Join
