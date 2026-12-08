package main

import (
	"bytes"
	"fmt"
	"image/png"
	"os"
	"path/filepath"
	"strconv"
	"strings"
	"syscall"
	"unsafe"

	"github.com/lxn/walk"
	. "github.com/lxn/walk/declarative"
	"github.com/lxn/win"
)

var (
	kernel32       = syscall.NewLazyDLL("kernel32.dll")
	attachConsole_ = kernel32.NewProc("AttachConsole")
)

// attachConsole lets CLI output show when started from cmd/PowerShell (the exe is a GUI-subsystem program).
func attachConsole() {
	if r, _, _ := attachConsole_.Call(uintptr(0xFFFFFFFF)); r != 0 {
		if f, err := os.OpenFile("CONOUT$", os.O_WRONLY, 0); err == nil {
			os.Stdout, os.Stderr = f, f
			fmt.Println()
		}
	}
}

func fatal(msg string) {
	t, _ := syscall.UTF16PtrFromString(msg)
	c, _ := syscall.UTF16PtrFromString("Keystone Installer")
	win.MessageBox(0, t, c, win.MB_OK|win.MB_ICONERROR)
	os.Exit(1)
}

type ui struct {
	mw                                                                      *walk.MainWindow
	in                                                                      *Installer
	env                                                                     Env
	form, done                                                              *walk.Composite
	tabs                                                                    *walk.TabWidget
	version                                                                 *walk.ComboBox
	official, prism, prismZip                                               *walk.RadioButton
	clientDir, serverDir                                                    *walk.LineEdit
	clientDetect, javaLabel                                                 *walk.Label
	profile, clientExample, serverExample, clientPyExample, serverPyExample *walk.CheckBox
	log, doneLog                                                            *walk.TextEdit
	progress                                                                *walk.ProgressBar
	install                                                                 *walk.PushButton
	doneTitle, doneSteps                                                    *walk.Label
	doneFolder                                                              string
	java                                                                    []JavaFound
	busy                                                                    bool
}

