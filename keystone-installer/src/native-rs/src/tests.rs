use std::collections::HashMap;
use std::fs::{self, File};
use std::io::{Cursor, Read, Write};
use std::net::TcpListener;
use std::path::{Path, PathBuf};
use std::process::Command;
use std::sync::{Arc, Mutex};
use std::thread;

use regex::bytes::Regex;
use sha1::Digest;
use zip::write::SimpleFileOptions;
use zip::CompressionMethod;
use zip::ZipWriter;

use crate::core::Installer;
use crate::paths::{self, default_minecraft_dir, default_prism_dir, exists, find_java, Env};

fn new_in(example: bool) -> Installer {
    let mut inst = Installer::new(|s| eprintln!("{s}")).expect("installer assets");
    inst.include_example = example;
    inst.include_python_example = example;
    inst
}

fn java_jar() -> Option<String> {
    std::env::var("KEYSTONE_INSTALLER_JAR").ok().filter(|s| !s.is_empty())
}

fn require_java_jar() {
    if java_jar().is_none() {
        panic!(
            "KEYSTONE_INSTALLER_JAR is required for the Java comparison tests. Gradle nativeTest sets it and passes --include-ignored."
        );
    }
}

fn run_java(args: &[String]) {
    let jar = java_jar().expect("KEYSTONE_INSTALLER_JAR");
    let java = std::env::var("JAVA_HOME")
        .ok()
        .map(|h| PathBuf::from(h).join("bin").join("java"))
        .filter(|p| p.is_file())
        .unwrap_or_else(|| PathBuf::from("java"));
    let out = Command::new(java).arg("-jar").arg(jar).args(args).output().expect("spawn java");
    if !out.status.success() {
        panic!(
            "java installer failed: {}\n{}{}",
            out.status,
            String::from_utf8_lossy(&out.stdout),
            String::from_utf8_lossy(&out.stderr)
        );
    }
}

