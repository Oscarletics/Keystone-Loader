//! Dark Win32 installer window. Colours follow the Keystone site (stone + ember):
//! background #0b0d11, cards #161a22, text #eceef2, accent #ffab40.
//! The install runs on a worker thread and reports back with posted messages.

use std::path::{Path, PathBuf};
use std::sync::{Arc, Mutex};
use std::thread::JoinHandle;

use windows_sys::Win32::Foundation::*;
use windows_sys::Win32::Graphics::Gdi::*;
use windows_sys::Win32::Storage::FileSystem::*;
use windows_sys::Win32::System::Com::*;
use windows_sys::Win32::System::Console::*;
use windows_sys::Win32::System::DataExchange::*;
use windows_sys::Win32::System::LibraryLoader::*;
use windows_sys::Win32::System::Memory::*;
use windows_sys::Win32::UI::Controls::*;
use windows_sys::Win32::UI::Controls::Dialogs::*;
use windows_sys::Win32::UI::Input::KeyboardAndMouse::*;
use windows_sys::Win32::UI::Shell::*;
use windows_sys::Win32::System::Ole::CF_UNICODETEXT;
use windows_sys::Win32::UI::WindowsAndMessaging::*;
use windows_sys::core::PCWSTR;

use crate::core::Installer;
use crate::logutil::{self, log_path};
use crate::paths::{default_minecraft_dir, default_prism_dir, find_java, is_dir, is_file, system_env, Env, JavaFound};

const WM_APP_LOG: u32 = WM_APP + 1;
const WM_APP_DONE: u32 = WM_APP + 2;
const TIMER_ID: usize = 1;

const fn rgb(r: u8, g: u8, b: u8) -> u32 {
    (r as u32) | ((g as u32) << 8) | ((b as u32) << 16)
}

mod col {
    use super::rgb;
    pub const BG: u32 = rgb(0x0b, 0x0d, 0x11);
    pub const STONE: u32 = rgb(0x16, 0x1a, 0x22);
    pub const STONE2: u32 = rgb(0x1d, 0x22, 0x2c);
    pub const STONE3: u32 = rgb(0x26, 0x2c, 0x38);
    pub const LINE: u32 = rgb(0x2a, 0x30, 0x3c);
    pub const LINE2: u32 = rgb(0x3b, 0x43, 0x52);
    pub const TEXT: u32 = rgb(0xec, 0xee, 0xf2);
    pub const TEXT2: u32 = rgb(0xc4, 0xca, 0xd6);
    pub const MUTED: u32 = rgb(0x98, 0xa2, 0xb3);
    pub const EMBER: u32 = rgb(0xff, 0xab, 0x40);
    pub const EMBER_HOT: u32 = rgb(0xff, 0xbe, 0x5c);
    pub const EMBER_DEEP: u32 = rgb(0xb9, 0x65, 0x0c);
    pub const ON_EMBER: u32 = rgb(0x1a, 0x12, 0x05);
    pub const OK: u32 = rgb(0x7d, 0xdb, 0x94);
    pub const WARN: u32 = rgb(0xff, 0xd1, 0x66);
    pub const ICE: u32 = rgb(0x62, 0xd6, 0xe4);
    pub const SEL: u32 = rgb(0x1a, 0x3c, 0x44);
}

#[derive(Clone, Copy)]
struct R {
    x: i32,
    y: i32,
    w: i32,
    h: i32,
}

impl R {
    fn contains(self, x: i32, y: i32) -> bool {
        x >= self.x && y >= self.y && x < self.x + self.w && y < self.y + self.h
    }
    fn to_rect(self) -> RECT {
        RECT { left: self.x, top: self.y, right: self.x + self.w, bottom: self.y + self.h }
    }
}

#[derive(Clone, Copy, PartialEq)]
enum Page {
    Form,
    Done,
}

#[derive(Clone, Copy, PartialEq)]
enum Hit {
    None,
    Tab(usize),
    Version,
    Drop(usize),
    Radio(usize),
    Edit,
    Browse,
    Check(usize),
    Install,
    Open,
    Another,
    Close,
}

#[derive(Clone, Copy, PartialEq)]
enum Focus {
    None,
    Version,
    Radio(usize),
    Edit,
    Browse,
    Check(usize),
    Install,
    Open,
    Another,
    Close,
}

struct Field {
    text: String,
    cursor: usize,
    anchor: usize,
    scroll: i32,
}

impl Field {
    fn new(text: impl Into<String>) -> Self {
        let text = text.into();
        let n = text.chars().count();
        Self { text, cursor: n, anchor: n, scroll: 0 }
    }
    fn set(&mut self, text: impl Into<String>) {
        *self = Self::new(text);
    }
    fn chars(&self) -> Vec<char> {
        self.text.chars().collect()
    }
    fn remove_selection(&mut self) -> bool {
        if self.anchor == self.cursor {
            return false;
        }
        let (a, b) = ord(self.anchor, self.cursor);
        let mut c = self.chars();
        c.drain(a..b);
        self.text = c.into_iter().collect();
        self.cursor = a;
        self.anchor = a;
        true
    }
    fn insert(&mut self, s: &str) {
        self.remove_selection();
        let add: Vec<char> = s.chars().filter(|c| *c != '\n' && *c != '\r' && *c != '\t').collect();
        let mut c = self.chars();
        let at = self.cursor.min(c.len());
        c.splice(at..at, add.iter().copied());
        self.cursor = at + add.len();
        self.anchor = self.cursor;
        self.text = c.into_iter().collect();
    }
    fn backspace(&mut self) {
        if self.remove_selection() {
            return;
        }
        if self.cursor == 0 {
            return;
        }
        let mut c = self.chars();
        c.remove(self.cursor - 1);
        self.cursor -= 1;
        self.anchor = self.cursor;
        self.text = c.into_iter().collect();
    }
    fn delete(&mut self) {
        if self.remove_selection() {
            return;
        }
        let mut c = self.chars();
        if self.cursor < c.len() {
            c.remove(self.cursor);
            self.text = c.into_iter().collect();
        }
    }
    fn move_to(&mut self, i: usize, shift: bool) {
        let n = self.text.chars().count();
        self.cursor = i.min(n);
        if !shift {
            self.anchor = self.cursor;
        }
    }
    fn select_all(&mut self) {
        self.anchor = 0;
        self.cursor = self.text.chars().count();
    }
    fn selected(&self) -> String {
        let (a, b) = ord(self.anchor, self.cursor);
        self.chars()[a..b].iter().collect()
    }
}

fn ord(a: usize, b: usize) -> (usize, usize) {
    if a < b { (a, b) } else { (b, a) }
}

struct Logo {
    w: i32,
    h: i32,
    pixels: Vec<u8>,
}

#[derive(Clone, Copy)]
struct Fonts {
    dpi: i32,
    ui: HFONT,
    bold: HFONT,
    title: HFONT,
    small: HFONT,
    mono: HFONT,
}

struct Shared {
    lines: Mutex<Vec<String>>,
    done: Mutex<Option<Result<String, String>>>,
}

struct App {
    hwnd: HWND,
    dpi: i32,
    fonts: Option<Fonts>,
    installer: Installer,
    env: Env,
    javas: Vec<JavaFound>,
    page: Page,
    tab: usize,
    radio: usize,
    client_dir: Field,
    server_dir: Field,
    profile: bool,
    client_example: bool,
    client_py: bool,
    server_example: bool,
    server_py: bool,
    log_text: String,
    log_scroll: i32,
    log_follow: bool,
    progress: i32,
    marquee: i32,
    busy: bool,
    hover: Hit,
    pressed: Hit,
    focus: Focus,
    focus_vis: bool,
    caret_on: bool,
    tick: u32,
    drop_open: bool,
    drop_hi: usize,
    edit_drag: bool,
    track_leave: bool,
    done_title: String,
    done_steps: String,
    done_folder: String,
    logo: Option<Logo>,
    shared: Arc<Shared>,
    _worker: Option<JoinHandle<()>>,
}

struct Lay {
    version: R,
    tab_c: R,
    tab_s: R,
    card: R,
    radios: [R; 3],
    edit: R,
    browse: R,
    detect: R,
    checks: [R; 3],
    note: R,
    java: R,
    log: R,
    progress: R,
    install: R,
    title: R,
    steps: R,
    btn_open: R,
    btn_another: R,
    btn_close: R,
    drop: R,
    drop_items: Vec<R>,
    show_client: bool,
}

pub fn gui() -> Result<(), String> {
    enable_dpi();
    let hr = unsafe { CoInitializeEx(std::ptr::null(), COINIT_APARTMENTTHREADED as u32) };
    let result = gui_window();
    if hr >= 0 {
        unsafe { CoUninitialize() };
    }
    result
}

