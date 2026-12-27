// Embeds the icon, manifest and version info at link time. windres (from mingw-w64) compiles
// them into the exe; nothing patches the PE afterwards.
use std::env;
use std::path::PathBuf;

fn main() {
    println!("cargo:rerun-if-env-changed=KEYSTONE_VERSION");
    let manifest_dir = PathBuf::from(env::var("CARGO_MANIFEST_DIR").unwrap());
    let index = manifest_dir.join("assets/keystone-install/index.properties");
    println!("cargo:rerun-if-changed={}", index.display());
    if !index.is_file() {
        panic!(
            "missing {} — run Gradle :keystone-installer:syncNativeAssets first (it copies the installer libraries into this crate)",
            index.display()
        );
    }

    let target = env::var("TARGET").unwrap_or_default();
    if !target.contains("windows") {
        return;
    }

    let win = manifest_dir.join("../windows");
    let icon = win.join("keystone.ico");
    let manifest = win.join("keystone.manifest");
    println!("cargo:rerun-if-changed={}", icon.display());
    println!("cargo:rerun-if-changed={}", manifest.display());

    let display = env::var("KEYSTONE_VERSION").unwrap_or_else(|_| "0.1.0-SNAPSHOT".to_string());
    let (major, minor, patch, build) = numeric(&display);
    let packed = (major << 48) | (minor << 32) | (patch << 16) | build;

    let mut res = winres::WindowsResource::new();
    // Debian's mingw packages name the tools x86_64-w64-mingw32-windres, not windres.
    let arch = env::var("CARGO_CFG_TARGET_ARCH").unwrap_or_else(|_| "x86_64".into());
    let windres = format!("{arch}-w64-mingw32-windres");
    let ar = format!("{arch}-w64-mingw32-ar");
    if std::process::Command::new(&windres).arg("--version").output().is_ok() {
        res.set_windres_path(&windres);
        res.set_ar_path(&ar);
    }
    res.set_icon(icon.to_str().expect("icon path"));
    res.set_manifest_file(manifest.to_str().expect("manifest path"));
    res.set_language(0x0409);
    res.set("CompanyName", "Keystone Project");
    res.set("FileDescription", "Keystone Installer");
    res.set("FileVersion", &display);
    res.set("ProductVersion", &display);
    res.set("ProductName", "Keystone");
    res.set("InternalName", "Keystone Installer");
    res.set("OriginalFilename", "Keystone-Installer.exe");
    res.set("LegalCopyright", "Keystone contributors. LGPL-3.0-only");
    res.set(
        "Comments",
        "Native installer for the Keystone Minecraft mod loader (no Java needed). Source: https://github.com/Oscarletics/Keystone-Loader",
    );
    res.set_version_info(winres::VersionInfo::FILEVERSION, packed);
    res.set_version_info(winres::VersionInfo::PRODUCTVERSION, packed);
    if let Err(e) = res.compile() {
        panic!("embedding Windows resources failed: {e}. x86_64-w64-mingw32-windres is required (mingw-w64 binutils).");
    }
    // GNU ld drops an unreferenced .rsrc section inside the static lib winres emits.
    // Linking the object file directly keeps the icon, manifest and version info.
    let obj = PathBuf::from(env::var("OUT_DIR").unwrap()).join("resource.o");
    println!("cargo:rustc-link-arg={}", obj.display());
}

/// Leading `major.minor.patch` of a Gradle version such as `0.1.0-SNAPSHOT`.
fn numeric(display: &str) -> (u64, u64, u64, u64) {
    let head = display.split('-').next().unwrap_or(display);
    let mut it = head.split('.');
    let parse = |s: Option<&str>| s.unwrap_or("0").parse::<u64>().unwrap_or(0);
    (parse(it.next()), parse(it.next()), parse(it.next()), 0)
}
