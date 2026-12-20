package main

import (
	"archive/zip"
	"bytes"
	"crypto/sha1"
	"encoding/hex"
	"fmt"
	"io/fs"
	"net/http"
	"net/http/httptest"
	"os"
	"os/exec"
	"path/filepath"
	"regexp"
	"strconv"
	"strings"
	"testing"
)

// The Java installer jar to compare with (set by Gradle); comparison tests are skipped without it.
var javaJar = os.Getenv("KEYSTONE_INSTALLER_JAR")

func newIn(t *testing.T, example bool) *Installer {
	in, err := NewInstaller(func(s string) { t.Log(s) })
	if err != nil {
		t.Fatal(err)
	}
	in.IncludeExample = example
	in.IncludePythonExample = example
	return in
}

func runJava(t *testing.T, args ...string) {
	t.Helper()
	if javaJar == "" {
		t.Skip("KEYSTONE_INSTALLER_JAR not set")
	}
	java := "java"
	if jh := os.Getenv("JAVA_HOME"); jh != "" {
		java = filepath.Join(jh, "bin", "java")
	}
	out, err := exec.Command(java, append([]string{"-jar", javaJar}, args...)...).CombinedOutput()
	if err != nil {
		t.Fatalf("java installer failed: %v\n%s", err, out)
	}
}

var stamps = regexp.MustCompile(`"(time|releaseTime|created|lastUsed)": "[^"]+"`)

// tree reads every file under dir (timestamps normalized, the root path replaced by ROOT).
func tree(t *testing.T, dir string) map[string]string {
	m := map[string]string{}
	filepath.WalkDir(dir, func(p string, d fs.DirEntry, err error) error {
		if err != nil {
			t.Fatal(err)
		}
		rel, _ := filepath.Rel(dir, p)
		if d.IsDir() {
			m[rel+"/"] = ""
			return nil
		}
		b, _ := os.ReadFile(p)
		m[rel] = stamps.ReplaceAllString(string(b), `"$1": "T"`)
		return nil
	})
	return m
}

func same(t *testing.T, java, native map[string]string) {
	t.Helper()
	for k, v := range java {
		if n, ok := native[k]; !ok {
			t.Errorf("missing in Go output: %s", k)
		} else if n != v {
			t.Errorf("differs: %s\n--- java\n%s\n--- go\n%s", k, v, n)
		}
	}
	for k := range native {
		if _, ok := java[k]; !ok {
			t.Errorf("extra in Go output: %s", k)
		}
	}
	if len(java) < 3 {
		t.Errorf("suspiciously few files: %v", java)
	}
}

const existingProfiles = "{\n  \"profiles\" : {\n    \"abc\" : {\n      \"name\" : \"\",\n      \"type\" : \"latest-release\"\n    }\n  },\n  \"version\" : 3\n}\n"

func TestOfficialMatchesJava(t *testing.T) {
	for _, tc := range []struct {
		name     string
		profiles string
		args     []string
		profile  bool
		twice    bool
	}{
		{"existing profiles, twice", existingProfiles, []string{"--example", "--python-example"}, true, true},
		{"no profiles file", "", nil, true, false},
		{"empty profiles", "{\"profiles\":{},\"version\":3}", nil, true, false},
		{"no profile", existingProfiles, []string{"--no-profile"}, false, false},
	} {
		t.Run(tc.name, func(t *testing.T) {
			j, g := t.TempDir(), t.TempDir()
			for _, d := range []string{j, g} {
				if tc.profiles != "" {
					os.WriteFile(filepath.Join(d, "launcher_profiles.json"), []byte(tc.profiles), 0o644)
				}
			}
			example := len(tc.args) > 0 && tc.args[0] == "--example"
			for n := 0; n < map[bool]int{true: 2, false: 1}[tc.twice]; n++ {
				runJava(t, append([]string{"--official", "--dir", j}, tc.args...)...)
				if err := newIn(t, example).InstallOfficial(g, tc.profile); err != nil {
					t.Fatal(err)
				}
			}
			same(t, tree(t, j), tree(t, g))
			if tc.twice && strings.Count(tree(t, g)["launcher_profiles.json"], `"keystone-26.4.1": {`) != 1 {
				t.Error("profile duplicated")
			}
		})
	}
}

func TestPrismMatchesJava(t *testing.T) {
	j, g := t.TempDir(), t.TempDir()
	for _, d := range []string{j, g} {
		os.MkdirAll(filepath.Join(d, "instances"), 0o755)
	}
	for n := 0; n < 2; n++ { // second run makes "Keystone 26.3 (2)"
		runJava(t, "--prism", "--dir", j, "--example", "--python-example")
		if _, err := newIn(t, true).InstallPrism(g); err != nil {
			t.Fatal(err)
		}
	}
	same(t, tree(t, j), tree(t, g))
}

