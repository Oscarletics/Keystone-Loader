//! Cross-platform installer window (Windows, Linux, macOS) on egui/eframe.
//! Rendering is glow (OpenGL): it runs under Xvfb with llvmpipe and under Wine's
//! OpenGL, where a Vulkan/wgpu backend often has no device.
//! Colours follow the Keystone site. Dark is the default when the OS theme is unknown.
//! A header button switches themes. The ember accent stays; ink colours change so text
//! stays readable on the light paper background.

use std::path::{Path, PathBuf};
use std::sync::{Arc, Mutex};
use std::time::Duration;

use eframe::egui;

use crate::core::Installer;
use crate::logutil::{self, log_path};
use crate::paths::{default_minecraft_dir, default_prism_dir, find_java, is_dir, is_file, system_env, Env, JavaFound};

struct Palette {
    bg: egui::Color32,
    stone: egui::Color32,
    stone2: egui::Color32,
    stone3: egui::Color32,
    /// Text-field fill. Darker than the card in the dark theme, slightly warm in the light one.
    field: egui::Color32,
    line: egui::Color32,
    line2: egui::Color32,
    text: egui::Color32,
    text2: egui::Color32,
    muted: egui::Color32,
    /// Bright ember for filled buttons and the progress bar. Pair with `on_ember`.
    ember: egui::Color32,
    /// Ember used as text and underlines. Darkened in the light theme so it clears the paper.
    ember_ink: egui::Color32,
    on_ember: egui::Color32,
    ok: egui::Color32,
    warn: egui::Color32,
    sel: egui::Color32,
}

const DARK: Palette = Palette {
    bg: egui::Color32::from_rgb(0x0b, 0x0d, 0x11),
    stone: egui::Color32::from_rgb(0x16, 0x1a, 0x22),
    stone2: egui::Color32::from_rgb(0x1d, 0x22, 0x2c),
    stone3: egui::Color32::from_rgb(0x26, 0x2c, 0x38),
    field: egui::Color32::from_rgb(0x0b, 0x0d, 0x11),
    line: egui::Color32::from_rgb(0x2a, 0x30, 0x3c),
    line2: egui::Color32::from_rgb(0x3b, 0x43, 0x52),
    text: egui::Color32::from_rgb(0xec, 0xee, 0xf2),
    text2: egui::Color32::from_rgb(0xc4, 0xca, 0xd6),
    muted: egui::Color32::from_rgb(0x98, 0xa2, 0xb3),
    ember: egui::Color32::from_rgb(0xff, 0xab, 0x40),
    ember_ink: egui::Color32::from_rgb(0xff, 0xab, 0x40),
    on_ember: egui::Color32::from_rgb(0x1a, 0x12, 0x05),
    ok: egui::Color32::from_rgb(0x7d, 0xdb, 0x94),
    warn: egui::Color32::from_rgb(0xff, 0xd1, 0x66),
    sel: egui::Color32::from_rgb(0x1a, 0x3c, 0x44),
};

const LIGHT: Palette = Palette {
    bg: egui::Color32::from_rgb(0xf7, 0xf4, 0xee),
    stone: egui::Color32::from_rgb(0xff, 0xff, 0xff),
    stone2: egui::Color32::from_rgb(0xf3, 0xef, 0xe6),
    stone3: egui::Color32::from_rgb(0xe6, 0xe0, 0xd4),
    field: egui::Color32::from_rgb(0xf3, 0xef, 0xe6),
    line: egui::Color32::from_rgb(0xdd, 0xd6, 0xc8),
    line2: egui::Color32::from_rgb(0xc9, 0xc0, 0xb0),
    text: egui::Color32::from_rgb(0x1c, 0x16, 0x10),
    text2: egui::Color32::from_rgb(0x3a, 0x34, 0x2c),
    muted: egui::Color32::from_rgb(0x5e, 0x57, 0x4c),
    ember: egui::Color32::from_rgb(0xff, 0xab, 0x40),
    ember_ink: egui::Color32::from_rgb(0x8a, 0x4b, 0x00),
    on_ember: egui::Color32::from_rgb(0x1a, 0x12, 0x05),
    ok: egui::Color32::from_rgb(0x0e, 0x7a, 0x32),
    warn: egui::Color32::from_rgb(0x8a, 0x5a, 0x00),
    sel: egui::Color32::from_rgb(0xd5, 0xee, 0xf3),
};

fn palette(light: bool) -> &'static Palette {
    if light { &LIGHT } else { &DARK }
}

#[derive(Clone, Copy, PartialEq)]
enum Page {
    Form,
    Done,
}

struct Shared {
    lines: Mutex<Vec<String>>,
    done: Mutex<Option<Result<String, String>>>,
}

struct InstallerApp {
    installer: Installer,
    env: Env,
    javas: Vec<JavaFound>,
    page: Page,
    tab: usize,
    radio: usize,
    client_dir: String,
    server_dir: String,
    profile: bool,
    client_example: bool,
    client_py: bool,
    server_example: bool,
    server_py: bool,
    log_lines: Vec<String>,
    /// Negative while the install is running (indeterminate bar).
    progress: i32,
    busy: bool,
    done_title: String,
    done_steps: String,
    done_folder: String,
    /// Light-stone mark, for the dark theme and the taskbar icon.
    logo: Option<egui::TextureHandle>,
    /// Dark-stone mark, for the light theme.
    logo_dark: Option<egui::TextureHandle>,
    light: bool,
    /// User toggle or KEYSTONE_INSTALLER_THEME. Stops following the OS after that.
    theme_pinned: bool,
    saw_system: bool,
    applied_light: bool,
    shared: Arc<Shared>,
    error: Option<String>,
}

