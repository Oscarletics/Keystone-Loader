package main

import (
	"fmt"
	"io"
	"os"
	"path/filepath"
	"runtime"
	"runtime/debug"
	"time"
)

func init() { runtime.LockOSThread() } // the Win32 message loop must stay on the main OS thread

// logPath is %LOCALAPPDATA%\Keystone\installer.log (the user cache dir on other systems).
func logPath() string {
	base := os.Getenv("LOCALAPPDATA")
	if base == "" {
		base, _ = os.UserCacheDir()
	}
	return filepath.Join(base, "Keystone", "installer.log")
}

var logFile io.Writer = io.Discard

func openLog() {
	p := logPath()
	os.MkdirAll(filepath.Dir(p), 0o755)
	if st, err := os.Stat(p); err == nil && st.Size() > 1<<20 {
		os.Rename(p, p+".old")
	}
	if f, err := os.OpenFile(p, os.O_CREATE|os.O_APPEND|os.O_WRONLY, 0o644); err == nil {
		logFile = f
	}
}

func logf(format string, a ...any) {
	fmt.Fprintf(logFile, "%s %s\n", time.Now().Format("2006-01-02 15:04:05"), fmt.Sprintf(format, a...))
}

func main() {
	openLog()
	defer func() {
		if r := recover(); r != nil {
			logf("CRASH: %v\n%s", r, debug.Stack())
			fatal(fmt.Sprintf("Keystone Installer crashed: %v\n\nDetails are in %s", r, logPath()))
		}
	}()
	logf("start %s %s args=%q", version(), runtime.GOOS, os.Args[1:])
	if len(os.Args) > 1 {
		os.Exit(cli(os.Args[1:]))
	}
	if err := gui(); err != nil {
		logf("gui error: %v", err)
		fatal("Keystone Installer could not open its window: " + err.Error() + "\n\nDetails are in " + logPath())
	}
}

func version() string {
	if in, err := NewInstaller(nil); err == nil {
		return in.Version
	}
	return "?"
}
