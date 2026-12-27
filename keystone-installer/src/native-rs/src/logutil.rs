use std::fs::{self, OpenOptions};
use std::io::Write;
use std::path::PathBuf;
use std::sync::Mutex;

use crate::paths::home_dir;

static LOG: Mutex<Option<std::fs::File>> = Mutex::new(None);

/// `%LOCALAPPDATA%\Keystone\installer.log`, or the user cache dir on other systems.
pub fn log_path() -> PathBuf {
    let base = std::env::var_os("LOCALAPPDATA")
        .filter(|v| !v.is_empty())
        .map(PathBuf::from)
        .unwrap_or_else(cache_dir);
    base.join("Keystone").join("installer.log")
}

fn cache_dir() -> PathBuf {
    if let Some(xdg) = std::env::var_os("XDG_CACHE_HOME") {
        if !xdg.is_empty() {
            return PathBuf::from(xdg);
        }
    }
    home_dir().join(".cache")
}

pub fn open_log() {
    let p = log_path();
    if let Some(dir) = p.parent() {
        let _ = fs::create_dir_all(dir);
    }
    if let Ok(st) = fs::metadata(&p) {
        if st.len() > 1 << 20 {
            let old = PathBuf::from(format!("{}.old", p.display()));
            let _ = fs::rename(&p, old);
        }
    }
    if let Ok(f) = OpenOptions::new().create(true).append(true).open(&p) {
        *LOG.lock().unwrap() = Some(f);
    }
}

pub fn log(msg: &str) {
    let line = format!("{} {msg}\n", chrono::Local::now().format("%Y-%m-%d %H:%M:%S"));
    if let Some(f) = LOG.lock().unwrap().as_mut() {
        let _ = f.write_all(line.as_bytes());
        let _ = f.flush();
    }
}

pub fn version_or_unknown() -> String {
    match crate::core::Installer::new(|_| {}) {
        Ok(i) => i.version,
        Err(_) => "?".into(),
    }
}

/// Go's `%q` for a string slice: `["a" "b"]`.
pub fn go_args(args: &[String]) -> String {
    let mut s = String::from("[");
    for (i, a) in args.iter().enumerate() {
        if i > 0 {
            s.push(' ');
        }
        s.push('"');
        for c in a.chars() {
            match c {
                '\\' => s.push_str("\\\\"),
                '"' => s.push_str("\\\""),
                _ => s.push(c),
            }
        }
        s.push('"');
    }
    s.push(']');
    s
}

pub fn panic_message(payload: Box<dyn std::any::Any + Send>) -> String {
    if let Some(s) = payload.downcast_ref::<&str>() {
        return (*s).to_string();
    }
    if let Some(s) = payload.downcast_ref::<String>() {
        return s.clone();
    }
    "unknown panic".into()
}

