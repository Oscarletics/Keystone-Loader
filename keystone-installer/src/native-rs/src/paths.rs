//! Default folders and Java detection. `current_os` can be overridden in tests so the Windows
//! layout is checked on Linux; path separators stay those of the host, matching the Go tests.
use std::fs;
use std::path::{Component, Path, PathBuf};
use std::sync::{Arc, Mutex};

static OS_OVERRIDE: Mutex<Option<&'static str>> = Mutex::new(None);

#[cfg_attr(not(test), allow(dead_code))]
pub struct OsGuard;
impl Drop for OsGuard {
    fn drop(&mut self) {
        *OS_OVERRIDE.lock().unwrap() = None;
    }
}

#[cfg_attr(not(test), allow(dead_code))]
pub fn override_os(os: &'static str) -> OsGuard {
    *OS_OVERRIDE.lock().unwrap() = Some(os);
    OsGuard
}

pub fn current_os() -> String {
    OS_OVERRIDE
        .lock()
        .unwrap()
        .map(|s| s.to_string())
        .unwrap_or_else(|| match std::env::consts::OS {
            "macos" => "darwin".to_string(),
            other => other.to_string(),
        })
}

pub struct Env {
    pub home: PathBuf,
    pub getenv: Arc<dyn Fn(&str) -> String + Send + Sync>,
    pub exe_dir: PathBuf,
}

pub fn system_env() -> Env {
    let exe_dir = std::env::current_exe()
        .ok()
        .and_then(|p| p.parent().map(|d| d.to_path_buf()))
        .unwrap_or_default();
    Env { home: home_dir(), getenv: Arc::new(|k| std::env::var(k).unwrap_or_default()), exe_dir }
}

/// Home-directory environment variables, most preferred first.
/// On Windows this follows Go's `os.UserHomeDir`, which reads `USERPROFILE` ahead of `HOME`.
pub fn home_env_keys_for(os: &str) -> &'static [&'static str] {
    if os == "windows" {
        &["USERPROFILE", "HOME"]
    } else {
        &["HOME", "USERPROFILE"]
    }
}

pub fn home_dir() -> PathBuf {
    let os = if cfg!(windows) { "windows" } else { "unix" };
    for key in home_env_keys_for(os) {
        if let Some(h) = std::env::var_os(key) {
            if !h.is_empty() {
                return PathBuf::from(h);
            }
        }
    }
    PathBuf::new()
}

fn nonempty(env: &Env, key: &str) -> Option<String> {
    let v = (env.getenv)(key);
    if v.is_empty() {
        None
    } else {
        Some(v)
    }
}

fn app_data(env: &Env) -> PathBuf {
    if let Some(v) = nonempty(env, "APPDATA") {
        return PathBuf::from(v);
    }
    env.home.join("AppData").join("Roaming")
}

pub fn is_dir(p: &Path) -> bool {
    fs::metadata(p).map(|m| m.is_dir()).unwrap_or(false)
}

pub fn is_file(p: &Path) -> bool {
    fs::metadata(p).map(|m| m.is_file()).unwrap_or(false)
}

pub fn exists(p: &Path) -> bool {
    fs::metadata(p).is_ok()
}

/// The default `.minecraft` folder for this OS.
pub fn default_minecraft_dir(env: &Env) -> PathBuf {
    match current_os().as_str() {
        "windows" => app_data(env).join(".minecraft"),
        "darwin" => env.home.join("Library").join("Application Support").join("minecraft"),
        _ => env.home.join(".minecraft"),
    }
}

/// Possible Prism Launcher data folders, most likely first.
pub fn prism_candidates(env: &Env) -> Vec<PathBuf> {
    match current_os().as_str() {
        "windows" => {
            let mut c = vec![app_data(env).join("PrismLauncher")];
            if let Some(la) = nonempty(env, "LOCALAPPDATA") {
                c.push(PathBuf::from(la).join("Programs").join("PrismLauncher"));
            }
            c.push(env.home.join("scoop").join("persist").join("prismlauncher"));
            c.push(env.home.join("Desktop").join("PrismLauncher"));
            if !env.exe_dir.as_os_str().is_empty() {
                c.push(env.exe_dir.join("PrismLauncher"));
                c.push(env.exe_dir.clone());
            }
            c
        }
        "darwin" => vec![env.home.join("Library").join("Application Support").join("PrismLauncher")],
        _ => {
            let xdg = nonempty(env, "XDG_DATA_HOME")
                .unwrap_or_else(|| env.home.join(".local").join("share").to_string_lossy().into_owned());
            vec![
                PathBuf::from(xdg).join("PrismLauncher"),
                env.home
                    .join(".var")
                    .join("app")
                    .join("org.prismlauncher.PrismLauncher")
                    .join("data")
                    .join("PrismLauncher"),
            ]
        }
    }
}

