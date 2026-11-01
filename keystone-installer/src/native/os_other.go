//go:build !windows

package main

import "runtime"

// goos can be overridden in tests to check the Windows paths on Linux.
var goos = runtime.GOOS