fn stamps() -> Regex {
    Regex::new(r#""(time|releaseTime|created|lastUsed)": "[^"]+""#).unwrap()
}

fn tree(dir: &Path) -> HashMap<String, Vec<u8>> {
    let mut m = HashMap::new();
    walk(dir, dir, &mut m);
    m
}

fn walk(dir: &Path, root: &Path, m: &mut HashMap<String, Vec<u8>>) {
    let rel = dir.strip_prefix(root).unwrap();
    let rel_s = if rel.as_os_str().is_empty() {
        "./".to_string()
    } else {
        format!("{}/", rel.to_string_lossy().replace('\\', "/"))
    };
    if dir.is_dir() {
        m.insert(rel_s, Vec::new());
        let mut ents: Vec<_> = fs::read_dir(dir).unwrap().map(|e| e.unwrap()).collect();
        ents.sort_by_key(|e| e.file_name());
        for e in ents {
            let p = e.path();
            if p.is_dir() {
                walk(&p, root, m);
            } else {
                let rel = p.strip_prefix(root).unwrap().to_string_lossy().replace('\\', "/");
                let b = fs::read(&p).unwrap();
                m.insert(rel, stamps().replace_all(&b, b"\"$1\": \"T\"").into_owned());
            }
        }
    }
}

fn same(java: &HashMap<String, Vec<u8>>, native: &HashMap<String, Vec<u8>>) {
    let mut problems = Vec::new();
    for (k, v) in java {
        match native.get(k) {
            None => problems.push(format!("missing in Rust output: {k}")),
            Some(n) if n != v => problems.push(format!("differs: {k}\n--- java\n{}\n--- rust\n{}", show(v), show(n))),
            _ => {}
        }
    }
    for k in native.keys() {
        if !java.contains_key(k) {
            problems.push(format!("extra in Rust output: {k}"));
        }
    }
    if java.len() < 3 {
        problems.push(format!("suspiciously few files: {}", java.len()));
    }
    if !problems.is_empty() {
        panic!("{}", problems.join("\n"));
    }
}

fn show(b: &[u8]) -> String {
    match String::from_utf8(b.to_vec()) {
        Ok(s) if s.len() < 4000 && !s.chars().any(|c| c == '\0') => s,
        _ => format!("<{} bytes>", b.len()),
    }
}

fn zip_tree(path: &Path) -> HashMap<String, Vec<u8>> {
    let f = File::open(path).unwrap();
    let mut z = zip::ZipArchive::new(f).unwrap();
    let mut m = HashMap::new();
    for i in 0..z.len() {
        let mut e = z.by_index(i).unwrap();
        let name = e.name().to_string();
        let mut b = Vec::new();
        e.read_to_end(&mut b).unwrap();
        m.insert(name, b);
    }
    m
}

const EXISTING_PROFILES: &str =
    "{\n  \"profiles\" : {\n    \"abc\" : {\n      \"name\" : \"\",\n      \"type\" : \"latest-release\"\n    }\n  },\n  \"version\" : 3\n}\n";

#[test]
#[ignore = "needs KEYSTONE_INSTALLER_JAR to compare with the Java installer"]
fn official_matches_java() {
    require_java_jar();
    let cases = [
        ("existing profiles, twice", EXISTING_PROFILES, vec!["--example".into(), "--python-example".into()], true, true),
        ("no profiles file", "", vec![], true, false),
        ("empty profiles", "{\"profiles\":{},\"version\":3}", vec![], true, false),
        ("no profile", EXISTING_PROFILES, vec!["--no-profile".into()], false, false),
    ];
    for (name, profiles, args, profile, twice) in cases {
        let j = tempfile::tempdir().unwrap();
        let g = tempfile::tempdir().unwrap();
        for d in [j.path(), g.path()] {
            if !profiles.is_empty() {
                fs::write(d.join("launcher_profiles.json"), profiles).unwrap();
            }
        }
        let example = !args.is_empty() && args[0] == "--example";
        let n = if twice { 2 } else { 1 };
        for _ in 0..n {
            let mut ja = vec!["--official".into(), "--dir".into(), j.path().display().to_string()];
            ja.extend(args.iter().cloned());
            run_java(&ja);
            new_in(example).install_official(g.path(), profile).unwrap();
        }
        same(&tree(j.path()), &tree(g.path()));
        if twice {
            let files = tree(g.path());
            let text = String::from_utf8_lossy(files.get("launcher_profiles.json").unwrap());
            let count = text.matches("\"keystone-26.4.1\": {").count();
            assert_eq!(count, 1, "{name}: profile duplicated");
        }
    }
}

#[test]
#[ignore = "needs KEYSTONE_INSTALLER_JAR to compare with the Java installer"]
fn prism_matches_java() {
    require_java_jar();
    let j = tempfile::tempdir().unwrap();
    let g = tempfile::tempdir().unwrap();
    for d in [j.path(), g.path()] {
        fs::create_dir_all(d.join("instances")).unwrap();
    }
    for _ in 0..2 {
        run_java(&[
            "--prism".into(),
            "--dir".into(),
            j.path().display().to_string(),
            "--example".into(),
            "--python-example".into(),
        ]);
        new_in(true).install_prism(g.path()).unwrap();
    }
    same(&tree(j.path()), &tree(g.path()));
}

#[test]
#[ignore = "needs KEYSTONE_INSTALLER_JAR to compare with the Java installer"]
fn prism_zip_matches_java() {
    require_java_jar();
    for ex in [false, true] {
        let d = tempfile::tempdir().unwrap();
        let mut args = vec!["--prism-zip".into(), "--dir".into(), d.path().join("j.zip").display().to_string()];
        if ex {
            args.push("--example".into());
            args.push("--python-example".into());
        }
        run_java(&args);
        new_in(ex).export_prism_zip(&d.path().join("g.zip")).unwrap();
        same(&zip_tree(&d.path().join("j.zip")), &zip_tree(&d.path().join("g.zip")));
    }
}

#[test]
#[ignore = "needs KEYSTONE_INSTALLER_JAR to compare with the Java installer"]
fn server_matches_java() {
    require_java_jar();
    let j = tempfile::tempdir().unwrap();
    let g = tempfile::tempdir().unwrap();
    for d in [j.path(), g.path()] {
        let mc = d.join(".keystone").join("minecraft");
        fs::create_dir_all(mc.join("libraries").join("com").join("x").join("1")).unwrap();
        fs::write(mc.join("game.jar"), b"game").unwrap();
        fs::write(mc.join("libraries").join("com").join("x").join("1").join("x-1.jar"), b"lib").unwrap();
    }
    run_java(&[
        "--server".into(),
        "--dir".into(),
        j.path().display().to_string(),
        "--example".into(),
        "--python-example".into(),
    ]);
    new_in(true).install_server(g.path(), false).unwrap();
    same(&tree(j.path()), &tree(g.path()));
}

#[test]
fn missing_folder() {
    let err = new_in(false).install_official(&tempfile::tempdir().unwrap().path().join("nope"), true).unwrap_err();
    assert!(err.contains("does not exist. Start the Minecraft Launcher once"), "{err}");
    assert!(new_in(false).install_prism(tempfile::tempdir().unwrap().path()).is_err());
}

#[test]
fn bad_profiles_file() {
    let d = tempfile::tempdir().unwrap();
    fs::write(d.path().join("launcher_profiles.json"), br#"{"x":1}"#).unwrap();
    let err = new_in(false).install_official(d.path(), true).unwrap_err();
    assert!(err.contains("no \"profiles\""), "{err}");
}

fn fake_mojang(mc: &str, corrupt: bool) -> String {
    let mut cursor = Cursor::new(Vec::new());
    {
        let mut z = ZipWriter::new(&mut cursor);
        let opts = SimpleFileOptions::default().compression_method(CompressionMethod::Deflated);
        z.start_file(format!("META-INF/versions/{mc}/server-{mc}.jar"), opts).unwrap();
        z.write_all(b"game").unwrap();
        z.start_file("META-INF/libraries/com/y/2/y-2.jar", opts).unwrap();
        z.write_all(b"lib").unwrap();
        z.finish().unwrap();
    }
    let bundle = cursor.into_inner();
    let sum = sha1::Sha1::digest(&bundle);
    let mut sha = hex_of(&sum);
    if corrupt {
        sha = "0".repeat(40);
    }
    let listener = TcpListener::bind("127.0.0.1:0").unwrap();
    let port = listener.local_addr().unwrap().port();
    let base = format!("http://127.0.0.1:{port}");
    let manifest = format!(
        r#"{{"versions": [{{"id": "1.0", "url": "x"}}, {{"id": "{mc}", "type": "release", "url": "{base}/v.json", "sha1": "a"}}]}}"#
    );
    let meta = format!(
        r#"{{"downloads": {{"client": {{"sha1": "b", "url": "c"}}, "server": {{"sha1": "{sha}", "size": {}, "url": "{base}/server.jar"}}}}}}"#,
        bundle.len()
    );
    thread::spawn(move || {
        for conn in listener.incoming() {
            let mut conn = match conn {
                Ok(c) => c,
                Err(_) => continue,
            };
            let mut buf = [0u8; 2048];
            let _ = conn.read(&mut buf);
            let req = String::from_utf8_lossy(&buf);
            let path = req.split_whitespace().nth(1).unwrap_or("/");
            let body: Vec<u8> = match path {
                "/manifest" => manifest.as_bytes().to_vec(),
                "/v.json" => meta.as_bytes().to_vec(),
                "/server.jar" => bundle.clone(),
                _ => {
                    let _ = conn.write_all(b"HTTP/1.1 404 Not Found\r\nContent-Length: 0\r\nConnection: close\r\n\r\n");
                    continue;
                }
            };
            let header = format!("HTTP/1.1 200 OK\r\nContent-Length: {}\r\nConnection: close\r\n\r\n", body.len());
            let _ = conn.write_all(header.as_bytes());
            let _ = conn.write_all(&body);
        }
    });
    format!("{base}/manifest")
}

fn hex_of(bytes: &[u8]) -> String {
    bytes.iter().map(|b| format!("{b:02x}")).collect()
}

#[test]
fn server_download() {
    let mut inst = new_in(false);
    inst.mojang_manifest = fake_mojang(&inst.minecraft.clone(), false);
    let d = tempfile::tempdir().unwrap().path().join("srv");
    inst.install_server(&d, false).unwrap();
    for f in [".keystone/minecraft/game.jar", ".keystone/minecraft/libraries/com/y/2/y-2.jar", "start.bat", "start.sh", "mods"] {
        assert!(exists(&d.join(f)), "missing {f}");
    }
    let args = fs::read_to_string(d.join(".keystone").join("server.args")).unwrap();
    assert!(args.contains(".keystone/minecraft/libraries/com/y/2/y-2.jar"), "{args}");
    inst.install_server(&d, true).unwrap();
}

#[test]
fn server_download_sha_mismatch() {
    let mut inst = new_in(false);
    inst.mojang_manifest = fake_mojang(&inst.minecraft.clone(), true);
    let d = tempfile::tempdir().unwrap();
    let err = inst.install_server(d.path(), false).unwrap_err();
    assert!(err.contains("SHA-1 mismatch"), "{err}");
    assert!(!exists(&d.path().join(".keystone").join("minecraft").join("game.jar")));
}

#[test]
fn windows_home_prefers_userprofile() {
    assert_eq!(paths::home_env_keys_for("windows"), ["USERPROFILE", "HOME"]);
    assert_eq!(paths::home_env_keys_for("linux"), ["HOME", "USERPROFILE"]);
}

#[test]
fn windows_paths() {
    let _guard = paths::override_os("windows");
    let root_dir = tempfile::tempdir().unwrap();
    let root = root_dir.path().to_path_buf();
    let map = Arc::new(Mutex::new(HashMap::from([
        ("APPDATA".to_string(), root.join("Roaming").display().to_string()),
        ("LOCALAPPDATA".to_string(), root.join("Local").display().to_string()),
    ])));
    let map2 = Arc::clone(&map);
    let env = Env {
        home: root.clone(),
        getenv: Arc::new(move |k| map2.lock().unwrap().get(k).cloned().unwrap_or_default()),
        exe_dir: root.join("dl"),
    };
    assert_eq!(default_minecraft_dir(&env), root.join("Roaming").join(".minecraft"));
    assert_eq!(default_prism_dir(&env), root.join("Roaming").join("PrismLauncher"), "default prism");
    fs::create_dir_all(root.join("dl").join("PrismLauncher").join("instances")).unwrap();
    assert_eq!(default_prism_dir(&env), root.join("dl").join("PrismLauncher"), "portable prism");
    let jdk = root.join("PF").join("Eclipse Adoptium").join("jdk-25.0.1+8");
    fs::create_dir_all(&jdk).unwrap();
    fs::write(jdk.join("release"), "JAVA_VERSION=\"25.0.1\"\n").unwrap();
    let old8 = root.join("PF").join("Java").join("jre1.8.0_401");
    fs::create_dir_all(&old8).unwrap();
    fs::write(old8.join("release"), "JAVA_VERSION=\"1.8.0_401\"\n").unwrap();
    map.lock().unwrap().insert("ProgramFiles".into(), root.join("PF").display().to_string());
    let got = find_java(&env);
    assert!(got.len() == 2 && got[0].major == 25 && got[1].major == 8, "java: {got:?}");
}

#[test]
#[ignore = "needs KEYSTONE_INSTALLER_JAR to compare with the Java installer"]
fn every_version_matches_java() {
    require_java_jar();
    let inst = new_in(false);
    assert!(inst.supported.len() >= 3, "expected 26.x, 1.21.1 and 1.20.1, got {:?}", inst.supported);
    for mc in &inst.supported {
        let d = tempfile::tempdir().unwrap();
        run_java(&[
            "--prism-zip".into(),
            "--minecraft".into(),
            mc.clone(),
            "--dir".into(),
            d.path().join("j.zip").display().to_string(),
        ]);
        let mut g = new_in(false);
        g.select(mc).unwrap();
        g.export_prism_zip(&d.path().join("g.zip")).unwrap();
        let z = zip_tree(&d.path().join("g.zip"));
        same(&zip_tree(&d.path().join("j.zip")), &z);
        let cfg = String::from_utf8(z.get("instance.cfg").unwrap().clone()).unwrap();
        let native = cfg.contains("--enable-native-access");
        let want = g.java() >= 25;
        assert!(
            native == want && cfg.contains(&format!("Needs Java {}", g.java())),
            "instance.cfg for {mc} (Java {}):\n{cfg}",
            g.java()
        );
    }
    assert!(inst.clone().select("1.8.9").is_err(), "Select accepted an unsupported version");
}