func gui() error {
	u := &ui{env: SystemEnv()}
	var err error
	if u.in, err = NewInstaller(nil); err != nil {
		return err
	}
	u.java = FindJava(u.env) // reads a few small "release" files; done before the window opens
	logf("java found: %v", u.java)
	var logo walk.Image
	if b, err := res("logo.png"); err == nil {
		if img, err := png.Decode(bytes.NewReader(b)); err == nil {
			logo, _ = walk.NewBitmapFromImageForDPI(img, 96)
		}
	}
	home := u.env.Home
	small := Font{PointSize: 8}
	err = MainWindow{
		AssignTo: &u.mw,
		Title:    "Keystone Installer",
		MinSize:  Size{Width: 560, Height: 520},
		Size:     Size{Width: 640, Height: 600},
		Layout:   VBox{Alignment: AlignHNearVNear},
		Children: []Widget{
			Composite{MaxSize: Size{Height: 64}, Layout: HBox{MarginsZero: true}, Children: []Widget{
				ImageView{Image: logo, Mode: ImageViewModeShrink, MinSize: Size{Width: 48, Height: 48}, MaxSize: Size{Width: 48, Height: 48}},
				Composite{Layout: VBox{MarginsZero: true, Spacing: 0}, Children: []Widget{
					Label{Text: "Keystone Installer", Font: Font{PointSize: 16, Bold: true}},
					Label{Text: "Mod loader for Minecraft  ·  Keystone " + u.in.Version, TextColor: walk.RGB(110, 110, 110)},
				}},
				HSpacer{},
			}},
			// install form
			Composite{AssignTo: &u.form, StretchFactor: 1, Layout: VBox{MarginsZero: true}, Children: []Widget{
				Composite{Layout: HBox{MarginsZero: true}, Children: []Widget{
					Label{Text: "Minecraft version"},
					ComboBox{AssignTo: &u.version, Model: u.in.Supported, CurrentIndex: 0, MinSize: Size{Width: 100}, OnCurrentIndexChanged: u.versionChanged},
					HSpacer{},
				}},
				TabWidget{AssignTo: &u.tabs, Pages: []TabPage{
					{Title: "Client", Layout: VBox{Alignment: AlignHNearVNear}, Children: []Widget{
						GroupBox{Title: "Launcher", Layout: VBox{Alignment: AlignHNearVNear}, Children: []Widget{
							RadioButton{AssignTo: &u.official, Text: "Minecraft Launcher (official)", OnClicked: u.targetChanged},
							RadioButton{AssignTo: &u.prism, Text: "Prism Launcher: create an instance", OnClicked: u.targetChanged},
							RadioButton{AssignTo: &u.prismZip, Text: "Prism Launcher: save an instance zip to import", OnClicked: u.targetChanged},
						}},
						GroupBox{Title: "Folder", Layout: VBox{Alignment: AlignHNearVNear}, Children: []Widget{
							Composite{Layout: HBox{MarginsZero: true}, Children: []Widget{
								LineEdit{AssignTo: &u.clientDir, OnTextChanged: u.detect},
								PushButton{Text: "Browse…", OnClicked: u.browseClient},
							}},
							Label{AssignTo: &u.clientDetect, Font: small},
						}},
						CheckBox{AssignTo: &u.profile, Text: "Create a launcher profile", Checked: true},
						CheckBox{AssignTo: &u.clientExample, Text: "Include the example mods Glow Berries and Starloom"},
						CheckBox{AssignTo: &u.clientPyExample, Text: "Include the Python example mods Python Berries and Starloom (Python) (downloads ~200 MB on first start)"},
						VSpacer{},
					}},
					{Title: "Server", Layout: VBox{Alignment: AlignHNearVNear}, Children: []Widget{
						GroupBox{Title: "Server folder", Layout: VBox{Alignment: AlignHNearVNear}, Children: []Widget{
							Composite{Layout: HBox{MarginsZero: true}, Children: []Widget{
								LineEdit{AssignTo: &u.serverDir, Text: filepath.Join(home, "keystone-server")},
								PushButton{Text: "Browse…", OnClicked: u.browseServer},
							}},
							Label{Font: small, Text: "Downloads the official server from Mojang (SHA-1 checked) and writes start.bat / start.sh.\r\nOn first start, accept the Minecraft EULA in eula.txt."},
						}},
						CheckBox{AssignTo: &u.serverExample, Text: "Include the example mods Glow Berries and Starloom"},
						CheckBox{AssignTo: &u.serverPyExample, Text: "Include the Python example mods Python Berries and Starloom (Python) (downloads ~200 MB on first start)"},
						VSpacer{},
					}},
				}, OnCurrentIndexChanged: u.updateJava},
				Label{AssignTo: &u.javaLabel},
				TextEdit{AssignTo: &u.log, ReadOnly: true, VScroll: true, MinSize: Size{Height: 90}, Font: Font{Family: "Consolas", PointSize: 9}},
				Composite{Layout: HBox{MarginsZero: true}, Children: []Widget{
					ProgressBar{AssignTo: &u.progress, MinValue: 0, MaxValue: 100},
					PushButton{AssignTo: &u.install, Text: "Install", MinSize: Size{Width: 100}, OnClicked: u.doInstall},
				}},
			}},
			// success page
			Composite{AssignTo: &u.done, Visible: false, StretchFactor: 1, Layout: VBox{MarginsZero: true}, Children: []Widget{
				Label{AssignTo: &u.doneTitle, Font: Font{PointSize: 13, Bold: true}, TextColor: walk.RGB(30, 140, 60)},
				Label{AssignTo: &u.doneSteps, Font: Font{PointSize: 10}},
				GroupBox{Title: "Install log", StretchFactor: 1, Layout: VBox{Alignment: AlignHNearVNear}, Children: []Widget{
					TextEdit{AssignTo: &u.doneLog, ReadOnly: true, VScroll: true, HScroll: true, Font: Font{Family: "Consolas", PointSize: 9}},
				}},
				Composite{Layout: HBox{MarginsZero: true}, Children: []Widget{
					HSpacer{},
					PushButton{Text: "Open folder", OnClicked: func() { openFolder(u.doneFolder) }},
					PushButton{Text: "Install another", OnClicked: func() {
						u.progress.SetValue(0)
						u.done.SetVisible(false)
						u.form.SetVisible(true)
						u.mw.RequestLayout()
					}},
					PushButton{Text: "Close", OnClicked: func() { u.mw.Close() }},
				}},
			}},
		},
	}.Create()
	if err != nil {
		return err
	}
	if ico, err := walk.NewIconFromResourceId(1); err == nil {
		u.mw.SetIcon(ico)
	}
	u.official.SetChecked(true)
	u.targetChanged()
	u.mw.Run()
	return nil
}