func zipTree(t *testing.T, p string) map[string]string {
	z, err := zip.OpenReader(p)
	if err != nil {
		t.Fatal(err)
	}
	defer z.Close()
	m := map[string]string{}
	for _, f := range z.File {
		r, _ := f.Open()
		var b bytes.Buffer
		b.ReadFrom(r)
		r.Close()
		m[f.Name] = b.String()
	}
	return m
}

func TestPrismZipMatchesJava(t *testing.T) {
	for _, ex := range []bool{false, true} {
		d := t.TempDir()
		args := []string{"--prism-zip", "--dir", filepath.Join(d, "j.zip")}
		if ex {
			args = append(args, "--example", "--python-example")
		}
		runJava(t, args...)
		if err := newIn(t, ex).ExportPrismZip(filepath.Join(d, "g.zip")); err != nil {
			t.Fatal(err)
		}
		same(t, zipTree(t, filepath.Join(d, "j.zip")), zipTree(t, filepath.Join(d, "g.zip")))
	}
}

// With game.jar already present no download happens, so server.args and the scripts can be compared offline.
func TestServerMatchesJava(t *testing.T) {
	j, g := t.TempDir(), t.TempDir()
	for _, d := range []string{j, g} {
		mc := filepath.Join(d, ".keystone", "minecraft")
		os.MkdirAll(filepath.Join(mc, "libraries", "com", "x", "1"), 0o755)
		os.WriteFile(filepath.Join(mc, "game.jar"), []byte("game"), 0o644)
		os.WriteFile(filepath.Join(mc, "libraries", "com", "x", "1", "x-1.jar"), []byte("lib"), 0o644)
	}
	runJava(t, "--server", "--dir", j, "--example", "--python-example")
	if err := newIn(t, true).InstallServer(g, false); err != nil {
		t.Fatal(err)
	}
	same(t, tree(t, j), tree(t, g))
}

func TestMissingFolder(t *testing.T) {
	err := newIn(t, false).InstallOfficial(filepath.Join(t.TempDir(), "nope"), true)
	if err == nil || !strings.Contains(err.Error(), "does not exist. Start the Minecraft Launcher once") {
		t.Fatal(err)
	}
	if _, err := newIn(t, false).InstallPrism(t.TempDir()); err == nil {
		t.Fatal("expected error")
	}
}

func TestBadProfilesFile(t *testing.T) {
	d := t.TempDir()
	os.WriteFile(filepath.Join(d, "launcher_profiles.json"), []byte(`{"x":1}`), 0o644)
	if err := newIn(t, false).InstallOfficial(d, true); err == nil || !strings.Contains(err.Error(), `no "profiles"`) {
		t.Fatal(err)
	}
}

// fakeMojang serves a version manifest, version JSON and server bundle; corrupt flips the SHA-1.
func fakeMojang(t *testing.T, mc string, corrupt bool) string {
	var bundle bytes.Buffer
	z := zip.NewWriter(&bundle)
	w, _ := z.Create("META-INF/versions/" + mc + "/server-" + mc + ".jar")
	w.Write([]byte("game"))
	w, _ = z.Create("META-INF/libraries/com/y/2/y-2.jar")
	w.Write([]byte("lib"))
	z.Close()
	sum := sha1.Sum(bundle.Bytes())
	sha := hex.EncodeToString(sum[:])
	if corrupt {
		sha = strings.Repeat("0", 40)
	}
	var srv *httptest.Server
	srv = httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		switch r.URL.Path {
		case "/manifest":
			fmt.Fprintf(w, `{"versions": [{"id": "1.0", "url": "x"}, {"id": "%s", "type": "release", "url": "%s/v.json", "sha1": "a"}]}`, mc, srv.URL)
		case "/v.json":
			fmt.Fprintf(w, `{"downloads": {"client": {"sha1": "b", "url": "c"}, "server": {"sha1": "%s", "size": %d, "url": "%s/server.jar"}}}`, sha, bundle.Len(), srv.URL)
		case "/server.jar":
			w.Write(bundle.Bytes())
		default:
			http.NotFound(w, r)
		}
	}))
	t.Cleanup(srv.Close)
	return srv.URL + "/manifest"
}