fn gui_window() -> Result<(), String> {
    let installer = Installer::new(|_| {}).map_err(|e| e)?;
    let env = system_env();
    let javas = find_java(&env);
    logutil::log(&format!("java found: {javas:?}"));
    let server = env.home.join("keystone-server").display().to_string();
    let mc = default_minecraft_dir(&env).display().to_string();
    let logo = load_logo();
    let app = Box::new(App {
        hwnd: std::ptr::null_mut(),
        dpi: 96,
        fonts: None,
        installer,
        env,
        javas,
        page: Page::Form,
        tab: 0,
        radio: 0,
        client_dir: Field::new(mc),
        server_dir: Field::new(server),
        profile: true,
        client_example: false,
        client_py: false,
        server_example: false,
        server_py: false,
        log_text: String::new(),
        log_scroll: 0,
        log_follow: true,
        progress: 0,
        marquee: 0,
        busy: false,
        hover: Hit::None,
        pressed: Hit::None,
        focus: Focus::None,
        focus_vis: false,
        caret_on: true,
        tick: 0,
        drop_open: false,
        drop_hi: 0,
        edit_drag: false,
        track_leave: false,
        done_title: String::new(),
        done_steps: String::new(),
        done_folder: String::new(),
        logo,
        shared: Arc::new(Shared { lines: Mutex::new(Vec::new()), done: Mutex::new(None) }),
        _worker: None,
    });
    // silence unused mut on installer before move — it's inside app
    let _ = &app.installer;
    let ptr = Box::into_raw(app);
    unsafe {
        let hinst = GetModuleHandleW(std::ptr::null());
        let class = wide("KeystoneInstaller");
        let mut wc: WNDCLASSEXW = std::mem::zeroed();
        wc.cbSize = std::mem::size_of::<WNDCLASSEXW>() as u32;
        wc.style = CS_HREDRAW | CS_VREDRAW;
        wc.lpfnWndProc = Some(wnd_proc);
        wc.hInstance = hinst;
        wc.hCursor = LoadCursorW(std::ptr::null_mut(), IDC_ARROW);
        wc.hIcon = LoadIconW(hinst, res_id(1));
        wc.hbrBackground = std::ptr::null_mut();
        wc.lpszClassName = class.as_ptr();
        if RegisterClassExW(&wc) == 0 && GetLastError() != ERROR_CLASS_ALREADY_EXISTS {
            return Err(format!("RegisterClassEx failed ({})", GetLastError()));
        }
        let dpi = screen_dpi();
        let scale = |v: i32| (v * dpi + 48) / 96;
        let mut rc = RECT { left: 0, top: 0, right: scale(760), bottom: scale(720) };
        AdjustWindowRectEx(&mut rc, WS_OVERLAPPEDWINDOW, 0, 0);
        let title = wide("Keystone Installer");
        let hwnd = CreateWindowExW(
            0,
            class.as_ptr(),
            title.as_ptr(),
            WS_OVERLAPPEDWINDOW,
            CW_USEDEFAULT,
            CW_USEDEFAULT,
            rc.right - rc.left,
            rc.bottom - rc.top,
            std::ptr::null_mut(),
            std::ptr::null_mut(),
            hinst,
            ptr as *const _,
        );
        if hwnd.is_null() {
            let _ = Box::from_raw(ptr);
            return Err(format!("CreateWindow failed ({})", GetLastError()));
        }
        (*ptr).hwnd = hwnd;
        (*ptr).dpi = dpi_of(hwnd);
        let ico = LoadIconW(hinst, res_id(1));
        if !ico.is_null() {
            SendMessageW(hwnd, WM_SETICON, ICON_BIG as usize, ico as LPARAM);
            SendMessageW(hwnd, WM_SETICON, ICON_SMALL as usize, ico as LPARAM);
        }
        ShowWindow(hwnd, SW_SHOW);
        UpdateWindow(hwnd);
        SetTimer(hwnd, TIMER_ID, 50, None);
        let mut msg: MSG = std::mem::zeroed();
        while GetMessageW(&mut msg, std::ptr::null_mut(), 0, 0) > 0 {
            TranslateMessage(&msg);
            DispatchMessageW(&msg);
        }
        KillTimer(hwnd, TIMER_ID);
        let app = Box::from_raw(ptr);
        if let Some(fonts) = app.fonts {
            delete_fonts(&fonts);
        }
    }
    Ok(())
}

impl App {
    fn dp(&self, v: i32) -> i32 {
        let d = if self.dpi <= 0 { 96 } else { self.dpi };
        (v * d + 48) / 96
    }

    fn ensure_fonts(&mut self, hdc: HDC) {
        if self.fonts.as_ref().map(|f| f.dpi) == Some(self.dpi) {
            return;
        }
        if let Some(old) = self.fonts.take() {
            delete_fonts(&old);
        }
        let px = |v: i32| self.dp(v);
        self.fonts = Some(Fonts {
            dpi: self.dpi,
            ui: make_font("Segoe UI", px(15), FW_NORMAL as i32),
            bold: make_font("Segoe UI", px(15), FW_SEMIBOLD as i32),
            title: make_font("Segoe UI", px(22), FW_BOLD as i32),
            small: make_font("Segoe UI", px(12), FW_NORMAL as i32),
            mono: make_font("Consolas", px(13), FW_NORMAL as i32),
        });
        let _ = hdc;
    }

    fn font(&self) -> Fonts {
        self.fonts.as_ref().copied().expect("fonts")
    }