pub fn gui() -> Result<(), String> {
    let installer = Installer::new(|_| {})?;
    let env = system_env();
    let javas = find_java(&env);
    logutil::log(&format!("java found: {javas:?}"));
    let icon = window_icon();
    let mut viewport = egui::ViewportBuilder::default()
        .with_title("Keystone Installer")
        .with_inner_size([780.0, 760.0])
        .with_min_inner_size([700.0, 640.0]);
    if let Some(icon) = icon {
        viewport = viewport.with_icon(std::sync::Arc::new(icon));
    }
    let options = eframe::NativeOptions {
        viewport,
        renderer: eframe::Renderer::Glow,
        centered: true,
        ..Default::default()
    };
    eframe::run_native(
        "Keystone Installer",
        options,
        Box::new(move |cc| {
            let (light, pinned) = initial_theme(&cc.egui_ctx);
            apply_style(&cc.egui_ctx, palette(light));
            install_fallback_fonts(&cc.egui_ctx);
            let logo = load_logo_texture(&cc.egui_ctx, "keystone-logo", &embedded_logo());
            let logo_dark = load_logo_texture(&cc.egui_ctx, "keystone-logo-dark", include_bytes!("../../brand/keystone-symbol-dark-256.png"));
            Ok(Box::new(InstallerApp::new(installer, env, javas, logo, logo_dark, light, pinned)))
        }),
    )
    .map_err(|e| e.to_string())
}

fn initial_theme(ctx: &egui::Context) -> (bool, bool) {
    match std::env::var("KEYSTONE_INSTALLER_THEME").ok().as_deref() {
        Some("light") => (true, true),
        Some("dark") => (false, true),
        _ => (matches!(ctx.system_theme(), Some(egui::Theme::Light)), false),
    }
}

fn apply_style(ctx: &egui::Context, p: &Palette) {
    ctx.set_theme(if std::ptr::eq(p, &LIGHT) { egui::Theme::Light } else { egui::Theme::Dark });
    let mut style = (*ctx.style()).clone();
    let mut v = if std::ptr::eq(p, &LIGHT) { egui::Visuals::light() } else { egui::Visuals::dark() };
    v.window_fill = p.bg;
    v.panel_fill = p.bg;
    v.extreme_bg_color = p.field;
    v.faint_bg_color = p.stone;
    v.code_bg_color = p.bg;
    v.hyperlink_color = p.ember_ink;
    v.warn_fg_color = p.warn;
    v.error_fg_color = p.warn;
    v.selection.bg_fill = p.sel;
    v.selection.stroke = egui::Stroke::new(1.0, p.ember_ink);
    for widget in [
        &mut v.widgets.noninteractive,
        &mut v.widgets.inactive,
        &mut v.widgets.hovered,
        &mut v.widgets.active,
        &mut v.widgets.open,
    ] {
        widget.corner_radius = egui::CornerRadius::same(8);
        widget.fg_stroke.color = p.text;
        widget.bg_stroke = egui::Stroke::new(1.0, p.line2);
    }
    v.widgets.noninteractive.bg_fill = p.stone;
    v.widgets.noninteractive.fg_stroke.color = p.text2;
    v.widgets.inactive.bg_fill = p.stone2;
    v.widgets.inactive.weak_bg_fill = p.stone2;
    v.widgets.hovered.bg_fill = p.stone3;
    v.widgets.hovered.weak_bg_fill = p.stone3;
    v.widgets.active.bg_fill = p.ember;
    v.widgets.active.weak_bg_fill = p.ember;
    v.widgets.active.fg_stroke.color = p.on_ember;
    v.widgets.open.bg_fill = p.stone2;
    style.visuals = v;
    style.spacing.item_spacing = egui::vec2(8.0, 6.0);
    style.spacing.button_padding = egui::vec2(12.0, 6.0);
    ctx.set_style(style);
}

/// System fonts that cover accented Latin and CJK, loaded at runtime so the exe does not
/// carry a multi-megabyte font. Missing files are skipped; the bundled fonts stay first.
fn fallback_font_candidates() -> Vec<(PathBuf, u32)> {
    let mut out: Vec<(PathBuf, u32)> = Vec::new();
    if cfg!(windows) {
        let windir = std::env::var_os("WINDIR").map(PathBuf::from).unwrap_or_else(|| PathBuf::from("C:\\Windows"));
        let fonts = windir.join("Fonts");
        for name in ["segoeui.ttf", "arial.ttf", "YuGothM.ttc", "YuGothR.ttc", "meiryo.ttc", "msgothic.ttc", "msyh.ttc", "malgun.ttf", "seguisym.ttf"] {
            out.push((fonts.join(name), 0));
        }
    } else if cfg!(target_os = "macos") {
        for p in [
            "/System/Library/Fonts/Supplemental/Arial Unicode.ttf",
            "/Library/Fonts/Arial Unicode.ttf",
            "/System/Library/Fonts/Hiragino Sans GB.ttc",
            "/System/Library/Fonts/Supplemental/Songti.ttc",
            "/System/Library/Fonts/AppleSDGothicNeo.ttc",
        ] {
            out.push((PathBuf::from(p), 0));
        }
    }
    // Linux, and a fallback for Wine prefixes or Macs without the fonts above.
    let mut dirs = vec![PathBuf::from("/usr/share/fonts"), PathBuf::from("/usr/local/share/fonts")];
    if let Some(home) = std::env::var_os("HOME") {
        dirs.push(PathBuf::from(home).join(".local/share/fonts"));
    }
    let mut found: Vec<PathBuf> = Vec::new();
    for d in dirs {
        collect_fonts(&d, 0, &mut found);
    }
    found.sort();
    let wanted = ["dejavusans.ttf", "notosans-regular.ttf", "liberationsans-regular.ttf", "notosanscjk-regular.ttc"];
    for w in wanted {
        for p in &found {
            if p.file_name().map(|n| n.to_string_lossy().to_lowercase()).as_deref() == Some(w) {
                out.push((p.clone(), 0));
            }
        }
    }
    // Variable Noto Sans (some distributions ship NotoSans-VariableFont_wdth,wght.ttf).
    for p in &found {
        let n = p.file_name().map(|n| n.to_string_lossy().to_lowercase()).unwrap_or_default();
        if n.starts_with("notosans-variablefont") {
            out.push((p.clone(), 0));
        }
    }
    out
}