func (u *ui) target() string {
	switch {
	case u.tabs.CurrentIndex() == 1:
		return "server"
	case u.prism.Checked():
		return "prism"
	case u.prismZip.Checked():
		return "zip"
	}
	return "official"
}

func (u *ui) targetChanged() {
	switch u.target() {
	case "prism":
		u.clientDir.SetText(DefaultPrismDir(u.env))
	case "zip":
		u.clientDir.SetText(filepath.Join(u.env.Home, "Desktop", "Keystone-"+u.in.Minecraft+"-prism.zip"))
	default:
		u.clientDir.SetText(DefaultMinecraftDir(u.env))
	}
	u.profile.SetEnabled(u.official.Checked())
	u.detect()
	u.updateJava()
}

func (u *ui) detect() {
	if u.clientDetect == nil {
		return
	}
	d := u.clientDir.Text()
	switch {
	case u.prismZip.Checked():
		setText(u.clientDetect, noteColor, "The zip can be imported in Prism: Add Instance > Import.")
	case u.prism.Checked():
		if isDir(filepath.Join(d, "instances")) {
			setText(u.clientDetect, okColor, "Prism Launcher data folder found.")
		} else {
			setText(u.clientDetect, warnColor, "Prism Launcher not found here. Start Prism once, or browse to its data folder.")
		}
	default:
		if isFile(filepath.Join(d, "launcher_profiles.json")) {
			setText(u.clientDetect, okColor, "Minecraft Launcher folder found.")
		} else {
			setText(u.clientDetect, warnColor, "No Minecraft Launcher here yet. Start the launcher once, or browse to your .minecraft folder.")
		}
	}
}

var (
	okColor   = walk.RGB(30, 130, 60)
	warnColor = walk.RGB(190, 100, 0)
	noteColor = walk.RGB(100, 100, 100)
)

func setText(l *walk.Label, c walk.Color, s string) { l.SetTextColor(c); l.SetText(s) }

func (u *ui) updateJava() {
	if u.javaLabel == nil || u.official == nil {
		return
	}
	var best *JavaFound
	for i := range u.java {
		if u.java[i].Major >= u.in.Java() {
			best = &u.java[i]
			break
		}
	}
	switch {
	case best != nil:
		setText(u.javaLabel, okColor, fmt.Sprintf("Java %d found: %s", best.Major, best.Home))
	case u.tabs.CurrentIndex() == 0 && u.official.Checked():
		setText(u.javaLabel, noteColor, "No Java "+strconv.Itoa(u.in.Java())+" found. That's fine for the Minecraft Launcher, which brings its own Java.")
	case u.tabs.CurrentIndex() == 0:
		setText(u.javaLabel, warnColor, "Warning: Java "+strconv.Itoa(u.in.Java())+" not found. Minecraft "+u.in.Minecraft+" needs Java "+strconv.Itoa(u.in.Java())+": install it from adoptium.net (or let Prism download it).")
	default:
		setText(u.javaLabel, warnColor, "Warning: Java "+strconv.Itoa(u.in.Java())+" not found. Minecraft "+u.in.Minecraft+" needs Java "+strconv.Itoa(u.in.Java())+" to run the server: install it from adoptium.net.")
	}
}

func (u *ui) browseClient() {
	dlg := &walk.FileDialog{InitialDirPath: u.clientDir.Text()}
	if u.prismZip.Checked() {
		dlg.Title, dlg.Filter = "Save the Prism instance zip", "Zip files (*.zip)|*.zip"
		dlg.FilePath = u.clientDir.Text()
		dlg.InitialDirPath = filepath.Dir(u.clientDir.Text())
		if ok, _ := dlg.ShowSave(u.mw); ok {
			p := dlg.FilePath
			if !strings.HasSuffix(strings.ToLower(p), ".zip") {
				p += ".zip"
			}
			u.clientDir.SetText(p)
		}
		return
	}
	dlg.Title = "Choose the folder"
	if ok, _ := dlg.ShowBrowseFolder(u.mw); ok {
		u.clientDir.SetText(dlg.FilePath)
	}
}

func (u *ui) browseServer() {
	dlg := &walk.FileDialog{Title: "Choose the server folder", InitialDirPath: u.serverDir.Text()}
	if ok, _ := dlg.ShowBrowseFolder(u.mw); ok {
		u.serverDir.SetText(dlg.FilePath)
	}
}

