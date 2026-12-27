use std::path::PathBuf;

use crate::core::Installer;
use crate::logutil::{self, log};
use crate::paths::{default_minecraft_dir, default_prism_dir, system_env, Env};

/// Mirrors the Java installer's command line. Returns the exit code.
pub fn cli(args: &[String]) -> i32 {
    crate::platform::attach_console();
    let env = system_env();
    let mut target = "official".to_string();
    let mut dir = String::new();
    let mut mc = String::new();
    let mut profile = true;
    let mut if_missing = false;
    let mut example = false;
    let mut py_example = false;
    let mut i = 0;
    while i < args.len() {
        match args[i].as_str() {
            "--cli" => {}
            "--official" | "--prism" | "--prism-zip" | "--server" => {
                target = args[i][2..].to_string();
            }
            "--dir" => {
                if i + 1 >= args.len() {
                    err("--dir needs a path");
                    return 2;
                }
                i += 1;
                dir = args[i].clone();
            }
            "--minecraft" | "--mc" => {
                if i + 1 >= args.len() {
                    err(&format!("{} needs a version", args[i]));
                    return 2;
                }
                i += 1;
                mc = args[i].clone();
            }
            "--if-missing" => if_missing = true,
            "--no-profile" => profile = false,
            "--example" => example = true,
            "--python-example" => py_example = true,
            "--help" | "-h" | "/?" => {
                help(&env);
                return 0;
            }
            other => {
                err(&format!("Unknown option {other}"));
                help(&env);
                return 2;
            }
        }
        i += 1;
    }
    let mut inst = match Installer::new(|s: &str| {
        out(s);
        log(s);
    }) {
        Ok(i) => i,
        Err(e) => {
            err(&e);
            return 1;
        }
    };
    inst.include_example = example;
    inst.include_python_example = py_example;
    if !mc.is_empty() {
        if let Err(e) = inst.select(&mc) {
            err(&e);
            return 2;
        }
    }
    out(&format!(
        "Keystone installer {} for Minecraft {} (Java {})",
        inst.version,
        inst.minecraft,
        inst.java()
    ));
    let chosen = |def: PathBuf| -> PathBuf {
        if dir.is_empty() {
            def
        } else {
            PathBuf::from(&dir)
        }
    };
    let result = match target.as_str() {
        "official" => inst.install_official(&chosen(default_minecraft_dir(&env)), profile),
        "prism" => inst.install_prism(&chosen(default_prism_dir(&env))).map(|_| ()),
        "server" => inst.install_server(&chosen(PathBuf::from(".")), if_missing),
        _ => inst.export_prism_zip(&chosen(PathBuf::from(format!("Keystone-{}-prism.zip", inst.minecraft)))),
    };
    if let Err(e) = result {
        log(&format!("install failed: {e}"));
        err(&format!("Install failed: {e}"));
        return 1;
    }
    0
}

fn out(s: &str) {
    crate::platform::console_write(&format!("{s}\n"), false);
}

fn err(s: &str) {
    crate::platform::console_write(&format!("{s}\n"), true);
}

fn help(env: &Env) {
    let exe = std::env::args().next().map(|a| {
        PathBuf::from(&a).file_name().map(|n| n.to_string_lossy().into_owned()).unwrap_or(a)
    });
    let exe = exe.unwrap_or_else(|| "keystone-installer".into());
    out(&format!(
        "Usage: {exe} [--official | --prism | --prism-zip | --server] [--minecraft VERSION] [--dir PATH] [--no-profile] [--example] [--python-example]\n  \
--minecraft  Minecraft version: {} (default: the first)\n  \
--official   install into the Minecraft Launcher (default); --dir = .minecraft folder (default {})\n  \
--prism      create a Prism Launcher instance; --dir = Prism data folder (default {})\n  \
--prism-zip  write an importable Prism instance zip; --dir = zip file\n  \
--server     set up a dedicated server (downloads it from Mojang); --dir = server folder (default .)\n  \
--no-profile don't add a profile to launcher_profiles.json\n  \
--example    also install the example mods Glow Berries and Starloom\n  \
--python-example  also install the Python example mods Python Berries and Starloom (Python) (downloads GraalPy, ~200 MB, on first start)\n\
Without options the installer window opens. Log: {}",
        supported().join(", "),
        default_minecraft_dir(env).display(),
        default_prism_dir(env).display(),
        logutil::log_path().display()
    ));
}

fn supported() -> Vec<String> {
    match Installer::new(|_| {}) {
        Ok(i) => i.supported,
        Err(_) => Vec::new(),
    }
}