fn collect_fonts(dir: &Path, depth: usize, out: &mut Vec<PathBuf>) {
    if depth > 4 {
        return;
    }
    let Ok(rd) = std::fs::read_dir(dir) else { return };
    for e in rd.flatten() {
        let p = e.path();
        if p.is_dir() {
            collect_fonts(&p, depth + 1, out);
        } else {
            out.push(p);
        }
    }
}

fn install_fallback_fonts(ctx: &egui::Context) {
    let mut fonts = egui::FontDefinitions::default();
    let mut added = 0;
    for (i, (path, index)) in fallback_font_candidates().into_iter().enumerate() {
        let Ok(bytes) = std::fs::read(&path) else { continue };
        if bytes.len() < 1024 {
            continue;
        }
        let name = format!("keystone-fallback-{i}");
        let mut data = egui::FontData::from_owned(bytes);
        data.index = index;
        fonts.font_data.insert(name.clone(), std::sync::Arc::new(data));
        for family in [egui::FontFamily::Proportional, egui::FontFamily::Monospace] {
            if let Some(list) = fonts.families.get_mut(&family) {
                list.push(name.clone());
            }
        }
        added += 1;
    }
    if added > 0 {
        ctx.set_fonts(fonts);
    }
}

impl InstallerApp {
    fn new(
        installer: Installer,
        env: Env,
        javas: Vec<JavaFound>,
        logo: Option<egui::TextureHandle>,
        logo_dark: Option<egui::TextureHandle>,
        light: bool,
        theme_pinned: bool,
    ) -> Self {
        let server = env.home.join("keystone-server").display().to_string();
        let mc = default_minecraft_dir(&env).display().to_string();
        let mut app = Self {
            installer,
            env,
            javas,
            page: Page::Form,
            tab: 0,
            radio: 0,
            client_dir: mc,
            server_dir: server,
            profile: true,
            client_example: false,
            client_py: false,
            server_example: false,
            server_py: false,
            log_lines: Vec::new(),
            progress: 0,
            busy: false,
            done_title: String::new(),
            done_steps: String::new(),
            done_folder: String::new(),
            logo,
            logo_dark,
            light,
            theme_pinned,
            saw_system: theme_pinned || light,
            applied_light: light,
            shared: Arc::new(Shared { lines: Mutex::new(Vec::new()), done: Mutex::new(None) }),
            error: None,
        };
        app.apply_shot();
        app
    }

    /// Screenshot aid. `KEYSTONE_INSTALLER_SHOT=server` or `=success` opens that page.
    fn apply_shot(&mut self) {
        match std::env::var("KEYSTONE_INSTALLER_SHOT").ok().as_deref() {
            Some("server") => self.tab = 1,
            Some("success") => {
                self.log_lines = vec![
                    format!("Keystone {} for Minecraft {}", self.installer.version, self.installer.minecraft),
                    "Wrote a version json and a long path that must wrap, not end in an ellipsis: /home/example/.minecraft/libraries/dev/keystone/local/keystone-loader/0.1.0-SNAPSHOT/keystone-loader-0.1.0-SNAPSHOT.jar".into(),
                ];
                let folder = self.env.home.join(".minecraft").display().to_string();
                self.show_success(folder);
            }
            _ => {}
        }
    }