    fn dir_field(&mut self) -> &mut Field {
        if self.tab == 1 {
            &mut self.server_dir
        } else {
            &mut self.client_dir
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
        let text = match self.radio {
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
        self.client_dir.set(text);
    }

    fn layout(&self, w: i32, h: i32) -> Lay {
        let p = self.dp(20);
        let gap = self.dp(8);
        let header_h = self.dp(64);
        let ver_h = self.dp(34);
        let tab_h = self.dp(36);
        let y0 = self.dp(16);
        let mut y = y0 + header_h + gap;
        let version = R { x: p, y, w: w - p * 2, h: ver_h };
        y += ver_h + gap;
        let tabs_w = (w - p * 2 - gap) / 2;
        let tab_c = R { x: p, y, w: tabs_w, h: tab_h };
        let tab_s = R { x: p + tabs_w + gap, y, w: w - p * 2 - tabs_w - gap, h: tab_h };
        y += tab_h + gap;
        let card_top = y;
        let row_h = self.dp(40);
        let java_h = self.dp(22);
        let bottom = self.dp(16);
        let mut log_h = self.dp(96);
        let used_bottom = bottom + row_h + gap + java_h + gap + log_h + gap;
        let mut card_h = h - card_top - used_bottom;
        let card_min = self.dp(280);
        if card_h < card_min {
            let shrink = (card_min - card_h).min(log_h - self.dp(56)).max(0);
            log_h -= shrink;
            card_h = h - card_top - (bottom + row_h + gap + java_h + gap + log_h + gap);
        }
        let card = R { x: p, y: card_top, w: w - p * 2, h: card_h.max(self.dp(40)) };
        let java = R { x: p, y: card.y + card.h + gap, w: card.w, h: java_h };
        let log = R { x: p, y: java.y + java.h + gap, w: card.w, h: log_h };
        let progress = R {
            x: p,
            y: log.y + log.h + gap + (row_h - self.dp(8)) / 2,
            w: card.w - self.dp(132),
            h: self.dp(8),
        };
        let install = R { x: p + card.w - self.dp(120), y: log.y + log.h + gap, w: self.dp(120), h: row_h };
        let inner_x = card.x + self.dp(16);
        let inner_w = card.w - self.dp(32);
        let mut cy = card.y + self.dp(16);
        let show_client = self.tab == 0;
        let mut radios = [R { x: 0, y: 0, w: 0, h: 0 }; 3];
        let mut checks = [R { x: 0, y: 0, w: 0, h: 0 }; 3];
        let mut note = R { x: 0, y: 0, w: 0, h: 0 };
        if show_client {
            cy += self.dp(18);
            for i in 0..3 {
                radios[i] = R { x: inner_x, y: cy, w: inner_w, h: self.dp(28) };
                cy += self.dp(28);
            }
            cy += self.dp(8);
        }
        cy += self.dp(18);
        let browse_w = self.dp(96);
        let edit = R { x: inner_x, y: cy, w: inner_w - browse_w - gap, h: self.dp(34) };
        let browse = R { x: edit.x + edit.w + gap, y: cy, w: browse_w, h: self.dp(34) };
        cy += self.dp(34) + self.dp(4);
        let detect = R { x: inner_x, y: cy, w: inner_w, h: self.dp(20) };
        cy += self.dp(20) + self.dp(8);
        if !show_client {
            note = R { x: inner_x, y: cy, w: inner_w, h: self.dp(48) };
            cy += note.h + self.dp(6);
        }
        let nchecks = if show_client { 3 } else { 2 };
        for i in 0..nchecks {
            let h = if (show_client && i == 2) || (!show_client && i == 1) { self.dp(42) } else { self.dp(28) };
            checks[i] = R { x: inner_x, y: cy, w: inner_w, h };
            cy += h;
        }
        let mut drop_items = Vec::new();
        let item_h = self.dp(30);
        let n = self.installer.supported.len() as i32;
        let drop = R {
            x: version.x + version.w - self.dp(180),
            y: version.y + version.h,
            w: self.dp(180),
            h: item_h * n,
        };
        for i in 0..n {
            drop_items.push(R { x: drop.x, y: drop.y + i * item_h, w: drop.w, h: item_h });
        }
        let btn_w = self.dp(132);
        let btn_y = h - bottom - row_h;
        let btn_close = R { x: w - p - btn_w, y: btn_y, w: btn_w, h: row_h };
        let btn_another = R { x: btn_close.x - gap - self.dp(150), y: btn_y, w: self.dp(150), h: row_h };
        let btn_open = R { x: btn_another.x - gap - self.dp(130), y: btn_y, w: self.dp(130), h: row_h };
        let title = R { x: p, y: y0, w: w - p * 2, h: self.dp(32) };
        let steps = R { x: p, y: title.y + title.h + gap, w: w - p * 2, h: self.dp(120) };
        Lay {
            version,
            tab_c,
            tab_s,
            card,
            radios,
            edit,
            browse,
            detect,
            checks,
            note,
            java,
            log,
            progress,
            install,
            title,
            steps,
            btn_open,
            btn_another,
            btn_close,
            drop,
            drop_items,
            show_client,
        }
    }

    fn hit(&self, lay: &Lay, x: i32, y: i32) -> Hit {
        if self.page == Page::Done {
            if lay.btn_open.contains(x, y) {
                return Hit::Open;
            }
            if lay.btn_another.contains(x, y) {
                return Hit::Another;
            }
            if lay.btn_close.contains(x, y) {
                return Hit::Close;
            }
            return Hit::None;
        }
        if self.drop_open {
            for (i, r) in lay.drop_items.iter().enumerate() {
                if r.contains(x, y) {
                    return Hit::Drop(i);
                }
            }
        }
        if self.busy {
            return Hit::None;
        }
        if lay.version.contains(x, y) && x >= lay.version.x + lay.version.w - self.dp(190) {
            return Hit::Version;
        }
        if lay.tab_c.contains(x, y) {
            return Hit::Tab(0);
        }
        if lay.tab_s.contains(x, y) {
            return Hit::Tab(1);
        }
        if lay.show_client {
            for (i, r) in lay.radios.iter().enumerate() {
                if r.contains(x, y) {
                    return Hit::Radio(i);
                }
            }
        }
        if lay.edit.contains(x, y) {
            return Hit::Edit;
        }
        if lay.browse.contains(x, y) {
            return Hit::Browse;
        }
        let n = if lay.show_client { 3 } else { 2 };
        for i in 0..n {
            if lay.checks[i].contains(x, y) {
                if lay.show_client && i == 0 && self.radio != 0 {
                    return Hit::None;
                }
                return Hit::Check(i);
            }
        }
        if lay.install.contains(x, y) {
            return Hit::Install;
        }
        if lay.log.contains(x, y) {
            return Hit::None;
        }
        Hit::None
    }

    fn client_size(&self) -> (i32, i32) {
        let mut rc = RECT { left: 0, top: 0, right: 0, bottom: 0 };
        unsafe { GetClientRect(self.hwnd, &mut rc) };
        (rc.right - rc.left, rc.bottom - rc.top)
    }

    fn invalidate(&self) {
        unsafe { InvalidateRect(self.hwnd, std::ptr::null(), 0) };
    }
}

fn delete_fonts(f: &Fonts) {
    unsafe {
        DeleteObject(f.ui);
        DeleteObject(f.bold);
        DeleteObject(f.title);
        DeleteObject(f.small);
        DeleteObject(f.mono);
    }
}

unsafe extern "system" fn wnd_proc(hwnd: HWND, msg: u32, wparam: WPARAM, lparam: LPARAM) -> LRESULT {
    if msg == WM_NCCREATE {
        let cs = &*(lparam as *const CREATESTRUCTW);
        SetWindowLongPtrW(hwnd, GWLP_USERDATA, cs.lpCreateParams as isize);
    }
    let ptr = GetWindowLongPtrW(hwnd, GWLP_USERDATA) as *mut App;
    if ptr.is_null() {
        return DefWindowProcW(hwnd, msg, wparam, lparam);
    }
    let caught = std::panic::catch_unwind(std::panic::AssertUnwindSafe(|| dispatch(ptr, hwnd, msg, wparam, lparam)));
    match caught {
        Ok(v) => v,
        Err(payload) => {
            logutil::log(&format!("CRASH in window: {}", logutil::panic_message(payload)));
            0
        }
    }
}

fn dispatch(ptr: *mut App, hwnd: HWND, msg: u32, wparam: WPARAM, lparam: LPARAM) -> LRESULT {
    let (code, popup) = {
        let app = unsafe { &mut *ptr };
        let mut popup: Option<String> = None;
        let code = match msg {
        WM_ERASEBKGND => 1,
        WM_SIZE | WM_DPICHANGED => {
            if msg == WM_DPICHANGED {
                app.dpi = ((wparam >> 16) & 0xffff) as i32;
                let r = unsafe { &*(lparam as *const RECT) };
                unsafe {
                    SetWindowPos(
                        hwnd,
                        std::ptr::null_mut(),
                        r.left,
                        r.top,
                        r.right - r.left,
                        r.bottom - r.top,
                        SWP_NOZORDER | SWP_NOACTIVATE,
                    );
                }
            }
            app.invalidate();
            0
        }
        WM_GETMINMAXINFO => {
            let mmi = unsafe { &mut *(lparam as *mut MINMAXINFO) };
            mmi.ptMinTrackSize.x = app.dp(700);
            mmi.ptMinTrackSize.y = app.dp(640);
            0
        }
        WM_TIMER => {
            app.tick = app.tick.wrapping_add(1);
            let mut dirty = false;
            if app.busy {
                app.marquee = app.marquee.wrapping_add(app.dp(6));
                dirty = true;
            }
            if app.focus == Focus::Edit && app.page == Page::Form && app.tick % 10 == 0 {
                app.caret_on = !app.caret_on;
                dirty = true;
            }
            if dirty {
                app.invalidate();
            }
            0
        }
        WM_SETCURSOR => {
            if (lparam & 0xffff) as u16 == HTCLIENT as u16 {
                let cur = match app.hover {
                    Hit::Edit => IDC_IBEAM,
                    Hit::None => IDC_ARROW,
                    _ => IDC_HAND,
                };
                unsafe { SetCursor(LoadCursorW(std::ptr::null_mut(), cur)) };
                return 1;
            }
            unsafe { DefWindowProcW(hwnd, msg, wparam, lparam) }
        }
        WM_MOUSEMOVE => {
            let (x, y) = xy(lparam);
            let (w, h) = app.client_size();
            let lay = app.layout(w, h);
            if app.edit_drag {
                let hdc = unsafe { GetDC(hwnd) };
                app.ensure_fonts(hdc);
                place_cursor(app, hdc, &lay, x, true);
                unsafe { ReleaseDC(hwnd, hdc) };
                app.invalidate();
            } else {
                let hit = app.hit(&lay, x, y);
                if hit != app.hover {
                    app.hover = hit;
                    app.invalidate();
                }
                if let Hit::Drop(i) = hit {
                    app.drop_hi = i;
                }
            }
            if !app.track_leave {
                let mut tme: TRACKMOUSEEVENT = unsafe { std::mem::zeroed() };
                tme.cbSize = std::mem::size_of::<TRACKMOUSEEVENT>() as u32;
                tme.dwFlags = TME_LEAVE;
                tme.hwndTrack = hwnd;
                unsafe { TrackMouseEvent(&mut tme) };
                app.track_leave = true;
            }
            0
        }
        WM_MOUSELEAVE => {
            app.hover = Hit::None;
            app.track_leave = false;
            app.invalidate();
            0
        }
        WM_LBUTTONDOWN => {
            let (x, y) = xy(lparam);
            let (w, h) = app.client_size();
            let lay = app.layout(w, h);
            let hit = app.hit(&lay, x, y);
            app.focus_vis = false;
            app.pressed = hit;
            if app.drop_open && !matches!(hit, Hit::Drop(_)) {
                app.drop_open = false;
                app.invalidate();
                if !matches!(hit, Hit::Version) {
                    // swallow the click that dismisses the list
                    app.pressed = Hit::None;
                    return 0;
                }
            }
            match hit {
                Hit::Edit => {
                    app.focus = Focus::Edit;
                    app.caret_on = true;
                    let hdc = unsafe { GetDC(hwnd) };
                    app.ensure_fonts(hdc);
                    place_cursor(app, hdc, &lay, x, false);
                    unsafe { ReleaseDC(hwnd, hdc) };
                    app.edit_drag = true;
                    unsafe { SetCapture(hwnd) };
                }
                Hit::Version => app.focus = Focus::Version,
                Hit::Radio(i) => app.focus = Focus::Radio(i),
                Hit::Browse => app.focus = Focus::Browse,
                Hit::Check(i) => app.focus = Focus::Check(i),
                Hit::Install => app.focus = Focus::Install,
                Hit::Open => app.focus = Focus::Open,
                Hit::Another => app.focus = Focus::Another,
                Hit::Close => app.focus = Focus::Close,
                Hit::Tab(_) => {}
                _ => {}
            }
            app.invalidate();
            0
        }
        WM_LBUTTONUP => {
            let (x, y) = xy(lparam);
            let (w, h) = app.client_size();
            let lay = app.layout(w, h);
            let hit = app.hit(&lay, x, y);
            let pressed = app.pressed;
            app.pressed = Hit::None;
            app.edit_drag = false;
            unsafe { ReleaseCapture() };
            if pressed != hit {
                return 0;
            }
            // Dialogs and message boxes re-enter the window proc, so the borrow ends first.
            let action = pressed;
            std::mem::drop(lay);
            // `app` is still borrowed. Copy what the dialog needs, then end the borrow by
            // not calling dialogs until after this match returns... handled below via a flag.
            apply_click(ptr, hwnd, action);
            0
        }
        WM_LBUTTONDBLCLK => {
            if app.focus == Focus::Edit && app.page == Page::Form {
                app.dir_field().select_all();
                app.invalidate();
            }
            0
        }
        WM_MOUSEWHEEL => {
            let delta = ((wparam >> 16) & 0xffff) as i16 as i32;
            let (x, y) = xy(lparam);
            let mut pt = POINT { x, y };
            unsafe { ScreenToClient(hwnd, &mut pt) };
            let (w, h) = app.client_size();
            let lay = app.layout(w, h);
            if lay.log.contains(pt.x, pt.y) || app.page == Page::Done && pt.y > lay.steps.y {
                let lines = app.log_text.lines().count() as i32;
                let vis = (lay.log.h / app.dp(18)).max(1);
                let max_s = (lines - vis).max(0);
                let step = if delta > 0 { -3 } else { 3 };
                app.log_scroll = (app.log_scroll + step).clamp(0, max_s);
                app.log_follow = app.log_scroll >= max_s;
                app.invalidate();
            }
            0
        }
        WM_KEYDOWN => {
            let shift = key_down(VK_SHIFT);
            let ctrl = key_down(VK_CONTROL);
            match wparam as u16 {
                v if v == VK_TAB => {
                    app.focus_vis = true;
                    cycle_focus(app, !shift);
                    app.drop_open = false;
                    app.invalidate();
                }
                v if v == VK_ESCAPE => {
                    app.drop_open = false;
                    app.invalidate();
                }
                v if v == VK_RETURN || v == VK_SPACE => {
                    if app.focus == Focus::Edit && v == VK_SPACE as u16 {
                        // typed as WM_CHAR
                    } else if !(app.focus == Focus::Edit && v == VK_RETURN) {
                        let action = focus_hit(app.focus);
                        apply_click(ptr, hwnd, action);
                    }
                }
                v if v == VK_BACK => {}
                v if v == VK_DELETE && app.focus == Focus::Edit => {
                    app.dir_field().delete();
                    app.caret_on = true;
                    app.invalidate();
                }
                v if v == VK_LEFT && app.focus == Focus::Edit => {
                    let c = app.dir_field().cursor;
                    app.dir_field().move_to(c.saturating_sub(1), shift);
                    app.caret_on = true;
                    app.invalidate();
                }
                v if v == VK_RIGHT && app.focus == Focus::Edit => {
                    let c = app.dir_field().cursor;
                    app.dir_field().move_to(c + 1, shift);
                    app.caret_on = true;
                    app.invalidate();
                }
                v if v == VK_HOME && app.focus == Focus::Edit => {
                    app.dir_field().move_to(0, shift);
                    app.invalidate();
                }
                v if v == VK_END && app.focus == Focus::Edit => {
                    let n = app.dir_field().text.chars().count();
                    app.dir_field().move_to(n, shift);
                    app.invalidate();
                }
                v if v == VK_UP && app.drop_open => {
                    app.drop_hi = app.drop_hi.saturating_sub(1);
                    app.invalidate();
                }
                v if v == VK_DOWN && app.drop_open => {
                    let n = app.installer.supported.len();
                    if n > 0 && app.drop_hi + 1 < n {
                        app.drop_hi += 1;
                    }
                    app.invalidate();
                }
                v if v == VK_DOWN && app.focus == Focus::Version => {
                    app.drop_open = true;
                    app.invalidate();
                }
                _ if ctrl && app.focus == Focus::Edit => match wparam as u16 {
                    v if v == b'A' as u16 || v == b'a' as u16 => {
                        app.dir_field().select_all();
                        app.invalidate();
                    }
                    v if v == b'C' as u16 || v == b'c' as u16 => set_clipboard(hwnd, &app.dir_field().selected()),
                    v if v == b'X' as u16 || v == b'x' as u16 => {
                        let s = app.dir_field().selected();
                        if !s.is_empty() {
                            set_clipboard(hwnd, &s);
                            app.dir_field().remove_selection();
                            app.invalidate();
                        }
                    }
                    v if v == b'V' as u16 || v == b'v' as u16 => {
                        if let Some(s) = get_clipboard(hwnd) {
                            app.dir_field().insert(&s);
                            app.caret_on = true;
                            app.invalidate();
                        }
                    }
                    _ => {}
                },
                _ => {}
            }
            0
        }
        WM_CHAR => {
            if app.focus == Focus::Edit && app.page == Page::Form && !key_down(VK_CONTROL) {
                let ch = char::from_u32(wparam as u32).unwrap_or('\0');
                if ch == '\u{8}' {
                    app.dir_field().backspace();
                } else if ch >= ' ' && ch != '\u{7f}' {
                    app.dir_field().insert(&ch.to_string());
                } else {
                    return 0;
                }
                app.caret_on = true;
                app.invalidate();
            }
            0
        }
        WM_APP_LOG => {
            let lines: Vec<String> = std::mem::take(&mut *app.shared.lines.lock().unwrap());
            for line in lines {
                if !app.log_text.is_empty() {
                    app.log_text.push('\n');
                }
                app.log_text.push_str(&line);
            }
            app.log_follow = true;
            app.invalidate();
            0
        }
        WM_APP_DONE => {
            let result = app.shared.done.lock().unwrap().take();
            app.busy = false;
            match result {
                Some(Ok(folder)) => {
                    app.progress = 100;
                    show_success(app, folder);
                    app.invalidate();
                }
                Some(Err(e)) => {
                    app.progress = 0;
                    if !app.log_text.is_empty() {
                        app.log_text.push('\n');
                    }
                    app.log_text.push_str(&format!("Install failed: {e}"));
                    app.invalidate();
                    popup = Some(format!("{e}\n\nLog: {}", log_path().display()));
                }
                None => {}
            }
            0
        }
        WM_PAINT => {
            paint(app);
            0
        }
        WM_DESTROY => {
            unsafe { PostQuitMessage(0) };
            0
        }
        _ => unsafe { DefWindowProcW(hwnd, msg, wparam, lparam) },
        };
        (code, popup)
    };
    if let Some(text) = popup {
        message_box(hwnd, "Install failed", &text);
    }
    code
}

fn apply_click(ptr: *mut App, hwnd: HWND, hit: Hit) {
    let prep = {
        let app = unsafe { &mut *ptr };
        match hit {
            Hit::Tab(i) => {
                app.tab = i;
                app.drop_open = false;
                app.apply_target_paths();
                app.invalidate();
                None
            }
            Hit::Version => {
                app.drop_open = !app.drop_open;
                app.drop_hi = app
                    .installer
                    .supported
                    .iter()
                    .position(|s| s == &app.installer.minecraft)
                    .unwrap_or(0);
                app.invalidate();
                None
            }
            Hit::Drop(i) => {
                if i < app.installer.supported.len() {
                    let mc = app.installer.supported[i].clone();
                    let _ = app.installer.select(&mc);
                    app.apply_target_paths();
                }
                app.drop_open = false;
                app.invalidate();
                None
            }
            Hit::Radio(i) => {
                app.radio = i;
                app.apply_target_paths();
                app.invalidate();
                None
            }
            Hit::Check(i) => {
                toggle_check(app, i);
                app.invalidate();
                None
            }
            Hit::Install => {
                if !app.busy && app.page == Page::Form {
                    Some(Prep::Install)
                } else {
                    None
                }
            }
            Hit::Browse => {
                let tab = app.tab;
                let radio = app.radio;
                let text = if tab == 1 { app.server_dir.text.clone() } else { app.client_dir.text.clone() };
                Some(Prep::Browse { tab, radio, text })
            }
            Hit::Open => Some(Prep::Open(app.done_folder.clone())),
            Hit::Another => {
                app.page = Page::Form;
                app.progress = 0;
                app.invalidate();
                None
            }
            Hit::Close => Some(Prep::Close),
            _ => None,
        }
    };
    match prep {
        Some(Prep::Install) => {
            let app = unsafe { &mut *ptr };
            start_install(app);
            app.invalidate();
        }
        Some(Prep::Browse { tab, radio, text }) => {
            let picked = if tab == 0 && radio == 2 {
                save_zip(hwnd, &text)
            } else {
                let title = if tab == 1 { "Choose the server folder" } else { "Choose the folder" };
                browse_folder(hwnd, &text, title)
            };
            if let Some(p) = picked {
                let app = unsafe { &mut *ptr };
                if tab == 1 {
                    app.server_dir.set(p);
                } else {
                    app.client_dir.set(p);
                }
                app.invalidate();
            }
        }
        Some(Prep::Open(folder)) => open_folder(&folder),
        Some(Prep::Close) => {
            unsafe { DestroyWindow(hwnd) };
        }
        None => {}
    }
}

enum Prep {
    Install,
    Browse { tab: usize, radio: usize, text: String },
    Open(String),
    Close,
}

fn toggle_check(app: &mut App, i: usize) {
    if app.tab == 0 {
        match i {
            0 if app.radio == 0 => app.profile = !app.profile,
            1 => app.client_example = !app.client_example,
            2 => app.client_py = !app.client_py,
            _ => {}
        }
    } else {
        match i {
            0 => app.server_example = !app.server_example,
            1 => app.server_py = !app.server_py,
            _ => {}
        }
    }
}

fn focus_hit(f: Focus) -> Hit {
    match f {
        Focus::Version => Hit::Version,
        Focus::Radio(i) => Hit::Radio(i),
        Focus::Browse => Hit::Browse,
        Focus::Check(i) => Hit::Check(i),
        Focus::Install => Hit::Install,
        Focus::Open => Hit::Open,
        Focus::Another => Hit::Another,
        Focus::Close => Hit::Close,
        _ => Hit::None,
    }
}

fn cycle_focus(app: &mut App, forward: bool) {
    let stops = tab_stops(app);
    if stops.is_empty() {
        return;
    }
    let cur = stops.iter().position(|s| *s == app.focus);
    let n = stops.len() as i32;
    let i = match cur {
        Some(i) => {
            let d = if forward { 1 } else { -1 };
            (i as i32 + d).rem_euclid(n) as usize
        }
        None => {
            if forward {
                0
            } else {
                stops.len() - 1
            }
        }
    };
    app.focus = stops[i];
}

fn tab_stops(app: &App) -> Vec<Focus> {
    if app.page == Page::Done {
        return vec![Focus::Open, Focus::Another, Focus::Close];
    }
    let mut s = vec![Focus::Version];
    if app.tab == 0 {
        s.extend([Focus::Radio(0), Focus::Radio(1), Focus::Radio(2), Focus::Edit, Focus::Browse]);
        if app.radio == 0 {
            s.push(Focus::Check(0));
        }
        s.extend([Focus::Check(1), Focus::Check(2)]);
    } else {
        s.extend([Focus::Edit, Focus::Browse, Focus::Check(0), Focus::Check(1)]);
    }
    s.push(Focus::Install);
    s
}

fn start_install(app: &mut App) {
    if app.busy {
        return;
    }
    let target = app.target_name();
    let (dir, example, py, profile) = if target == "server" {
        (app.server_dir.text.clone(), app.server_example, app.server_py, app.profile)
    } else {
        (app.client_dir.text.clone(), app.client_example, app.client_py, app.profile)
    };
    app.log_text.clear();
    app.log_scroll = 0;
    app.log_follow = true;
    app.busy = true;
    app.progress = -1;
    app.drop_open = false;
    logutil::log(&format!("install target={target} dir={dir} example={example} profile={profile}"));
    *app.shared.done.lock().unwrap() = None;
    let mut inst = app.installer.clone();
    inst.include_example = example;
    inst.include_python_example = py;
    let shared_log = Arc::clone(&app.shared);
    let hwnd_bits = app.hwnd as usize;
    inst.set_log(move |s: &str| {
        logutil::log(s);
        shared_log.lines.lock().unwrap().push(s.to_string());
        unsafe { PostMessageW(hwnd_bits as HWND, WM_APP_LOG, 0, 0) };
    });
    let shared_done = Arc::clone(&app.shared);
    app._worker = Some(std::thread::spawn(move || {
        let outcome = std::panic::catch_unwind(std::panic::AssertUnwindSafe(|| {
            run_install(&inst, target, &dir, profile)
        }));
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
        unsafe { PostMessageW(hwnd_bits as HWND, WM_APP_DONE, 0, 0) };
    }));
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

fn show_success(app: &mut App, folder: String) {
    let mc = app.installer.minecraft.clone();
    let java = app.installer.java();
    let target = app.target_name();
    let (title, steps) = match target {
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
                app.client_dir.text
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
    app.done_title = title;
    app.done_steps = steps;
    app.done_folder = folder;
    app.page = Page::Done;
    app.focus = Focus::Close;
}

fn paint(app: &mut App) {
    unsafe {
        let mut ps: PAINTSTRUCT = std::mem::zeroed();
        let hdc = BeginPaint(app.hwnd, &mut ps);
        let (w, h) = app.client_size();
        let mem = CreateCompatibleDC(hdc);
        let bmp = CreateCompatibleBitmap(hdc, w.max(1), h.max(1));
        let old_bmp = SelectObject(mem, bmp);
        app.ensure_fonts(mem);
        fill(mem, R { x: 0, y: 0, w, h }, col::BG);
        fill(mem, R { x: 0, y: 0, w, h: app.dp(3) }, col::EMBER);
        let lay = app.layout(w, h);
        if app.page == Page::Form {
            paint_form(app, mem, &lay, w);
        } else {
            paint_done(app, mem, &lay);
        }
        BitBlt(hdc, 0, 0, w, h, mem, 0, 0, SRCCOPY);
        SelectObject(mem, old_bmp);
        DeleteObject(bmp);
        DeleteDC(mem);
        EndPaint(app.hwnd, &ps);
    }
}

fn paint_form(app: &mut App, hdc: HDC, lay: &Lay, w: i32) {
    let f = app.font();
    let p = app.dp(20);
    if let Some(logo) = &app.logo {
        blit_logo(hdc, logo, R { x: p, y: app.dp(14), w: app.dp(44), h: app.dp(44) });
    } else {
        round_fill(hdc, R { x: p, y: app.dp(14), w: app.dp(44), h: app.dp(44) }, col::STONE2, col::LINE2, app.dp(10));
    }
    let tx = p + app.dp(56);
    text(hdc, R { x: tx, y: app.dp(14), w: w - tx - p, h: app.dp(28) }, "Keystone Installer", f.title, col::TEXT, DT_LEFT | DT_VCENTER | DT_SINGLELINE | DT_NOPREFIX);
    text(
        hdc,
        R { x: tx, y: app.dp(42), w: w - tx - p, h: app.dp(18) },
        &format!("Mod loader for Minecraft  ·  Keystone {}", app.installer.version),
        f.small,
        col::MUTED,
        DT_LEFT | DT_VCENTER | DT_SINGLELINE | DT_NOPREFIX | DT_END_ELLIPSIS,
    );
    text(hdc, R { x: lay.version.x, y: lay.version.y, w: lay.version.w - app.dp(190), h: lay.version.h }, "Minecraft version", f.ui, col::TEXT2, DT_LEFT | DT_VCENTER | DT_SINGLELINE | DT_NOPREFIX);
    let combo = R { x: lay.version.x + lay.version.w - app.dp(180), y: lay.version.y, w: app.dp(180), h: lay.version.h };
    let hot = app.hover == Hit::Version || app.drop_open;
    round_fill(hdc, combo, if hot { col::STONE3 } else { col::STONE2 }, if app.focus == Focus::Version && app.focus_vis { col::ICE } else { col::LINE2 }, app.dp(8));
    text(hdc, R { x: combo.x + app.dp(10), y: combo.y, w: combo.w - app.dp(28), h: combo.h }, &app.installer.minecraft, f.ui, col::TEXT, DT_LEFT | DT_VCENTER | DT_SINGLELINE | DT_NOPREFIX | DT_END_ELLIPSIS);
    chevron(hdc, combo.x + combo.w - app.dp(18), combo.y + combo.h / 2 - app.dp(2), app.dp(8), col::MUTED);

    paint_tab(hdc, lay.tab_c, "Client", app.tab == 0, app.hover == Hit::Tab(0), f);
    paint_tab(hdc, lay.tab_s, "Server", app.tab == 1, app.hover == Hit::Tab(1), f);

    round_fill(hdc, lay.card, col::STONE, col::LINE, app.dp(12));
    let kicker = f.small;
    if lay.show_client {
        text(hdc, R { x: lay.radios[0].x, y: lay.radios[0].y - app.dp(18), w: lay.card.w, h: app.dp(16) }, "LAUNCHER", kicker, col::EMBER, DT_LEFT | DT_VCENTER | DT_SINGLELINE | DT_NOPREFIX);
        let labels = [
            "Minecraft Launcher (official)",
            "Prism Launcher: create an instance",
            "Prism Launcher: save an instance zip to import",
        ];
        for i in 0..3 {
            paint_radio(hdc, lay.radios[i], labels[i], app.radio == i, app.hover == Hit::Radio(i), app.focus == Focus::Radio(i) && app.focus_vis, app, f);
        }
    }
    let folder_y = if lay.show_client { lay.edit.y - app.dp(18) } else { lay.edit.y - app.dp(18) };
    text(hdc, R { x: lay.edit.x, y: folder_y, w: lay.card.w, h: app.dp(16) }, if lay.show_client { "FOLDER" } else { "SERVER FOLDER" }, kicker, col::EMBER, DT_LEFT | DT_VCENTER | DT_SINGLELINE | DT_NOPREFIX);
    paint_edit(app, hdc, lay);
    let browse_hot = app.hover == Hit::Browse;
    paint_button(hdc, lay.browse, "Browse…", false, browse_hot, app.pressed == Hit::Browse, app.focus == Focus::Browse && app.focus_vis, false, f, app);
    let (kind, msg) = detect(app);
    text(hdc, lay.detect, &msg, f.small, kind_color(kind), DT_LEFT | DT_VCENTER | DT_SINGLELINE | DT_NOPREFIX | DT_END_ELLIPSIS);
    if !lay.show_client {
        text(hdc, lay.note, "Downloads the official server from Mojang (SHA-1 checked) and writes start.bat / start.sh.\nOn first start, accept the Minecraft EULA in eula.txt.", f.small, col::MUTED, DT_LEFT | DT_WORDBREAK | DT_NOPREFIX);
    }
    let labels_c = [
        "Create a launcher profile",
        "Include the example mods Glow Berries and Starloom",
        "Include the Python example mods Python Berries and Starloom (Python) (downloads ~200 MB on first start)",
    ];
    let labels_s = [
        "Include the example mods Glow Berries and Starloom",
        "Include the Python example mods Python Berries and Starloom (Python) (downloads ~200 MB on first start)",
        "",
    ];
    let n = if lay.show_client { 3 } else { 2 };
    for i in 0..n {
        let (checked, enabled) = check_state(app, i);
        let label = if lay.show_client { labels_c[i] } else { labels_s[i] };
        paint_check(hdc, lay.checks[i], label, checked, enabled, app.hover == Hit::Check(i), app.focus == Focus::Check(i) && app.focus_vis, app, f);
    }
    let (jk, js) = java_status(app);
    text(hdc, lay.java, &js, f.small, kind_color(jk), DT_LEFT | DT_VCENTER | DT_SINGLELINE | DT_NOPREFIX | DT_END_ELLIPSIS);
    paint_log(app, hdc, lay.log, f);
    paint_progress(app, hdc, lay.progress);
    paint_button(hdc, lay.install, if app.busy { "Installing…" } else { "Install" }, true, app.hover == Hit::Install, app.pressed == Hit::Install, app.focus == Focus::Install && app.focus_vis, app.busy, f, app);
    if app.drop_open {
        round_fill(hdc, lay.drop, col::STONE2, col::LINE2, app.dp(8));
        for (i, r) in lay.drop_items.iter().enumerate() {
            let on = app.drop_hi == i || app.installer.supported.get(i).map(|s| s == &app.installer.minecraft).unwrap_or(false);
            if app.drop_hi == i {
                fill(hdc, R { x: r.x + 1, y: r.y, w: r.w - 2, h: r.h }, col::STONE3);
            }
            let name = app.installer.supported.get(i).map(String::as_str).unwrap_or("");
            text(hdc, R { x: r.x + app.dp(10), y: r.y, w: r.w - app.dp(16), h: r.h }, name, f.ui, if on { col::EMBER } else { col::TEXT }, DT_LEFT | DT_VCENTER | DT_SINGLELINE | DT_NOPREFIX);
        }
    }
}

fn paint_done(app: &App, hdc: HDC, lay: &Lay) {
    let f = app.font();
    text(hdc, lay.title, &app.done_title, f.title, col::OK, DT_LEFT | DT_VCENTER | DT_SINGLELINE | DT_NOPREFIX | DT_END_ELLIPSIS);
    text(hdc, lay.steps, &app.done_steps, f.ui, col::TEXT2, DT_LEFT | DT_WORDBREAK | DT_NOPREFIX);
    text(hdc, R { x: lay.log.x, y: lay.steps.y + lay.steps.h, w: lay.log.w, h: app.dp(20) }, "INSTALL LOG", f.small, col::EMBER, DT_LEFT | DT_VCENTER | DT_SINGLELINE | DT_NOPREFIX);
    let log = R { x: lay.log.x, y: lay.steps.y + lay.steps.h + app.dp(22), w: lay.log.w, h: (lay.btn_open.y - app.dp(12)) - (lay.steps.y + lay.steps.h + app.dp(22)) };
    paint_log(app, hdc, log, f);
    paint_button(hdc, lay.btn_open, "Open folder", false, app.hover == Hit::Open, app.pressed == Hit::Open, app.focus == Focus::Open && app.focus_vis, false, f, app);
    paint_button(hdc, lay.btn_another, "Install another", false, app.hover == Hit::Another, app.pressed == Hit::Another, app.focus == Focus::Another && app.focus_vis, false, f, app);
    paint_button(hdc, lay.btn_close, "Close", true, app.hover == Hit::Close, app.pressed == Hit::Close, app.focus == Focus::Close && app.focus_vis, false, f, app);
}

fn paint_tab(hdc: HDC, r: R, label: &str, active: bool, hot: bool, f: Fonts) {
    if hot && !active {
        fill(hdc, r, col::STONE);
    }
    text(hdc, r, label, f.bold, if active { col::EMBER } else { col::MUTED }, DT_CENTER | DT_VCENTER | DT_SINGLELINE | DT_NOPREFIX);
    let y = r.y + r.h - 2;
    fill(hdc, R { x: r.x, y, w: r.w, h: 2 }, if active { col::EMBER } else { col::LINE });
}

fn paint_radio(hdc: HDC, r: R, label: &str, on: bool, hot: bool, focused: bool, app: &App, f: Fonts) {
    let s = app.dp(16);
    let mark = R { x: r.x, y: r.y + (r.h - s) / 2, w: s, h: s };
    let border = if focused { col::ICE } else if on { col::EMBER } else { col::LINE2 };
    circle(hdc, mark, if hot { col::STONE3 } else { col::STONE2 }, border);
    if on {
        let inset = app.dp(4);
        circle(hdc, R { x: mark.x + inset, y: mark.y + inset, w: mark.w - inset * 2, h: mark.h - inset * 2 }, col::EMBER, col::EMBER);
    }
    text(hdc, R { x: mark.x + s + app.dp(8), y: r.y, w: r.w - s - app.dp(8), h: r.h }, label, f.ui, col::TEXT, DT_LEFT | DT_VCENTER | DT_SINGLELINE | DT_NOPREFIX | DT_END_ELLIPSIS);
}

fn paint_check(hdc: HDC, r: R, label: &str, on: bool, enabled: bool, hot: bool, focused: bool, app: &App, f: Fonts) {
    let s = app.dp(16);
    let mark = R { x: r.x, y: r.y + app.dp(4), w: s, h: s };
    let border = if !enabled {
        col::LINE
    } else if focused {
        col::ICE
    } else if on {
        col::EMBER
    } else {
        col::LINE2
    };
    let fill_c = if on && enabled { col::EMBER } else if hot && enabled { col::STONE3 } else { col::STONE2 };
    round_fill(hdc, mark, fill_c, border, app.dp(4));
    if on && enabled {
        check_mark(hdc, mark, col::ON_EMBER, app.dp(2).max(1));
    }
    text(
        hdc,
        R { x: mark.x + s + app.dp(8), y: r.y, w: r.w - s - app.dp(8), h: r.h },
        label,
        f.ui,
        if enabled { col::TEXT } else { col::MUTED },
        DT_LEFT | DT_WORDBREAK | DT_NOPREFIX,
    );
}

fn paint_edit(app: &mut App, hdc: HDC, lay: &Lay) {
    let focused = app.focus == Focus::Edit;
    let border = if focused && app.focus_vis { col::ICE } else if focused { col::LINE2 } else { col::LINE };
    let pad = app.dp(10);
    let font = app.font().ui;
    let sel_y = lay.edit.y + app.dp(6);
    let sel_h = lay.edit.h - app.dp(12);
    let text_y = lay.edit.y + (lay.edit.h - app.dp(16)) / 2;
    let caret_y = lay.edit.y + app.dp(7);
    let caret_h = lay.edit.h - app.dp(14);
    let caret_w = app.dp(1).max(1);
    let caret_on = app.caret_on;
    let tab = app.tab;
    round_fill(hdc, lay.edit, col::BG, border, app.dp(8));
    let field = if tab == 1 { &mut app.server_dir } else { &mut app.client_dir };
    let chars = field.chars();
    let prefix: String = chars.iter().take(field.cursor).collect();
    let caret_x = text_width(hdc, font, &prefix);
    let inner = lay.edit.w - pad * 2;
    if caret_x - field.scroll < 0 {
        field.scroll = caret_x;
    } else if caret_x - field.scroll > inner {
        field.scroll = caret_x - inner;
    }
    if field.scroll < 0 {
        field.scroll = 0;
    }
    let scroll = field.scroll;
    let (a, b) = ord(field.anchor, field.cursor);
    let saved = unsafe { SaveDC(hdc) };
    unsafe {
        IntersectClipRect(hdc, lay.edit.x + 2, lay.edit.y + 2, lay.edit.x + lay.edit.w - 2, lay.edit.y + lay.edit.h - 2);
    }
    if a != b {
        let left: String = chars.iter().take(a).collect();
        let mid: String = chars.iter().take(b).collect();
        let x0 = lay.edit.x + pad + text_width(hdc, font, &left) - scroll;
        let x1 = lay.edit.x + pad + text_width(hdc, font, &mid) - scroll;
        fill(hdc, R { x: x0, y: sel_y, w: (x1 - x0).max(1), h: sel_h }, col::SEL);
    }
    unsafe {
        SelectObject(hdc, font);
        SetTextColor(hdc, col::TEXT);
        SetBkMode(hdc, TRANSPARENT as i32);
        let w = wide(&field.text);
        TextOutW(hdc, lay.edit.x + pad - scroll, text_y, w.as_ptr(), (w.len() - 1) as i32);
    }
    if focused && caret_on {
        let x = lay.edit.x + pad + caret_x - scroll;
        fill(hdc, R { x, y: caret_y, w: caret_w, h: caret_h }, col::ICE);
    }
    unsafe { RestoreDC(hdc, saved) };
}

fn paint_log(app: &App, hdc: HDC, r: R, f: Fonts) {
    if r.h <= 0 {
        return;
    }
    round_fill(hdc, r, col::BG, col::LINE, app.dp(8));
    let saved = unsafe { SaveDC(hdc) };
    unsafe { IntersectClipRect(hdc, r.x + 1, r.y + 1, r.x + r.w - 1, r.y + r.h - 1) };
    let line_h = app.dp(18);
    let lines: Vec<&str> = if app.log_text.is_empty() { Vec::new() } else { app.log_text.split('\n').collect() };
    if lines.is_empty() {
        text(hdc, R { x: r.x + app.dp(10), y: r.y + app.dp(8), w: r.w - app.dp(20), h: line_h }, "Progress will show up here.", f.mono, col::MUTED, DT_LEFT | DT_SINGLELINE | DT_NOPREFIX);
    } else {
        let vis = (r.h - app.dp(8)) / line_h;
        let max_s = (lines.len() as i32 - vis).max(0);
        let scroll = if app.log_follow { max_s } else { app.log_scroll.clamp(0, max_s) };
        // scroll is applied visually; the stored value is updated on wheel / follow at paint of form via field.
        let _ = scroll;
        let scroll = if app.log_follow { max_s } else { app.log_scroll.clamp(0, max_s) };
        for (i, line) in lines.iter().enumerate().skip(scroll as usize).take(vis.max(0) as usize) {
            let y = r.y + app.dp(6) + (i as i32 - scroll) * line_h;
            text(hdc, R { x: r.x + app.dp(10), y, w: r.w - app.dp(20), h: line_h }, line, f.mono, col::TEXT2, DT_LEFT | DT_SINGLELINE | DT_NOPREFIX | DT_END_ELLIPSIS);
        }
    }
    unsafe { RestoreDC(hdc, saved) };
    let _ = app.log_scroll;
}

fn paint_progress(app: &App, hdc: HDC, r: R) {
    round_fill(hdc, r, col::STONE3, col::STONE3, r.h / 2);
    if app.progress < 0 {
        let span = (r.w as f32 * 0.35) as i32;
        let travel = (r.w + span).max(1);
        let x = r.x - span + app.marquee.rem_euclid(travel);
        let saved = unsafe { SaveDC(hdc) };
        unsafe { IntersectClipRect(hdc, r.x, r.y, r.x + r.w, r.y + r.h) };
        fill(hdc, R { x, y: r.y, w: span, h: r.h }, col::EMBER);
        unsafe { RestoreDC(hdc, saved) };
    } else if app.progress > 0 {
        let w = (r.w as i64 * app.progress as i64 / 100) as i32;
        if w > 0 {
            round_fill(hdc, R { x: r.x, y: r.y, w, h: r.h }, col::EMBER, col::EMBER, r.h / 2);
        }
    }
}

fn paint_button(hdc: HDC, r: R, label: &str, primary: bool, hot: bool, pressed: bool, focused: bool, disabled: bool, f: Fonts, app: &App) {
    let (face, text_c, border, shadow) = if disabled {
        (col::STONE3, col::MUTED, col::LINE, col::BG)
    } else if primary {
        let face = if pressed { col::EMBER } else if hot { col::EMBER_HOT } else { col::EMBER };
        (face, col::ON_EMBER, face, col::EMBER_DEEP)
    } else {
        let face = if pressed { col::STONE } else if hot { col::STONE3 } else { col::STONE2 };
        (face, col::TEXT, col::LINE2, col::BG)
    };
    let shift = if pressed && !disabled { app.dp(2) } else { 0 };
    if primary && !disabled {
        fill(hdc, R { x: r.x, y: r.y + app.dp(3), w: r.w, h: r.h }, shadow);
    }
    let face_r = R { x: r.x, y: r.y + shift, w: r.w, h: r.h };
    round_fill(hdc, face_r, face, if focused { col::ICE } else { border }, app.dp(8));
    text(hdc, face_r, label, f.bold, text_c, DT_CENTER | DT_VCENTER | DT_SINGLELINE | DT_NOPREFIX);
}

#[derive(Clone, Copy)]
enum Tone {
    Ok,
    Warn,
    Note,
}

fn kind_color(t: Tone) -> u32 {
    match t {
        Tone::Ok => col::OK,
        Tone::Warn => col::WARN,
        Tone::Note => col::MUTED,
    }
}

fn detect(app: &App) -> (Tone, String) {
    let d = if app.tab == 1 { &app.server_dir.text } else { &app.client_dir.text };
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

fn java_status(app: &App) -> (Tone, String) {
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

fn check_state(app: &App, i: usize) -> (bool, bool) {
    if app.tab == 0 {
        match i {
            0 => (app.profile, app.radio == 0),
            1 => (app.client_example, true),
            _ => (app.client_py, true),
        }
    } else {
        match i {
            0 => (app.server_example, true),
            _ => (app.server_py, true),
        }
    }
}

fn place_cursor(app: &mut App, hdc: HDC, lay: &Lay, x: i32, shift: bool) {
    let font = app.fonts.as_ref().unwrap().ui;
    let field = if app.tab == 1 { &app.server_dir } else { &app.client_dir };
    let pad = app.dp(10);
    let local = x - lay.edit.x - pad + field.scroll;
    let chars = field.chars();
    let mut best = 0;
    let mut best_d = i32::MAX;
    let mut acc = String::new();
    for i in 0..=chars.len() {
        let w = text_width(hdc, font, &acc);
        let d = (w - local).abs();
        if d < best_d {
            best_d = d;
            best = i;
        }
        if i < chars.len() {
            acc.push(chars[i]);
        }
    }
    let field = app.dir_field();
    field.move_to(best, shift);
}

fn text_width(hdc: HDC, font: HFONT, s: &str) -> i32 {
    unsafe {
        SelectObject(hdc, font);
        let w: Vec<u16> = s.encode_utf16().collect();
        if w.is_empty() {
            return 0;
        }
        let mut size = SIZE { cx: 0, cy: 0 };
        GetTextExtentPoint32W(hdc, w.as_ptr(), w.len() as i32, &mut size);
        size.cx
    }
}

fn fill(hdc: HDC, r: R, color: u32) {
    if r.w <= 0 || r.h <= 0 {
        return;
    }
    unsafe {
        let brush = CreateSolidBrush(color);
        let rect = r.to_rect();
        FillRect(hdc, &rect, brush);
        DeleteObject(brush);
    }
}

fn round_fill(hdc: HDC, r: R, fill_c: u32, border: u32, radius: i32) {
    if r.w <= 1 || r.h <= 1 {
        return;
    }
    let rad = radius.min(r.w / 2).min(r.h / 2).max(0);
    unsafe {
        let brush = CreateSolidBrush(fill_c);
        let pen = CreatePen(PS_SOLID as i32, 1, border);
        let old_b = SelectObject(hdc, brush);
        let old_p = SelectObject(hdc, pen);
        RoundRect(hdc, r.x, r.y, r.x + r.w, r.y + r.h, rad * 2, rad * 2);
        SelectObject(hdc, old_b);
        SelectObject(hdc, old_p);
        DeleteObject(brush);
        DeleteObject(pen);
    }
}

fn circle(hdc: HDC, r: R, fill_c: u32, border: u32) {
    unsafe {
        let brush = CreateSolidBrush(fill_c);
        let pen = CreatePen(PS_SOLID as i32, 1, border);
        let old_b = SelectObject(hdc, brush);
        let old_p = SelectObject(hdc, pen);
        Ellipse(hdc, r.x, r.y, r.x + r.w, r.y + r.h);
        SelectObject(hdc, old_b);
        SelectObject(hdc, old_p);
        DeleteObject(brush);
        DeleteObject(pen);
    }
}

fn check_mark(hdc: HDC, r: R, color: u32, thick: i32) {
    unsafe {
        let pen = CreatePen(PS_SOLID as i32, thick, color);
        let old = SelectObject(hdc, pen);
        MoveToEx(hdc, r.x + r.w / 5, r.y + r.h / 2, std::ptr::null_mut());
        LineTo(hdc, r.x + r.w * 2 / 5, r.y + r.h * 3 / 4);
        LineTo(hdc, r.x + r.w * 4 / 5, r.y + r.h / 4);
        SelectObject(hdc, old);
        DeleteObject(pen);
    }
}

fn chevron(hdc: HDC, x: i32, y: i32, s: i32, color: u32) {
    unsafe {
        let pen = CreatePen(PS_SOLID as i32, 1, color);
        let old = SelectObject(hdc, pen);
        MoveToEx(hdc, x, y, std::ptr::null_mut());
        LineTo(hdc, x + s / 2, y + s / 2);
        LineTo(hdc, x + s, y);
        SelectObject(hdc, old);
        DeleteObject(pen);
    }
}

fn text(hdc: HDC, r: R, s: &str, font: HFONT, color: u32, flags: u32) {
    if r.w <= 0 || r.h <= 0 {
        return;
    }
    unsafe {
        let old = SelectObject(hdc, font);
        SetTextColor(hdc, color);
        SetBkMode(hdc, TRANSPARENT as i32);
        let w = wide(s);
        let mut rc = r.to_rect();
        DrawTextW(hdc, w.as_ptr(), -1, &mut rc, flags);
        SelectObject(hdc, old);
    }
}

fn wide(s: &str) -> Vec<u16> {
    s.encode_utf16().chain(std::iter::once(0)).collect()
}

fn res_id(id: u16) -> PCWSTR {
    id as usize as PCWSTR
}

fn xy(lparam: LPARAM) -> (i32, i32) {
    let x = (lparam & 0xffff) as u16 as i16 as i32;
    let y = ((lparam >> 16) & 0xffff) as u16 as i16 as i32;
    (x, y)
}

fn key_down(vk: u16) -> bool {
    unsafe { (GetKeyState(vk as i32) as u16) & 0x8000 != 0 }
}

fn make_font(face: &str, px: i32, weight: i32) -> HFONT {
    unsafe {
        CreateFontW(
            -px.max(1),
            0,
            0,
            0,
            weight,
            0,
            0,
            0,
            DEFAULT_CHARSET as u32,
            OUT_DEFAULT_PRECIS as u32,
            CLIP_DEFAULT_PRECIS as u32,
            CLEARTYPE_QUALITY as u32,
            (DEFAULT_PITCH | FF_DONTCARE) as u32,
            wide(face).as_ptr(),
        )
    }
}

fn message_box(hwnd: HWND, title: &str, text: &str) {
    let t = wide(text);
    let c = wide(title);
    unsafe { MessageBoxW(hwnd, t.as_ptr(), c.as_ptr(), MB_OK | MB_ICONERROR) };
}

fn open_folder(dir: &str) {
    if dir.is_empty() {
        return;
    }
    let op = wide("open");
    let p = wide(dir);
    unsafe { ShellExecuteW(std::ptr::null_mut(), op.as_ptr(), p.as_ptr(), std::ptr::null(), std::ptr::null(), SW_SHOWNORMAL) };
}

fn browse_folder(hwnd: HWND, initial: &str, title: &str) -> Option<String> {
    unsafe {
        let title_w = wide(title);
        let init = wide(initial);
        let mut display = [0u16; 260];
        let mut info: BROWSEINFOW = std::mem::zeroed();
        info.hwndOwner = hwnd;
        info.pszDisplayName = display.as_mut_ptr();
        info.lpszTitle = title_w.as_ptr();
        info.ulFlags = BIF_RETURNONLYFSDIRS | BIF_NEWDIALOGSTYLE | BIF_EDITBOX;
        info.lpfn = Some(browse_cb);
        info.lParam = init.as_ptr() as LPARAM;
        let pidl = SHBrowseForFolderW(&info);
        if pidl.is_null() {
            return None;
        }
        let mut buf = vec![0u16; 32768];
        let ok = SHGetPathFromIDListW(pidl, buf.as_mut_ptr());
        CoTaskMemFree(pidl as *const _);
        if ok == 0 {
            return None;
        }
        Some(from_wide(&buf))
    }
}

unsafe extern "system" fn browse_cb(hwnd: HWND, msg: u32, _lparam: LPARAM, data: LPARAM) -> i32 {
    // BFFM_INITIALIZED = 1, BFFM_SETSELECTIONW = WM_USER + 103
    if msg == 1 {
        SendMessageW(hwnd, WM_USER + 103, 1, data);
    }
    0
}

fn save_zip(hwnd: HWND, current: &str) -> Option<String> {
    let path = PathBuf::from(current);
    let initial_dir = path.parent().filter(|p| !p.as_os_str().is_empty()).map(|p| p.to_path_buf());
    let mut file: Vec<u16> = path.file_name().map(|s| wide(&s.to_string_lossy())).unwrap_or_else(|| wide("Keystone-prism.zip"));
    file.resize(32768, 0);
    let filter = wide("Zip files (*.zip)\0*.zip\0\0");
    let title = wide("Save the Prism instance zip");
    let dir = initial_dir.as_ref().map(|p| wide(&p.display().to_string()));
    let defext = wide("zip");
    unsafe {
        let mut ofn: OPENFILENAMEW = std::mem::zeroed();
        ofn.lStructSize = std::mem::size_of::<OPENFILENAMEW>() as u32;
        ofn.hwndOwner = hwnd;
        ofn.lpstrFilter = filter.as_ptr();
        ofn.lpstrFile = file.as_mut_ptr();
        ofn.nMaxFile = file.len() as u32;
        ofn.lpstrInitialDir = dir.as_ref().map(|d| d.as_ptr()).unwrap_or(std::ptr::null());
        ofn.lpstrTitle = title.as_ptr();
        ofn.Flags = OFN_OVERWRITEPROMPT | OFN_PATHMUSTEXIST | OFN_EXPLORER | OFN_NOCHANGEDIR;
        ofn.lpstrDefExt = defext.as_ptr();
        if GetSaveFileNameW(&mut ofn) == 0 {
            return None;
        }
    }
    let mut p = from_wide(&file);
    if !p.to_lowercase().ends_with(".zip") {
        p.push_str(".zip");
    }
    Some(p)
}

fn from_wide(buf: &[u16]) -> String {
    let end = buf.iter().position(|c| *c == 0).unwrap_or(buf.len());
    String::from_utf16_lossy(&buf[..end])
}

fn get_clipboard(hwnd: HWND) -> Option<String> {
    unsafe {
        if OpenClipboard(hwnd) == 0 {
            return None;
        }
        let h = GetClipboardData(CF_UNICODETEXT as u32);
        let text = if h.is_null() {
            None
        } else {
            let p = GlobalLock(h) as *const u16;
            let s = if p.is_null() { None } else { Some(from_wide(std::slice::from_raw_parts(p, 1 << 20))) };
            // from_wide stops at NUL; the slice is bounded so a missing NUL cannot run forever.
            GlobalUnlock(h);
            s
        };
        CloseClipboard();
        text
    }
}

fn set_clipboard(hwnd: HWND, s: &str) {
    if s.is_empty() {
        return;
    }
    unsafe {
        if OpenClipboard(hwnd) == 0 {
            return;
        }
        EmptyClipboard();
        let w = wide(s);
        let bytes = w.len() * 2;
        let h = GlobalAlloc(GMEM_MOVEABLE, bytes);
        if !h.is_null() {
            let p = GlobalLock(h) as *mut u16;
            if !p.is_null() {
                std::ptr::copy_nonoverlapping(w.as_ptr(), p, w.len());
                GlobalUnlock(h);
                if SetClipboardData(CF_UNICODETEXT as u32, h).is_null() {
                    GlobalFree(h);
                }
            } else {
                GlobalFree(h);
            }
        }
        CloseClipboard();
    }
}

fn load_logo() -> Option<Logo> {
    let bytes = crate::core::res("logo.png").ok()?;
    let mut decoder = png::Decoder::new(std::io::Cursor::new(bytes));
    decoder.set_transformations(png::Transformations::EXPAND);
    let mut reader = decoder.read_info().ok()?;
    let mut buf = vec![0u8; reader.output_buffer_size()];
    let info = reader.next_frame(&mut buf).ok()?;
    let w = info.width as i32;
    let h = info.height as i32;
    if w <= 0 || h <= 0 {
        return None;
    }
    let bpp = if buf.len() >= (w * h * 4) as usize { 4 } else { 3 };
    let mut pixels = Vec::with_capacity((w * h * 4) as usize);
    for i in 0..(w * h) as usize {
        let o = i * bpp;
        if o + 2 >= buf.len() {
            break;
        }
        let r = buf[o];
        let g = buf[o + 1];
        let b = buf[o + 2];
        let a = if bpp == 4 { buf[o + 3] } else { 255 };
        // The mark is drawn on black; key that out so it sits on the window background.
        if a < 16 || (r as u16 + g as u16 + b as u16) < 28 {
            pixels.extend_from_slice(&[0x11, 0x0d, 0x0b, 0xff]);
        } else {
            pixels.extend_from_slice(&[b, g, r, 0xff]);
        }
    }
    Some(Logo { w, h, pixels })
}

fn blit_logo(hdc: HDC, logo: &Logo, dest: R) {
    unsafe {
        let mut bmi: BITMAPINFO = std::mem::zeroed();
        bmi.bmiHeader.biSize = std::mem::size_of::<BITMAPINFOHEADER>() as u32;
        bmi.bmiHeader.biWidth = logo.w;
        bmi.bmiHeader.biHeight = -logo.h;
        bmi.bmiHeader.biPlanes = 1;
        bmi.bmiHeader.biBitCount = 32;
        bmi.bmiHeader.biCompression = BI_RGB;
        StretchDIBits(
            hdc,
            dest.x,
            dest.y,
            dest.w,
            dest.h,
            0,
            0,
            logo.w,
            logo.h,
            logo.pixels.as_ptr() as *const _,
            &bmi,
            DIB_RGB_COLORS,
            SRCCOPY,
        );
    }
}

fn enable_dpi() {
    unsafe {
        let u = GetModuleHandleW(wide("user32.dll").as_ptr());
        if u.is_null() {
            return;
        }
        if let Some(p) = GetProcAddress(u, b"SetProcessDpiAwarenessContext\0".as_ptr()) {
            let f: unsafe extern "system" fn(isize) -> i32 = std::mem::transmute(p);
            f(-4);
        }
    }
}

fn screen_dpi() -> i32 {
    unsafe {
        let hdc = GetDC(std::ptr::null_mut());
        let d = GetDeviceCaps(hdc, LOGPIXELSX as i32);
        ReleaseDC(std::ptr::null_mut(), hdc);
        if d > 0 { d } else { 96 }
    }
}

fn dpi_of(hwnd: HWND) -> i32 {
    unsafe {
        let u = GetModuleHandleW(wide("user32.dll").as_ptr());
        if !u.is_null() {
            if let Some(p) = GetProcAddress(u, b"GetDpiForWindow\0".as_ptr()) {
                let f: unsafe extern "system" fn(HWND) -> u32 = std::mem::transmute(p);
                let d = f(hwnd) as i32;
                if d > 0 {
                    return d;
                }
            }
        }
    }
    screen_dpi()
}

pub fn attach_console() {
    unsafe {
        if AttachConsole(ATTACH_PARENT_PROCESS) == 0 {
            return;
        }
        let h = CreateFileW(
            wide("CONOUT$").as_ptr(),
            GENERIC_WRITE,
            FILE_SHARE_READ | FILE_SHARE_WRITE,
            std::ptr::null(),
            OPEN_EXISTING,
            FILE_ATTRIBUTE_NORMAL,
            std::ptr::null_mut(),
        );
        if h != INVALID_HANDLE_VALUE && !h.is_null() {
            SetStdHandle(STD_OUTPUT_HANDLE, h);
            SetStdHandle(STD_ERROR_HANDLE, h);
            console_write("\n", false);
        }
    }
}

pub fn console_write(s: &str, err: bool) {
    unsafe {
        let stdh = if err { STD_ERROR_HANDLE } else { STD_OUTPUT_HANDLE };
        let h = GetStdHandle(stdh);
        if h.is_null() || h == INVALID_HANDLE_VALUE {
            return;
        }
        let wide_s: Vec<u16> = s.encode_utf16().collect();
        let mut written = 0u32;
        if !wide_s.is_empty()
            && WriteConsoleW(h, wide_s.as_ptr() as *const _, wide_s.len() as u32, &mut written, std::ptr::null_mut()) == 0
        {
            let bytes = s.as_bytes();
            let mut w2 = 0u32;
            WriteFile(h, bytes.as_ptr() as *const _, bytes.len() as u32, &mut w2, std::ptr::null_mut());
        }
    }
}

pub fn fatal(msg: &str) -> ! {
    let t = wide(msg);
    let c = wide("Keystone Installer");
    unsafe { MessageBoxW(std::ptr::null_mut(), t.as_ptr(), c.as_ptr(), MB_OK | MB_ICONERROR) };
    std::process::exit(1);
}