// doInstall runs the install on a goroutine; every UI update goes back through Synchronize (a posted message), so
// the window keeps painting.
func (u *ui) doInstall() {
	if u.busy {
		return
	}
	u.busy = true
	target := u.target()
	dir := u.clientDir.Text()
	example, pyExample := u.clientExample.Checked(), u.clientPyExample.Checked()
	if target == "server" {
		dir, example, pyExample = u.serverDir.Text(), u.serverExample.Checked(), u.serverPyExample.Checked()
	}
	profile := u.profile.Checked()
	u.log.SetText("")
	u.install.SetEnabled(false)
	u.tabs.SetEnabled(false)
	u.progress.SetMarqueeMode(true)
	logf("install target=%s dir=%s example=%v profile=%v", target, dir, example, profile)
	in := *u.in
	in.IncludeExample = example
	in.IncludePythonExample = pyExample
	in.Log = func(s string) {
		logf("%s", s)
		u.mw.Synchronize(func() { u.log.AppendText(s + "\r\n") })
	}
	go func() {
		var err error
		folder := dir
		defer func() {
			if r := recover(); r != nil {
				err = fmt.Errorf("internal error: %v (see %s)", r, logPath())
				logf("panic: %v", r)
			}
			u.mw.Synchronize(func() { u.finished(target, folder, err) })
		}()
		switch target {
		case "official":
			err = in.InstallOfficial(dir, profile)
		case "prism":
			folder, err = in.InstallPrism(dir)
		case "zip":
			folder = filepath.Dir(dir)
			err = in.ExportPrismZip(dir)
		default:
			err = in.InstallServer(dir, false)
		}
	}()
}

func (u *ui) finished(target, folder string, err error) {
	u.busy = false
	u.progress.SetMarqueeMode(false)
	u.install.SetEnabled(true)
	u.tabs.SetEnabled(true)
	if err != nil {
		logf("install failed: %v", err)
		u.progress.SetValue(0)
		u.log.AppendText("Install failed: " + err.Error() + "\r\n")
		walk.MsgBox(u.mw, "Install failed", err.Error()+"\n\nLog: "+logPath(), walk.MsgBoxIconError)
		return
	}
	u.progress.SetValue(100)
	mc := u.in.Minecraft
	var title, steps string
	switch target {
	case "official":
		title = "Keystone is installed in the Minecraft Launcher"
		steps = "1. Open the Minecraft Launcher.\n2. Choose the \"Keystone " + mc + "\" installation and press Play.\n3. Put mods (.jar) in " + filepath.Join(folder, "mods") +
			"\n4. Click \"Mods\" on the title screen to see what's loaded."
	case "prism":
		title = "Prism instance created"
		steps = "1. Open Prism Launcher (or press F5 if it's already open).\n2. Launch the \"" + filepath.Base(folder) + "\" instance. Prism needs Java " + strconv.Itoa(u.in.Java()) + " for it.\n3. Put mods (.jar) in " +
			filepath.Join(folder, "minecraft", "mods")
	case "zip":
		title = "Prism instance zip saved"
		steps = "1. In Prism Launcher: Add Instance > Import.\n2. Choose " + u.clientDir.Text() + "\n3. Launch the \"Keystone " + mc + "\" instance (needs Java " + strconv.Itoa(u.in.Java()) + ")."
	default:
		title = "Server ready"
		steps = "1. Open " + folder + "\n2. Run start.bat (Java " + strconv.Itoa(u.in.Java()) + " must be installed).\n3. Accept the EULA in eula.txt, then run start.bat again.\n4. Put mods (.jar) in " + filepath.Join(folder, "mods")
	}
	u.doneFolder = folder
	u.doneTitle.SetText(title)
	u.doneSteps.SetText(strings.ReplaceAll(steps, "\n", "\r\n"))
	u.doneLog.SetText(u.log.Text())
	u.form.SetVisible(false)
	u.done.SetVisible(true)
	u.mw.RequestLayout()
}

func openFolder(dir string) {
	if dir == "" {
		return
	}
	p, _ := syscall.UTF16PtrFromString(dir)
	op, _ := syscall.UTF16PtrFromString("open")
	win.ShellExecute(0, op, p, nil, nil, win.SW_SHOWNORMAL)
}

var _ = unsafe.Pointer(nil)

// versionChanged applies the chosen Minecraft version (paths, Java check).
func (u *ui) versionChanged() {
	if i := u.version.CurrentIndex(); i >= 0 && i < len(u.in.Supported) {
		_ = u.in.Select(u.in.Supported[i])
		u.targetChanged()
	}
}