    fn target_name(&self) -> &'static str {
        if self.tab == 1 {
            "server"
        } else if self.radio == 1 {
            "prism"
        } else if self.radio == 2 {
            "zip"
        } else {
            "official"
        }
    }

    fn apply_target_paths(&mut self) {
        if self.tab != 0 {
            return;
        }
        self.client_dir = match self.radio {
            1 => default_prism_dir(&self.env).display().to_string(),
            2 => self
                .env
                .home
                .join("Desktop")
                .join(format!("Keystone-{}-prism.zip", self.installer.minecraft))
                .display()
                .to_string(),
            _ => default_minecraft_dir(&self.env).display().to_string(),
        };
    }

    fn dir_text(&mut self) -> &mut String {
        if self.tab == 1 {
            &mut self.server_dir
        } else {
            &mut self.client_dir
        }
    }

    fn pump(&mut self, ctx: &egui::Context) {
        let lines: Vec<String> = std::mem::take(&mut *self.shared.lines.lock().unwrap());
        if !lines.is_empty() {
            self.log_lines.extend(lines);
        }
        let result = self.shared.done.lock().unwrap().take();
        if let Some(result) = result {
            self.busy = false;
            match result {
                Ok(folder) => {
                    self.progress = 100;
                    self.show_success(folder);
                }
                Err(e) => {
                    self.progress = 0;
                    self.log_lines.push(format!("Install failed: {e}"));
                    self.error = Some(format!("{e}\n\nLog: {}", log_path().display()));
                }
            }
        }
        if self.busy {
            ctx.request_repaint_after(Duration::from_millis(50));
        }
    }

    fn show_success(&mut self, folder: String) {
        let mc = self.installer.minecraft.clone();
        let java = self.installer.java();
        let (title, steps) = match self.target_name() {
            "official" => (
                "Keystone is installed in the Minecraft Launcher".to_string(),
                format!(
                    "1. Open the Minecraft Launcher.\n2. Choose the \"Keystone {mc}\" installation and press Play.\n3. Put mods (.jar) in {}\n4. Click \"Mods\" on the title screen to see what's loaded.",
                    PathBuf::from(&folder).join("mods").display()
                ),
            ),
            "prism" => {
                let name = PathBuf::from(&folder)
                    .file_name()
                    .map(|s| s.to_string_lossy().into_owned())
                    .unwrap_or_default();
                (
                    "Prism instance created".to_string(),
                    format!(
                        "1. Open Prism Launcher (or press F5 if it's already open).\n2. Launch the \"{name}\" instance. Prism needs Java {java} for it.\n3. Put mods (.jar) in {}",
                        PathBuf::from(&folder).join("minecraft").join("mods").display()
                    ),
                )
            }
            "zip" => (
                "Prism instance zip saved".to_string(),
                format!(
                    "1. In Prism Launcher: Add Instance > Import.\n2. Choose {}\n3. Launch the \"Keystone {mc}\" instance (needs Java {java}).",
                    self.client_dir
                ),
            ),
            _ => (
                "Server ready".to_string(),
                format!(
                    "1. Open {folder}\n2. Run start.bat (Java {java} must be installed).\n3. Accept the EULA in eula.txt, then run start.bat again.\n4. Put mods (.jar) in {}",
                    PathBuf::from(&folder).join("mods").display()
                ),
            ),
        };
        self.done_title = title;
        self.done_steps = steps;
        self.done_folder = folder;
        self.page = Page::Done;
    }

    fn start_install(&mut self) {
        if self.busy {
            return;
        }
        let target = self.target_name();
        let (dir, example, py, profile) = if target == "server" {
            (self.server_dir.clone(), self.server_example, self.server_py, self.profile)
        } else {
            (self.client_dir.clone(), self.client_example, self.client_py, self.profile)
        };
        self.log_lines.clear();
        self.busy = true;
        self.progress = -1;
        logutil::log(&format!("install target={target} dir={dir} example={example} profile={profile}"));
        *self.shared.done.lock().unwrap() = None;
        let mut inst = self.installer.clone();
        inst.include_example = example;
        inst.include_python_example = py;
        let shared_log = Arc::clone(&self.shared);
        inst.set_log(move |s: &str| {
            logutil::log(s);
            shared_log.lines.lock().unwrap().push(s.to_string());
        });
        let shared_done = Arc::clone(&self.shared);
        std::thread::spawn(move || {
            let outcome = std::panic::catch_unwind(std::panic::AssertUnwindSafe(|| run_install(&inst, target, &dir, profile)));
            let result = match outcome {
                Ok(r) => r,
                Err(p) => {
                    let msg = logutil::panic_message(p);
                    logutil::log(&format!("panic: {msg}"));
                    Err(format!("internal error: {msg} (see {})", log_path().display()))
                }
            };
            if let Err(ref e) = result {
                logutil::log(&format!("install failed: {e}"));
            }
            *shared_done.done.lock().unwrap() = Some(result);
        });
    }
}

impl eframe::App for InstallerApp {
    fn clear_color(&self, _visuals: &egui::Visuals) -> [f32; 4] {
        let c = self.p().bg;
        [c.r() as f32 / 255.0, c.g() as f32 / 255.0, c.b() as f32 / 255.0, 1.0]
    }

    fn update(&mut self, ctx: &egui::Context, _frame: &mut eframe::Frame) {
        self.follow_system(ctx);
        if self.applied_light != self.light {
            apply_style(ctx, self.p());
            self.applied_light = self.light;
            if let Some(icon) = window_icon_for(self.light) {
                ctx.send_viewport_cmd(egui::ViewportCommand::Icon(Some(std::sync::Arc::new(icon))));
            }
        }
        self.pump(ctx);
        let ember = self.p().ember;
        egui::CentralPanel::default().show(ctx, |ui| {
            let rect = ui.max_rect();
            ui.painter().rect_filled(egui::Rect::from_min_size(rect.min, egui::vec2(rect.width(), 3.0)), 0.0, ember);
            ui.add_space(6.0);
            self.header(ui);
            ui.add_space(8.0);
            if self.page == Page::Done {
                self.success_body(ui);
            } else {
                self.form_body(ui);
            }
        });
        if let Some(text) = self.error.take() {
            rfd::MessageDialog::new()
                .set_title("Install failed")
                .set_description(&text)
                .set_level(rfd::MessageLevel::Error)
                .show();
        }
    }
}

