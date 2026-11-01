//go:build !windows

package main

import (
	"errors"
	"fmt"
	"os"
)

func attachConsole() {}

func gui() error {
	return errors.New("the window is only available on Windows; use the options (see --help) or keystone-installer.jar")
}

func fatal(msg string) { fmt.Fprintln(os.Stderr, msg); os.Exit(1) }