/// The first candidate with an `instances` folder, else the first candidate.
pub fn default_prism_dir(env: &Env) -> PathBuf {
    let c = prism_candidates(env);
    for d in &c {
        if is_dir(&d.join("instances")) {
            return d.clone();
        }
    }
    c.into_iter().next().unwrap_or_else(|| env.home.clone())
}

#[derive(Clone, Debug)]
pub struct JavaFound {
    pub home: PathBuf,
    pub major: i32,
}

/// Reads `<home>/release` (nothing is executed).
pub fn java_major(home: &Path) -> i32 {
    let text = match fs::read_to_string(home.join("release")) {
        Ok(t) => t,
        Err(_) => return -1,
    };
    static RE: std::sync::LazyLock<regex::Regex> = std::sync::LazyLock::new(|| {
        regex::Regex::new(r#"JAVA_VERSION="(\d+)(?:\.(\d+))?"#).unwrap()
    });
    let Some(m) = RE.captures(&text) else { return -1 };
    let mut major: i32 = m.get(1).unwrap().as_str().parse().unwrap_or(0);
    if major == 1 {
        if let Some(minor) = m.get(2) {
            major = minor.as_str().parse().unwrap_or(major);
        }
    }
    major
}

fn parent_dir(p: &Path) -> PathBuf {
    match p.parent() {
        Some(d) if !d.as_os_str().is_empty() => d.to_path_buf(),
        _ => PathBuf::from("."),
    }
}

fn clean_key(p: &Path) -> String {
    let mut out = PathBuf::new();
    for c in p.components() {
        match c {
            Component::CurDir => {}
            Component::ParentDir => {
                out.pop();
            }
            other => out.push(other.as_os_str()),
        }
    }
    out.to_string_lossy().to_lowercase()
}

/// Installed Java runtimes, newest first.
pub fn find_java(env: &Env) -> Vec<JavaFound> {
    let mut roots: Vec<PathBuf> = Vec::new();
    if let Some(jh) = nonempty(env, "JAVA_HOME") {
        roots.push(PathBuf::from(jh));
    }
    let path = (env.getenv)("PATH");
    for p in std::env::split_paths(&path) {
        if is_file(&p.join("java")) || is_file(&p.join("java.exe")) {
            let resolved = fs::canonicalize(&p).unwrap_or(p);
            roots.push(parent_dir(&resolved));
        }
    }
    let mut parents = vec![
        PathBuf::from("/usr/lib/jvm"),
        PathBuf::from("/opt"),
        PathBuf::from("/Library/Java/JavaVirtualMachines"),
        env.home.join(".jdks"),
        env.home.join(".sdkman").join("candidates").join("java"),
        env.home.join(".local").join("share").join("PrismLauncher").join("java"),
        env.home.clone(),
    ];
    for key in ["ProgramFiles", "ProgramFiles(x86)", "LOCALAPPDATA"] {
        if let Some(v) = nonempty(env, key) {
            for vendor in [
                "Java",
                "Eclipse Adoptium",
                "Microsoft",
                "Zulu",
                "Amazon Corretto",
                "BellSoft",
                "Programs\\Eclipse Adoptium",
            ] {
                parents.push(PathBuf::from(&v).join(vendor));
            }
        }
    }
    if current_os() == "windows" {
        let ad = app_data(env);
        parents.push(ad.join("PrismLauncher").join("java"));
        parents.push(ad.join(".minecraft").join("runtime"));
    }
    for p in &parents {
        let rd = match fs::read_dir(p) {
            Ok(rd) => rd,
            Err(_) => continue,
        };
        for ent in rd.flatten() {
            let ft = match ent.file_type() {
                Ok(ft) => ft,
                Err(_) => continue,
            };
            if ft.is_dir() {
                let name = ent.path();
                roots.push(name.clone());
                roots.push(name.join("Contents").join("Home"));
            }
        }
    }
    let mut seen = std::collections::HashSet::new();
    let mut out = Vec::new();
    for r in roots {
        let major = java_major(&r);
        let key = clean_key(&r);
        if major > 0 && seen.insert(key) {
            out.push(JavaFound { home: r, major });
        }
    }
    out.sort_by(|a, b| b.major.cmp(&a.major));
    out
}
