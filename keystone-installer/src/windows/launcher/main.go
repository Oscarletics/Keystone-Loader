// Keystone Installer.exe: a small, plain Go launcher (no packer). The Java runtime and the installer jar are embedded
// as an ordinary zip (payload.zip). On first start they are unpacked to %LOCALAPPDATA%\Keystone\installer\<hash>
// and reused after that; then runtime\bin\javaw.exe -jar app\keystone-installer.jar is started.
package main

import (
	"archive/zip"
	"bytes"
	"crypto/sha256"
	_ "embed"
	"encoding/hex"
	"fmt"
	"io"
	"os"
	"os/exec"
	"path/filepath"
	"strings"
	"syscall"
	"unsafe"
)

//go:embed payload.zip
var payload []byte

func main() {
	if err := run(); err != nil {
		msg("Keystone Installer could not start:\n\n" + err.Error())
		os.Exit(1)
	}
}

func run() error {
	base := os.Getenv("LOCALAPPDATA")
	if base == "" {
		base = os.TempDir()
	}
	root := filepath.Join(base, "Keystone", "installer")
	sum := sha256.Sum256(payload)
	dir := filepath.Join(root, hex.EncodeToString(sum[:])[:16])
	if _, err := os.Stat(filepath.Join(dir, ".complete")); err != nil {
		if err := extract(root, dir); err != nil {
			return err
		}
	}
	// best effort: remove runtimes left by older versions of this exe
	if old, err := os.ReadDir(root); err == nil {
		for _, e := range old {
			if p := filepath.Join(root, e.Name()); p != dir && !strings.HasPrefix(e.Name(), ".") {
				os.RemoveAll(p)
			}
		}
	}
	self, _ := os.Executable()
	args := append([]string{"-Dkeystone.installer.exe=" + self, "-jar", filepath.Join(dir, "app", "keystone-installer.jar")}, os.Args[1:]...)
	cmd := exec.Command(filepath.Join(dir, "runtime", "bin", "javaw.exe"), args...)
	cmd.Dir = filepath.Dir(self)
	return cmd.Start()
}

func extract(root, dir string) error {
	if err := os.MkdirAll(root, 0o755); err != nil {
		return err
	}
	tmp, err := os.MkdirTemp(root, ".unpack-")
	if err != nil {
		return err
	}
	defer os.RemoveAll(tmp)
	zr, err := zip.NewReader(bytes.NewReader(payload), int64(len(payload)))
	if err != nil {
		return err
	}
	for _, f := range zr.File {
		p := filepath.Join(tmp, filepath.FromSlash(f.Name))
		if !strings.HasPrefix(p, tmp+string(os.PathSeparator)) {
			return fmt.Errorf("bad path in payload: %s", f.Name)
		}
		if f.FileInfo().IsDir() {
			os.MkdirAll(p, 0o755)
			continue
		}
		os.MkdirAll(filepath.Dir(p), 0o755)
		if err := write(f, p); err != nil {
			return err
		}
	}
	if err := os.WriteFile(filepath.Join(tmp, ".complete"), nil, 0o644); err != nil {
		return err
	}
	if err := os.Rename(tmp, dir); err != nil {
		if _, e := os.Stat(filepath.Join(dir, ".complete")); e == nil {
			return nil // another copy finished first
		}
		os.RemoveAll(dir)
		return os.Rename(tmp, dir)
	}
	return nil
}

func write(f *zip.File, p string) error {
	r, err := f.Open()
	if err != nil {
		return err
	}
	defer r.Close()
	w, err := os.Create(p)
	if err != nil {
		return err
	}
	if _, err := io.Copy(w, r); err != nil {
		w.Close()
		return err
	}
	return w.Close()
}

func msg(text string) {
	t, _ := syscall.UTF16PtrFromString(text)
	c, _ := syscall.UTF16PtrFromString("Keystone Installer")
	syscall.NewLazyDLL("user32.dll").NewProc("MessageBoxW").Call(0, uintptr(unsafe.Pointer(t)), uintptr(unsafe.Pointer(c)), 0x10)
}