impl InstallerApp {
    fn p(&self) -> &'static Palette {
        palette(self.light)
    }

    fn follow_system(&mut self, ctx: &egui::Context) {
        if self.theme_pinned || self.saw_system {
            return;
        }
        if let Some(theme) = ctx.system_theme() {
            self.light = theme == egui::Theme::Light;
            self.saw_system = true;
        }
    }

    fn header(&mut self, ui: &mut egui::Ui) {
        let p = self.p();
        ui.horizontal(|ui| {
            let logo = if self.light { &self.logo_dark } else { &self.logo };
            if let Some(logo) = logo {
                ui.image((logo.id(), egui::vec2(44.0, 44.0)));
            }
            ui.vertical(|ui| {
                ui.label(egui::RichText::new("Keystone Installer").heading().color(p.text).strong());
                ui.label(
                    egui::RichText::new(format!("Mod loader for Minecraft  ·  Keystone {}", self.installer.version))
                        .small()
                        .color(p.muted),
                );
            });
            ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                let (label, tip) = if self.light {
                    ("Dark", "Switch to the dark theme")
                } else {
                    ("Light", "Switch to the light theme")
                };
                let button = egui::Button::new(egui::RichText::new(label).color(p.text))
                    .fill(p.stone2)
                    .stroke(egui::Stroke::new(1.0, p.line2));
                if ui.add(button).on_hover_text(tip).clicked() {
                    self.light = !self.light;
                    self.theme_pinned = true;
                }
            });
        });
    }

    fn form_body(&mut self, ui: &mut egui::Ui) {
        self.version_row(ui);
        ui.add_space(4.0);
        self.tabs(ui);
        ui.add_space(4.0);
        self.card(ui);
        ui.add_space(4.0);
        self.java_line(ui);
        ui.add_space(6.0);
        let log_h = (ui.available_height() - 44.0).max(72.0);
        self.log_view(ui, log_h);
        ui.add_space(6.0);
        self.install_row(ui);
    }

    fn version_row(&mut self, ui: &mut egui::Ui) {
        let p = self.p();
        ui.horizontal(|ui| {
            ui.label(egui::RichText::new("Minecraft version").color(p.text2));
            ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                let selected = self.installer.minecraft.clone();
                let versions = self.installer.supported.clone();
                let mut picked = None;
                egui::ComboBox::from_id_salt("minecraft-version")
                    .width(180.0)
                    .selected_text(egui::RichText::new(&selected).color(p.text))
                    .show_ui(ui, |ui| {
                        for mc in &versions {
                            if ui.selectable_label(mc == &selected, mc).clicked() {
                                picked = Some(mc.clone());
                            }
                        }
                    });
                if let Some(mc) = picked {
                    let _ = self.installer.select(&mc);
                    self.apply_target_paths();
                }
            });
        });
    }

    fn tabs(&mut self, ui: &mut egui::Ui) {
        let p = self.p();
        ui.horizontal(|ui| {
            let w = (ui.available_width() - 8.0) / 2.0;
            if tab_button(ui, "Client", self.tab == 0, w, p) && !self.busy {
                self.tab = 0;
            }
            if tab_button(ui, "Server", self.tab == 1, w, p) && !self.busy {
                self.tab = 1;
            }
        });
    }

    fn card(&mut self, ui: &mut egui::Ui) {
        let busy = self.busy;
        let p = self.p();
        egui::Frame::new()
            .fill(p.stone)
            .stroke(egui::Stroke::new(1.0, p.line))
            .corner_radius(egui::CornerRadius::same(12))
            .inner_margin(egui::Margin::same(16))
            .show(ui, |ui| {
                ui.add_enabled_ui(!busy, |ui| {
                    if self.tab == 0 {
                        kicker(ui, "LAUNCHER", p);
                        let prev = self.radio;
                        ui.radio_value(&mut self.radio, 0, "Minecraft Launcher (official)");
                        ui.radio_value(&mut self.radio, 1, "Prism Launcher: create an instance");
                        ui.radio_value(&mut self.radio, 2, "Prism Launcher: save an instance zip to import");
                        if self.radio != prev {
                            self.apply_target_paths();
                        }
                        ui.add_space(6.0);
                    }
                    kicker(ui, if self.tab == 0 { "FOLDER" } else { "SERVER FOLDER" }, p);
                    let mut browse_clicked = false;
                    ui.horizontal(|ui| {
                        let width = (ui.available_width() - 104.0).max(40.0);
                        let text = self.dir_text();
                        ui.add_sized([width, 32.0], egui::TextEdit::singleline(text));
                        browse_clicked = ui.add_sized([96.0, 32.0], egui::Button::new("Browse…")).clicked();
                    });
                    if browse_clicked {
                        let tab = self.tab;
                        let radio = self.radio;
                        let current = if tab == 1 { self.server_dir.clone() } else { self.client_dir.clone() };
                        if let Some(path) = browse_path(tab, radio, &current) {
                            if tab == 1 {
                                self.server_dir = path;
                            } else {
                                self.client_dir = path;
                            }
                        }
                    }
                    let (tone, msg) = detect(self);
                    if !msg.is_empty() {
                        ui.label(egui::RichText::new(msg).small().color(tone_color(tone, p)));
                    }
                    if self.tab == 1 {
                        ui.label(
                            egui::RichText::new(
                                "Downloads the official server from Mojang (SHA-1 checked) and writes start.bat / start.sh.\nOn first start, accept the Minecraft EULA in eula.txt.",
                            )
                            .small()
                            .color(p.muted),
                        );
                    }
                    ui.add_space(4.0);
                    if self.tab == 0 {
                        ui.add_enabled_ui(self.radio == 0, |ui| {
                            square_checkbox(ui, &mut self.profile, "Create a launcher profile");
                        });
                        square_checkbox(ui, &mut self.client_example, "Include the example mods Glow Berries and Starloom");
                        square_checkbox(ui,
                            &mut self.client_py,
                            "Include the Python example mods Python Berries and Starloom (Python) (downloads ~200 MB on first start)",
                        );
                    } else {
                        square_checkbox(ui, &mut self.server_example, "Include the example mods Glow Berries and Starloom");
                        square_checkbox(ui,
                            &mut self.server_py,
                            "Include the Python example mods Python Berries and Starloom (Python) (downloads ~200 MB on first start)",
                        );
                    }
                });
            });
    }

    fn java_line(&self, ui: &mut egui::Ui) {
        let (tone, msg) = java_status(self);
        ui.label(egui::RichText::new(msg).small().color(tone_color(tone, self.p())));
    }

    fn install_row(&mut self, ui: &mut egui::Ui) {
        ui.horizontal(|ui| {
            let bar_w = (ui.available_width() - 128.0).max(40.0);
            let (rect, _) = ui.allocate_exact_size(egui::vec2(bar_w, 8.0), egui::Sense::hover());
            let p = self.p();
            paint_progress(ui, rect, self.progress, p);
            let label = if self.busy { "Installing…" } else { "Install" };
            let button = egui::Button::new(egui::RichText::new(label).strong().color(p.on_ember)).fill(p.ember);
            if ui.add_enabled(!self.busy, button).clicked() {
                self.start_install();
            }
        });
    }

    fn success_body(&mut self, ui: &mut egui::Ui) {
        let p = self.p();
        ui.label(egui::RichText::new(&self.done_title).heading().color(p.ok).strong());
        ui.add_space(6.0);
        ui.label(egui::RichText::new(&self.done_steps).color(p.text2));
        ui.add_space(8.0);
        kicker(ui, "INSTALL LOG", p);
        let log_h = (ui.available_height() - 52.0).max(80.0);
        self.log_view(ui, log_h);
        ui.add_space(8.0);
        ui.horizontal(|ui| {
            if ui.button("Open folder").clicked() {
                open_folder(&self.done_folder);
            }
            if ui.button("Install another").clicked() {
                self.page = Page::Form;
                self.progress = 0;
                self.log_lines.clear();
            }
            let close = egui::Button::new(egui::RichText::new("Close").strong().color(p.on_ember)).fill(p.ember);
            if ui.add(close).clicked() {
                ui.ctx().send_viewport_cmd(egui::ViewportCommand::Close);
            }
        });
    }

    fn log_view(&self, ui: &mut egui::Ui, height: f32) {
        let p = self.p();
        egui::Frame::new()
            .fill(p.bg)
            .stroke(egui::Stroke::new(1.0, p.line))
            .corner_radius(egui::CornerRadius::same(8))
            .inner_margin(egui::Margin::same(8))
            .show(ui, |ui| {
                ui.set_min_height(height - 16.0);
                ui.set_max_height(height - 16.0);
                egui::ScrollArea::vertical().stick_to_bottom(true).auto_shrink([false, false]).show(ui, |ui| {
                    if self.log_lines.is_empty() {
                        ui.label(egui::RichText::new("Progress will show up here.").monospace().color(p.muted));
                    } else {
                        for line in &self.log_lines {
                            log_line(ui, line, p);
                        }
                    }
                });
            });
    }
}