func TestServerDownload(t *testing.T) {
	in := newIn(t, false)
	in.MojangManifest = fakeMojang(t, in.Minecraft, false)
	d := filepath.Join(t.TempDir(), "srv")
	if err := in.InstallServer(d, false); err != nil {
		t.Fatal(err)
	}
	for _, f := range []string{".keystone/minecraft/game.jar", ".keystone/minecraft/libraries/com/y/2/y-2.jar", "start.bat", "start.sh", "mods/"} {
		if !exists(filepath.Join(d, f)) {
			t.Errorf("missing %s", f)
		}
	}
	args, _ := os.ReadFile(filepath.Join(d, ".keystone", "server.args"))
	if !strings.Contains(string(args), ".keystone/minecraft/libraries/com/y/2/y-2.jar") {
		t.Errorf("server.args: %s", args)
	}
	if err := in.InstallServer(d, true); err != nil { // --if-missing: nothing to do
		t.Fatal(err)
	}
}

func TestServerDownloadShaMismatch(t *testing.T) {
	in := newIn(t, false)
	in.MojangManifest = fakeMojang(t, in.Minecraft, true)
	d := t.TempDir()
	if err := in.InstallServer(d, false); err == nil || !strings.Contains(err.Error(), "SHA-1 mismatch") {
		t.Fatal(err)
	}
	if exists(filepath.Join(d, ".keystone", "minecraft", "game.jar")) {
		t.Error("corrupt download was unpacked")
	}
}

func TestWindowsPaths(t *testing.T) {
	old := goos
	goos = "windows"
	defer func() { goos = old }()
	root := t.TempDir()
	env := map[string]string{"APPDATA": filepath.Join(root, "Roaming"), "LOCALAPPDATA": filepath.Join(root, "Local")}
	e := Env{Home: root, Getenv: func(k string) string { return env[k] }, ExeDir: filepath.Join(root, "dl")}
	if got := DefaultMinecraftDir(e); got != filepath.Join(root, "Roaming", ".minecraft") {
		t.Error(got)
	}
	if got := DefaultPrismDir(e); got != filepath.Join(root, "Roaming", "PrismLauncher") {
		t.Error("default prism", got)
	}
	// a portable Prism next to the installer is picked when it has instances
	os.MkdirAll(filepath.Join(root, "dl", "PrismLauncher", "instances"), 0o755)
	if got := DefaultPrismDir(e); got != filepath.Join(root, "dl", "PrismLauncher") {
		t.Error("portable prism", got)
	}
	// Java: a JDK 25 under Program Files\Eclipse Adoptium is found from its release file
	jdk := filepath.Join(root, "PF", "Eclipse Adoptium", "jdk-25.0.1+8")
	os.MkdirAll(jdk, 0o755)
	os.WriteFile(filepath.Join(jdk, "release"), []byte("JAVA_VERSION=\"25.0.1\"\n"), 0o644)
	old8 := filepath.Join(root, "PF", "Java", "jre1.8.0_401")
	os.MkdirAll(old8, 0o755)
	os.WriteFile(filepath.Join(old8, "release"), []byte("JAVA_VERSION=\"1.8.0_401\"\n"), 0o644)
	env["ProgramFiles"] = filepath.Join(root, "PF")
	got := FindJava(e)
	if len(got) != 2 || got[0].Major != 25 || got[1].Major != 8 {
		t.Errorf("java: %+v", got)
	}
}

// Every supported Minecraft version: the Prism zip matches the Java installer and uses that version's Java flags.
func TestEveryVersionMatchesJava(t *testing.T) {
	in := newIn(t, false)
	if len(in.Supported) < 3 {
		t.Fatalf("expected 26.x, 1.21.1 and 1.20.1, got %v", in.Supported)
	}
	for _, mc := range in.Supported {
		t.Run(mc, func(t *testing.T) {
			d := t.TempDir()
			runJava(t, "--prism-zip", "--minecraft", mc, "--dir", filepath.Join(d, "j.zip"))
			g := newIn(t, false)
			if err := g.Select(mc); err != nil {
				t.Fatal(err)
			}
			if err := g.ExportPrismZip(filepath.Join(d, "g.zip")); err != nil {
				t.Fatal(err)
			}
			z := zipTree(t, filepath.Join(d, "g.zip"))
			same(t, zipTree(t, filepath.Join(d, "j.zip")), z)
			cfg := z["instance.cfg"]
			native := strings.Contains(cfg, "--enable-native-access")
			if want := g.Java() >= 25; native != want || !strings.Contains(cfg, "Needs Java "+strconv.Itoa(g.Java())) {
				t.Errorf("instance.cfg for %s (Java %d):\n%s", mc, g.Java(), cfg)
			}
		})
	}
	if err := in.Select("1.8.9"); err == nil {
		t.Error("Select accepted an unsupported version")
	}
}