/// Checkbox with a small corner radius. The shared style rounds every widget by 8 px, which
/// turns the ~16 px checkbox into a circle that looks like a radio button.
fn square_checkbox(ui: &mut egui::Ui, value: &mut bool, text: impl Into<egui::WidgetText>) -> egui::Response {
    ui.scope(|ui| {
        let v = ui.visuals_mut();
        for w in [
            &mut v.widgets.noninteractive,
            &mut v.widgets.inactive,
            &mut v.widgets.hovered,
            &mut v.widgets.active,
            &mut v.widgets.open,
        ] {
            w.corner_radius = egui::CornerRadius::same(3);
        }
        ui.checkbox(value, text)
    })
    .inner
}

/// Splits a log line into pieces that may start a new row: after a space, a path separator,
/// a dash or other punctuation, or between CJK characters. A piece is kept whole when it fits.
fn wrap_pieces(line: &str) -> Vec<String> {
    let chars: Vec<char> = line.chars().collect();
    let mut pieces = Vec::new();
    let mut cur = String::new();
    for (i, &c) in chars.iter().enumerate() {
        cur.push(c);
        let sep = c.is_whitespace() || matches!(c, '/' | '\\' | '-' | '_' | '.' | ',' | ';' | ':' | '=');
        let cjk_here = is_cjk_char(c);
        let next_cjk = chars.get(i + 1).map(|&n| is_cjk_char(n)).unwrap_or(false);
        if sep || cjk_here || next_cjk {
            pieces.push(std::mem::take(&mut cur));
        }
    }
    if !cur.is_empty() {
        pieces.push(cur);
    }
    pieces
}

fn is_cjk_char(c: char) -> bool {
    matches!(c as u32, 0x2E80..=0x9FFF | 0xAC00..=0xD7AF | 0xF900..=0xFAFF | 0xFF00..=0xFFEF | 0x20000..=0x3134F)
}

/// Wraps a log line at word and path boundaries. Only a single piece wider than the row
/// (a very long file name, say) is broken inside.
fn wrap_log_line(ui: &egui::Ui, line: &str, font: &egui::FontId, max_width: f32) -> Vec<String> {
    let width = |t: &str| ui.ctx().fonts(|f| f.layout_no_wrap(t.to_owned(), font.clone(), egui::Color32::WHITE).size().x);
    let mut rows: Vec<String> = Vec::new();
    let mut row = String::new();
    for piece in wrap_pieces(line) {
        if !row.is_empty() && width(&(row.clone() + piece.trim_end())) > max_width {
            rows.push(row.trim_end().to_owned());
            row.clear();
        }
        if row.is_empty() && width(piece.trim_end()) > max_width {
            // One piece is wider than the row: break it between characters.
            for c in piece.chars() {
                if !row.is_empty() && width(&(row.clone() + &c.to_string())) > max_width {
                    rows.push(std::mem::take(&mut row));
                }
                row.push(c);
            }
            continue;
        }
        row.push_str(&piece);
    }
    if !row.trim_end().is_empty() || rows.is_empty() {
        rows.push(row.trim_end().to_owned());
    }
    rows
}

fn log_line(ui: &mut egui::Ui, line: &str, p: &Palette) {
    let font = egui::FontId::monospace(13.0);
    let max_width = ui.available_width();
    let rows = wrap_log_line(ui, line, &font, max_width);
    ui.vertical(|ui| {
        ui.spacing_mut().item_spacing.y = 0.0;
        for row in rows {
            ui.label(egui::RichText::new(row).font(font.clone()).color(p.text2));
        }
    });
}

fn kicker(ui: &mut egui::Ui, text: &str, p: &Palette) {
    ui.label(egui::RichText::new(text).small().strong().color(p.ember_ink));
}

fn tab_button(ui: &mut egui::Ui, label: &str, active: bool, width: f32, p: &Palette) -> bool {
    let color = if active { p.ember_ink } else { p.muted };
    let response = ui.add_sized([width, 32.0], egui::Button::new(egui::RichText::new(label).strong().color(color)).fill(p.bg).stroke(egui::Stroke::NONE));
    let underline = if active { p.ember_ink } else { p.line };
    let rect = response.rect;
    ui.painter().hline(rect.x_range(), rect.bottom(), egui::Stroke::new(2.0, underline));
    response.clicked()
}

fn paint_progress(ui: &egui::Ui, rect: egui::Rect, progress: i32, p: &Palette) {
    let painter = ui.painter();
    painter.rect_filled(rect, egui::CornerRadius::same(4), p.stone3);
    if progress < 0 {
        let t = ui.input(|i| i.time) as f32;
        let span = rect.width() * 0.35;
        let travel = (rect.width() + span).max(1.0);
        let x = rect.left() - span + (t * 140.0) % travel;
        let bar = egui::Rect::from_min_size(egui::pos2(x, rect.top()), egui::vec2(span, rect.height()));
        painter.rect_filled(bar.intersect(rect), egui::CornerRadius::same(4), p.ember);
    } else if progress > 0 {
        let w = rect.width() * (progress as f32 / 100.0);
        if w > 0.0 {
            let bar = egui::Rect::from_min_size(rect.min, egui::vec2(w, rect.height()));
            painter.rect_filled(bar, egui::CornerRadius::same(4), p.ember);
        }
    }
}

#[derive(Clone, Copy)]
enum Tone {
    Ok,
    Warn,
    Note,
}

fn tone_color(t: Tone, p: &Palette) -> egui::Color32 {
    match t {
        Tone::Ok => p.ok,
        Tone::Warn => p.warn,
        Tone::Note => p.muted,
    }
}

fn detect(app: &InstallerApp) -> (Tone, String) {
    let d = if app.tab == 1 { &app.server_dir } else { &app.client_dir };
    if app.tab == 0 && app.radio == 2 {
        return (Tone::Note, "The zip can be imported in Prism: Add Instance > Import.".into());
    }
    if app.tab == 0 && app.radio == 1 {
        if is_dir(&PathBuf::from(d).join("instances")) {
            return (Tone::Ok, "Prism Launcher data folder found.".into());
        }
        return (Tone::Warn, "Prism Launcher not found here. Start Prism once, or browse to its data folder.".into());
    }
    if app.tab == 1 {
        return (Tone::Note, String::new());
    }
    if is_file(&PathBuf::from(d).join("launcher_profiles.json")) {
        (Tone::Ok, "Minecraft Launcher folder found.".into())
    } else {
        (Tone::Warn, "No Minecraft Launcher here yet. Start the launcher once, or browse to your .minecraft folder.".into())
    }
}

fn java_status(app: &InstallerApp) -> (Tone, String) {
    let need = app.installer.java();
    if let Some(best) = app.javas.iter().find(|j| j.major >= need) {
        return (Tone::Ok, format!("Java {} found: {}", best.major, best.home.display()));
    }
    if app.tab == 0 && app.radio == 0 {
        return (Tone::Note, format!("No Java {need} found. That's fine for the Minecraft Launcher, which brings its own Java."));
    }
    if app.tab == 0 {
        return (
            Tone::Warn,
            format!(
                "Warning: Java {need} not found. Minecraft {} needs Java {need}: install it from adoptium.net (or let Prism download it).",
                app.installer.minecraft
            ),
        );
    }
    (
        Tone::Warn,
        format!(
            "Warning: Java {need} not found. Minecraft {} needs Java {need} to run the server: install it from adoptium.net.",
            app.installer.minecraft
        ),
    )
}

fn run_install(inst: &Installer, target: &str, dir: &str, profile: bool) -> Result<String, String> {
    let path = PathBuf::from(dir);
    match target {
        "official" => {
            inst.install_official(&path, profile)?;
            Ok(dir.to_string())
        }
        "prism" => Ok(inst.install_prism(&path)?.display().to_string()),
        "zip" => {
            inst.export_prism_zip(&path)?;
            Ok(path.parent().filter(|p| !p.as_os_str().is_empty()).unwrap_or(Path::new(".")).display().to_string())
        }
        _ => {
            inst.install_server(&path, false)?;
            Ok(dir.to_string())
        }
    }
}

fn browse_path(tab: usize, radio: usize, current: &str) -> Option<String> {
    if tab == 0 && radio == 2 {
        save_zip(current)
    } else {
        let title = if tab == 1 { "Choose the server folder" } else { "Choose the folder" };
        browse_folder(current, title)
    }
}

fn browse_folder(initial: &str, title: &str) -> Option<String> {
    let mut dialog = rfd::FileDialog::new().set_title(title);
    dialog = with_start(dialog, initial);
    dialog.pick_folder().map(|p| p.display().to_string())
}

fn save_zip(current: &str) -> Option<String> {
    let path = PathBuf::from(current);
    let mut dialog = rfd::FileDialog::new().set_title("Save the Prism instance zip").add_filter("Zip files", &["zip"]);
    if let Some(name) = path.file_name() {
        dialog = dialog.set_file_name(name.to_string_lossy());
    }
    if let Some(parent) = path.parent().filter(|p| !p.as_os_str().is_empty()) {
        dialog = dialog.set_directory(parent);
    }
    let mut picked = dialog.save_file()?.display().to_string();
    if !picked.to_lowercase().ends_with(".zip") {
        picked.push_str(".zip");
    }
    Some(picked)
}

fn with_start(dialog: rfd::FileDialog, initial: &str) -> rfd::FileDialog {
    let path = PathBuf::from(initial);
    if path.is_dir() {
        dialog.set_directory(&path)
    } else if let Some(parent) = path.parent().filter(|p| !p.as_os_str().is_empty() && p.is_dir()) {
        dialog.set_directory(parent)
    } else {
        dialog
    }
}

fn open_folder(dir: &str) {
    if dir.is_empty() {
        return;
    }
    #[cfg(windows)]
    let mut cmd = std::process::Command::new("explorer");
    #[cfg(target_os = "macos")]
    let mut cmd = std::process::Command::new("open");
    #[cfg(all(unix, not(target_os = "macos")))]
    let mut cmd = std::process::Command::new("xdg-open");
    let _ = cmd.arg(dir).spawn();
}

fn window_icon() -> Option<egui::IconData> {
    window_icon_for(false)
}

fn window_icon_for(light: bool) -> Option<egui::IconData> {
    let owned;
    let bytes: &[u8] = if light {
        include_bytes!("../../brand/keystone-symbol-dark-256.png")
    } else {
        owned = embedded_logo();
        &owned
    };
    let (w, h, rgba) = decode_png(bytes)?;
    // A 256px icon is about 256 KB of CARDINALs, which some X servers reject.
    // 128px is enough for a title bar, a taskbar and the macOS dock.
    let (width, height, rgba) = if w > 128 || h > 128 {
        (128, 128, downsample(&rgba, w, h, 128, 128))
    } else {
        (w, h, rgba)
    };
    Some(egui::IconData { rgba, width, height })
}

fn downsample(src: &[u8], sw: u32, sh: u32, dw: u32, dh: u32) -> Vec<u8> {
    let mut out = vec![0u8; (dw * dh * 4) as usize];
    if sw == 0 || sh == 0 {
        return out;
    }
    for y in 0..dh {
        for x in 0..dw {
            let sx = x * sw / dw;
            let sy = y * sh / dh;
            let si = ((sy * sw + sx) * 4) as usize;
            let di = ((y * dw + x) * 4) as usize;
            if si + 4 <= src.len() {
                out[di..di + 4].copy_from_slice(&src[si..si + 4]);
            }
        }
    }
    out
}

fn load_logo_texture(ctx: &egui::Context, name: &str, bytes: &[u8]) -> Option<egui::TextureHandle> {
    let (w, h, rgba) = decode_png(bytes)?;
    let image = egui::ColorImage::from_rgba_unmultiplied([w as usize, h as usize], &rgba);
    Some(ctx.load_texture(name, image, egui::TextureOptions::LINEAR))
}

fn embedded_logo() -> Vec<u8> {
    crate::core::res("logo.png").unwrap_or_default()
}

fn decode_png(bytes: &[u8]) -> Option<(u32, u32, Vec<u8>)> {
    if bytes.is_empty() {
        return None;
    }
    let mut decoder = png::Decoder::new(std::io::Cursor::new(bytes));
    decoder.set_transformations(png::Transformations::EXPAND | png::Transformations::STRIP_16);
    let mut reader = decoder.read_info().ok()?;
    let mut buf = vec![0; reader.output_buffer_size()];
    let info = reader.next_frame(&mut buf).ok()?;
    buf.truncate(info.buffer_size());
    let rgba = match info.color_type {
        png::ColorType::Rgba => buf,
        png::ColorType::Rgb => {
            let mut out = Vec::with_capacity(buf.len() / 3 * 4);
            for px in buf.chunks_exact(3) {
                out.extend_from_slice(&[px[0], px[1], px[2], 255]);
            }
            out
        }
        _ => return None,
    };
    Some((info.width, info.height, rgba))
}
