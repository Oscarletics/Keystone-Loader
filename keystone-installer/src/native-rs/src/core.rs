//! Install logic, a port of the Java installer (`dev.keystone.installer.Installer`).
//! The tests compare the files this writes with the files the jar writes.
use std::collections::HashMap;
use std::fs::{self, File};
use std::io::{Cursor, Read, Write};
use std::path::{Path, PathBuf};
use std::sync::{Arc, LazyLock};
use std::time::Duration;

use include_dir::{include_dir, Dir};
use sha1::Digest;

use crate::paths::{exists, is_dir, is_file};

static ASSETS: Dir<'_> = include_dir!("$CARGO_MANIFEST_DIR/assets/keystone-install");

const MOJANG_MANIFEST: &str = "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json";

pub struct Installer {
    pub version: String,
    pub minecraft: String,
    libraries: Vec<String>,
    pub supported: Vec<String>,
    java_for: HashMap<String, i32>,
    pub include_example: bool,
    pub include_python_example: bool,
    log: Arc<dyn Fn(&str) + Send + Sync>,
    pub mojang_manifest: String,
}

impl Clone for Installer {
    fn clone(&self) -> Self {
        Self {
            version: self.version.clone(),
            minecraft: self.minecraft.clone(),
            libraries: self.libraries.clone(),
            supported: self.supported.clone(),
            java_for: self.java_for.clone(),
            include_example: self.include_example,
            include_python_example: self.include_python_example,
            log: Arc::clone(&self.log),
            mojang_manifest: self.mojang_manifest.clone(),
        }
    }
}

impl Installer {
    pub fn new<F>(log: F) -> Result<Self, String>
    where
        F: Fn(&str) + Send + Sync + 'static,
    {
        let text = String::from_utf8_lossy(&res("index.properties")?).into_owned();
        let p = parse_props(&text);
        let version = p.get("version").cloned().unwrap_or_default();
        let minecraft = p.get("minecraft").cloned().unwrap_or_default();
        let libraries = split_comma(p.get("libraries").map(String::as_str).unwrap_or(""));
        let mut java_for = HashMap::new();
        for (k, v) in &p {
            if let Some(mc) = k.strip_prefix("java.") {
                if let Ok(n) = v.parse::<i32>() {
                    java_for.insert(mc.to_string(), n);
                }
            }
        }
        let supported = match p.get("supported").map(String::as_str) {
            Some(s) if !s.is_empty() => split_comma(s),
            _ => vec![minecraft.clone()],
        };
        Ok(Self {
            version,
            minecraft,
            libraries,
            supported,
            java_for,
            include_example: false,
            include_python_example: false,
            log: Arc::new(log),
            mojang_manifest: MOJANG_MANIFEST.to_string(),
        })
    }

    pub fn set_log<F>(&mut self, log: F)
    where
        F: Fn(&str) + Send + Sync + 'static,
    {
        self.log = Arc::new(log);
    }

    fn say(&self, msg: &str) {
        (self.log)(msg);
    }

    /// Chooses the Minecraft version to install for (one of `supported`).
    pub fn select(&mut self, mc: &str) -> Result<(), String> {
        if self.supported.iter().any(|s| s == mc) {
            self.minecraft = mc.to_string();
            Ok(())
        } else {
            Err(format!(
                "Keystone {} supports Minecraft {}, not {mc}",
                self.version,
                self.supported.join(", ")
            ))
        }
    }

    /// Java major version the selected Minecraft version needs.
    pub fn java(&self) -> i32 {
        self.java_for.get(&self.minecraft).copied().unwrap_or(25)
    }

    /// Java 25 (Minecraft 26.x) needs the native-access flags; Java 17/21 would refuse to start with them.
    fn jvm_args(&self) -> String {
        let mut a = format!("-Dkeystone.gameVersion={}", self.minecraft);
        if self.java() >= 25 {
            a.push_str(" --enable-native-access=ALL-UNNAMED --sun-misc-unsafe-memory-access=allow");
        }
        a
    }

    pub fn version_id(&self) -> String {
        format!("keystone-{}-{}", self.version, self.minecraft)
    }

    fn timestamp(&self) -> String {
        let s = chrono::Local::now().format("%Y-%m-%dT%H:%M:%S%.3f%:z").to_string();
        s.replace("+00:00", "Z")
    }

    /// Writes the version JSON and libraries into the `.minecraft` folder, and optionally a profile.
    pub fn install_official(&self, mc_dir: &Path, profile: bool) -> Result<(), String> {
        if !is_dir(mc_dir) {
            return Err(format!(
                "{} does not exist. Start the Minecraft Launcher once, or choose the right folder.",
                mc_dir.display()
            ));
        }
        let mut libs = Vec::new();
        for f in &self.libraries {
            let c = coords(f, &self.version);
            let out = mc_dir
                .join("libraries")
                .join(c[0].replace('.', "/"))
                .join(&c[1])
                .join(&c[2])
                .join(format!("{}-{}.jar", c[1], c[2]));
            copy_res(&format!("libraries/{f}"), &out)?;
            libs.push(format!("    {{\"name\": {}}}", q(&format!("{}:{}:{}", c[0], c[1], c[2]))));
        }
        let jvm: Vec<String> = self.jvm_args().split(' ').map(q).collect();
        let now = self.timestamp();
        let json = format!(
            "{{\n  \"id\": {id},\n  \"inheritsFrom\": {mc},\n  \"type\": \"release\",\n  \"time\": {now},\n  \"releaseTime\": {now},\n  \"mainClass\": \"dev.keystone.loader.launch.KeystoneLauncher\",\n  \"arguments\": {{\"game\": [], \"jvm\": [{jvm}]}},\n  \"libraries\": [\n{libs}\n  ]\n}}\n",
            id = q(&self.version_id()),
            mc = q(&self.minecraft),
            now = q(&now),
            jvm = jvm.join(", "),
            libs = libs.join(",\n"),
        );
        let vdir = mc_dir.join("versions").join(self.version_id());
        fs::create_dir_all(&vdir).map_err(|e| e.to_string())?;
        let vf = vdir.join(format!("{}.json", self.version_id()));
        fs::write(&vf, json.as_bytes()).map_err(|e| e.to_string())?;
        self.say(&format!("Wrote {}", vf.display()));
        self.example(&mc_dir.join("mods"))?;
        if profile {
            self.add_profile(mc_dir, &now)?;
        }
        self.say(&format!(
            "Done. Open the Minecraft Launcher and pick the \"Keystone {}\" installation. Put mods in {}",
            self.minecraft,
            mc_dir.join("mods").display()
        ));
        Ok(())
    }

    fn add_profile(&self, mc_dir: &Path, now: &str) -> Result<(), String> {
        let f = mc_dir.join("launcher_profiles.json");
        let old = fs::read(&f).ok();
        let exists = old.is_some();
        let mut text = match &old {
            Some(b) => String::from_utf8_lossy(b).into_owned(),
            None => "{\n  \"profiles\": {\n  },\n  \"version\": 3\n}\n".to_string(),
        };
        let key = format!("keystone-{}", self.minecraft);
        let profile = format!(
            "{}: {{\n      \"name\": {},\n      \"type\": \"custom\",\n      \"created\": {},\n      \"lastUsed\": {},\n      \"icon\": \"Furnace\",\n      \"lastVersionId\": {}\n    }}",
            q(&key),
            q(&format!("Keystone {}", self.minecraft)),
            q(now),
            q(now),
            q(&self.version_id())
        );
        // ASCII-only classes: the regex crate rejects byte-oriented patterns on &str.
        let existing = regex::Regex::new(&format!(r"{}\s*:\s*\{{[^{{}}]*\}}", regex::escape(&q(&key))))
            .map_err(|e| e.to_string())?;
        if let Some(m) = existing.find(&text) {
            text.replace_range(m.start()..m.end(), &profile);
        } else {
            let profiles = regex::Regex::new(r#""profiles"\s*:\s*\{"#).map_err(|e| e.to_string())?;
            let loc = profiles.find(&text).ok_or_else(|| {
                "launcher_profiles.json has no \"profiles\" object; is it a Minecraft Launcher file?".to_string()
            })?;
            let rest = &text[loc.end()..];
            let sep = if rest.trim_start().starts_with('}') { "\n  " } else { "," };
            text = format!("{}\n    {}{sep}{rest}", &text[..loc.end()], profile);
        }
        if exists {
            fs::write(mc_dir.join("launcher_profiles.json.keystone-backup"), old.unwrap()).map_err(|e| e.to_string())?;
        }
        fs::write(&f, text.as_bytes()).map_err(|e| e.to_string())?;
        self.say(&format!("Added the \"Keystone {}\" profile to {}", self.minecraft, f.display()));
        Ok(())
    }

    /// Creates a ready instance folder inside the Prism data folder and returns it.
    pub fn install_prism(&self, prism_dir: &Path) -> Result<PathBuf, String> {
        let instances = prism_dir.join("instances");
        if !is_dir(&instances) {
            return Err(format!(
                "{} does not exist. Start Prism Launcher once, or choose its data folder.",
                instances.display()
            ));
        }
        let base = format!("Keystone {}", self.minecraft);
        let mut name = base.clone();
        let mut dir = instances.join(&name);
        let mut i = 2;
        while exists(&dir) {
            name = format!("{base} ({i})");
            dir = instances.join(&name);
            i += 1;
        }
        let (files, order) = self.prism_files(&name)?;
        for k in &order {
            let out = dir.join(k);
            if let Some(p) = out.parent() {
                fs::create_dir_all(p).map_err(|e| e.to_string())?;
            }
            fs::write(&out, &files[k]).map_err(|e| e.to_string())?;
        }
        let mods = dir.join("minecraft").join("mods");
        self.example(&mods)?;
        self.say(&format!("Created Prism instance {}", dir.display()));
        self.say(&format!(
            "Done. Restart Prism Launcher (or press F5) and launch \"{name}\". Put mods in {}",
            mods.display()
        ));
        Ok(dir)
    }

    /// Writes an importable Prism instance zip (Add Instance > Import).
    pub fn export_prism_zip(&self, zip_path: &Path) -> Result<(), String> {
        if let Some(d) = zip_path.parent() {
            if !d.as_os_str().is_empty() {
                fs::create_dir_all(d).map_err(|e| e.to_string())?;
            }
        }
        let (files, order) = self.prism_files(&format!("Keystone {}", self.minecraft))?;
        let mut buf = Cursor::new(Vec::new());
        let mut z = zip::ZipWriter::new(&mut buf);
        let opts = zip_opts();
        for k in &order {
            z.start_file(k.replace('\\', "/"), opts).map_err(|e| e.to_string())?;
            z.write_all(&files[k]).map_err(|e| e.to_string())?;
        }
        z.start_file("minecraft/mods/", opts).map_err(|e| e.to_string())?;
        if self.include_example {
            put_res(&mut z, opts, "minecraft/mods/glowberries.jar", "example/glowberries.jar")?;
            put_res(&mut z, opts, "minecraft/mods/starloom.jar", "example/starloom.jar")?;
        }
        if self.include_python_example {
            put_res(&mut z, opts, "minecraft/mods/pythonberries.jar", "example/pythonberries.jar")?;
            put_res(&mut z, opts, "minecraft/mods/starloom-python.jar", "example/starloom-python.jar")?;
        }
        z.finish().map_err(|e| e.to_string())?;
        fs::write(zip_path, buf.into_inner()).map_err(|e| e.to_string())?;
        self.say(&format!(
            "Wrote {}. In Prism Launcher: Add Instance > Import > choose this file.",
            zip_path.display()
        ));
        Ok(())
    }

    /// Downloads the vanilla server from Mojang (SHA-1 checked), unpacks it into `.keystone/minecraft`,
    /// copies Keystone into `.keystone/libraries` and writes `.keystone/server.args` plus start scripts.
    pub fn install_server(&self, dir: &Path, only_if_missing: bool) -> Result<(), String> {
        let ks = dir.join(".keystone");
        let args = ks.join("server.args");
        if only_if_missing && is_file(&args) {
            return Ok(());
        }
        let mc = ks.join("minecraft");
        let game = mc.join("game.jar");
        if !is_file(&game) {
            fs::create_dir_all(dir).map_err(|e| e.to_string())?;
            self.say(&format!("Downloading the Minecraft {} server from Mojang...", self.minecraft));
            let manifest = http_get(&self.mojang_manifest)?;
            let manifest = String::from_utf8_lossy(&manifest);
            let version_re = regex::Regex::new(&format!(
                r#"\{{\s*"id"\s*:\s*"{}"[^}}]*?"url"\s*:\s*"([^"]+)""#,
                regex::escape(&self.minecraft)
            ))
            .map_err(|e| e.to_string())?;
            let url = version_re
                .captures(&manifest)
                .and_then(|c| c.get(1))
                .map(|m| m.as_str().to_string())
                .ok_or_else(|| format!("Minecraft {} is not in Mojang's version list", self.minecraft))?;
            let meta = http_get(&url)?;
            let meta = String::from_utf8_lossy(&meta);
            static SERVER_RE: LazyLock<regex::Regex> = LazyLock::new(|| {
                regex::Regex::new(r#""server"\s*:\s*\{\s*"sha1"\s*:\s*"([0-9A-Za-z_]+)"[^}]*?"url"\s*:\s*"([^"]+)""#)
                    .unwrap()
            });
            let caps = SERVER_RE
                .captures(&meta)
                .ok_or_else(|| format!("No server download for Minecraft {}", self.minecraft))?;
            let expect = caps.get(1).unwrap().as_str().to_string();
            let bundle_url = caps.get(2).unwrap().as_str().to_string();
            let bundle = http_get(&bundle_url)?;
            let sum = sha1::Sha1::digest(&bundle);
            let got = hex_encode(&sum);
            if !got.eq_ignore_ascii_case(&expect) {
                return Err("Download corrupted (SHA-1 mismatch); try again".into());
            }
            self.say(&format!("Downloaded {} bytes, SHA-1 OK", bundle.len()));
            let mut zr = zip::ZipArchive::new(Cursor::new(bundle))
                .map_err(|e| format!("server download is not a jar: {e}"))?;
            fs::create_dir_all(&mc).map_err(|e| e.to_string())?;
            for i in 0..zr.len() {
                let mut entry = zr.by_index(i).map_err(|e| e.to_string())?;
                if entry.is_dir() {
                    continue;
                }
                let name = entry.name().to_string();
                let out = if name.starts_with("META-INF/versions/") && name.ends_with(".jar") {
                    mc.join("game.jar.part")
                } else if let Some(rel) = name.strip_prefix("META-INF/libraries/") {
                    if rel.contains("..") {
                        continue;
                    }
                    mc.join("libraries").join(rel)
                } else {
                    continue;
                };
                if let Some(p) = out.parent() {
                    fs::create_dir_all(p).map_err(|e| e.to_string())?;
                }
                let mut w = File::create(&out).map_err(|e| e.to_string())?;
                std::io::copy(&mut entry, &mut w).map_err(|e| e.to_string())?;
            }
            fs::rename(mc.join("game.jar.part"), &game)
                .map_err(|e| format!("the server download has no game jar: {e}"))?;
        }
        let mut cp = Vec::new();
        for f in &self.libraries {
            copy_res(&format!("libraries/{f}"), &ks.join("libraries").join(f))?;
            cp.push(format!(".keystone/libraries/{f}"));
        }
        cp.push(".keystone/minecraft/game.jar".into());
        let mut mc_libs = Vec::new();
        collect_jars(&mc.join("libraries"), ".keystone/minecraft/libraries", &mut mc_libs);
        mc_libs.sort();
        cp.extend(mc_libs);
        let sep = if cfg!(windows) { ';' } else { ':' };
        let mut a = String::from("-Xmx2G\n");
        for j in self.jvm_args().split(' ') {
            a.push_str(j);
            a.push('\n');
        }
        a.push_str("-Dkeystone.mainClass=net.minecraft.server.Main\n-Dkeystone.modsDir=mods\n");
        a.push_str("-cp\n\"");
        a.push_str(&cp.join(&sep.to_string()));
        a.push_str("\"\n");
        a.push_str("dev.keystone.loader.launch.KeystoneLauncher\n");
        if let Some(p) = args.parent() {
            fs::create_dir_all(p).map_err(|e| e.to_string())?;
        }
        fs::write(&args, a.as_bytes()).map_err(|e| e.to_string())?;
        let mods = dir.join("mods");
        self.example(&mods)?;
        let sh = dir.join("start.sh");
        if !exists(&sh) {
            fs::write(&sh, "#!/bin/sh\ncd \"$(dirname \"$0\")\"\nexec java @.keystone/server.args nogui \"$@\"\n")
                .map_err(|e| e.to_string())?;
            set_mode(&sh, 0o755);
        }
        let bat = dir.join("start.bat");
        if !exists(&bat) {
            fs::write(&bat, "@echo off\r\ncd /d \"%~dp0\"\r\njava @.keystone/server.args nogui %*\r\npause\r\n")
                .map_err(|e| e.to_string())?;
        }
        self.say(&format!(
            "Done. Start the server with ./start.sh (or start.bat). Put mods in {}. On first start, accept the Minecraft EULA in eula.txt.",
            mods.display()
        ));
        Ok(())
    }

    fn example(&self, mods: &Path) -> Result<(), String> {
        fs::create_dir_all(mods).map_err(|e| e.to_string())?;
        if self.include_example {
            copy_res("example/glowberries.jar", &mods.join("glowberries.jar"))?;
            self.say(&format!("Added the Glow Berries example mod to {}", mods.display()));
        }
        if self.include_example {
            copy_res("example/starloom.jar", &mods.join("starloom.jar"))?;
            self.say(&format!("Added the Starloom example mod to {}", mods.display()));
        }
        if self.include_python_example {
            copy_res("example/pythonberries.jar", &mods.join("pythonberries.jar"))?;
            self.say(&format!("Added the Python Berries example mod to {}", mods.display()));
        }
        if self.include_python_example {
            copy_res("example/starloom-python.jar", &mods.join("starloom-python.jar"))?;
            self.say(&format!("Added the Starloom (Python) example mod to {}", mods.display()));
        }
        Ok(())
    }

    fn prism_files(&self, name: &str) -> Result<(HashMap<String, Vec<u8>>, Vec<String>), String> {
        let mut out = HashMap::new();
        let mut order = Vec::new();
        let mut libs = Vec::new();
        for f in &self.libraries {
            let c = coords(f, &self.version);
            let bytes = res(&format!("libraries/{f}"))?;
            let k = format!("libraries/{}-{}.jar", c[1], c[2]);
            out.insert(k.clone(), bytes);
            order.push(k);
            libs.push(format!(
                "    {{\"name\": {}, \"MMC-hint\": \"local\"}}",
                q(&format!("{}:{}:{}", c[0], c[1], c[2]))
            ));
        }
        let req = format!("[{{\"uid\": \"net.minecraft\", \"equals\": {}}}]", q(&self.minecraft));
        let add = |out: &mut HashMap<String, Vec<u8>>, order: &mut Vec<String>, k: &str, v: String| {
            out.insert(k.to_string(), v.into_bytes());
            order.push(k.to_string());
        };
        add(
            &mut out,
            &mut order,
            "patches/dev.keystone.loader.json",
            format!(
                "{{\n  \"formatVersion\": 1,\n  \"uid\": \"dev.keystone.loader\",\n  \"name\": \"Keystone Loader\",\n  \"version\": {ver},\n  \"requires\": {req},\n  \"mainClass\": \"dev.keystone.loader.launch.KeystoneLauncher\",\n  \"libraries\": [\n{libs}\n  ]\n}}\n",
                ver = q(&self.version),
                libs = libs.join(",\n"),
            ),
        );
        add(
            &mut out,
            &mut order,
            "mmc-pack.json",
            format!(
                "{{\n  \"formatVersion\": 1,\n  \"components\": [\n    {{\"uid\": \"net.minecraft\", \"version\": {mc}, \"important\": true}},\n    {{\"uid\": \"dev.keystone.loader\", \"version\": {ver}, \"cachedName\": \"Keystone Loader\", \"cachedVersion\": {ver}, \"cachedRequires\": {req}}}\n  ]\n}}\n",
                mc = q(&self.minecraft),
                ver = q(&self.version),
            ),
        );
        add(
            &mut out,
            &mut order,
            "instance.cfg",
            format!(
                "[General]\nConfigVersion=1.2\nInstanceType=OneSix\nname={name}\niconKey=default\nnotes=Keystone {ver} for Minecraft {mc}. Needs Java {java}.\nOverrideJavaArgs=true\nJvmArgs={jvm}\n",
                ver = self.version,
                mc = self.minecraft,
                java = self.java(),
                jvm = self.jvm_args(),
            ),
        );
        Ok((out, order))
    }
}

pub fn res(name: &str) -> Result<Vec<u8>, String> {
    ASSETS
        .get_file(name)
        .map(|f| f.contents().to_vec())
        .ok_or_else(|| format!("installer resource missing: {name}"))
}

fn parse_props(text: &str) -> HashMap<String, String> {
    let mut p = HashMap::new();
    for line in text.split('\n') {
        let line = line.trim_end_matches('\r');
        if let Some((k, v)) = line.split_once('=') {
            if !k.starts_with('#') {
                p.insert(k.trim().to_string(), v.trim().to_string());
            }
        }
    }
    p
}

fn split_comma(s: &str) -> Vec<String> {
    s.split(',').map(|x| x.to_string()).collect()
}

fn coords(file: &str, fallback: &str) -> [String; 3] {
    static RE: LazyLock<regex::Regex> = LazyLock::new(|| {
        regex::Regex::new(r"^(.+?)-(\d+\.[0-9A-Za-z_.+\-]*)\.jar$").unwrap()
    });
    if let Some(m) = RE.captures(file) {
        [
            "dev.keystone.local".into(),
            m.get(1).unwrap().as_str().to_string(),
            m.get(2).unwrap().as_str().to_string(),
        ]
    } else {
        ["dev.keystone.local".into(), file.replace(".jar", ""), fallback.to_string()]
    }
}

fn q(s: &str) -> String {
    format!("\"{}\"", s.replace('\\', "\\\\").replace('"', "\\\""))
}

fn copy_res(name: &str, out: &Path) -> Result<(), String> {
    let b = res(name)?;
    if let Some(p) = out.parent() {
        fs::create_dir_all(p).map_err(|e| e.to_string())?;
    }
    fs::write(out, b).map_err(|e| e.to_string())
}

fn collect_jars(dir: &Path, rel: &str, out: &mut Vec<String>) {
    let rd = match fs::read_dir(dir) {
        Ok(rd) => rd,
        Err(_) => return,
    };
    for ent in rd.flatten() {
        let name = ent.file_name();
        let name = name.to_string_lossy();
        let ft = match ent.file_type() {
            Ok(ft) => ft,
            Err(_) => continue,
        };
        if ft.is_dir() {
            collect_jars(&ent.path(), &format!("{rel}/{name}"), out);
        } else if name.ends_with(".jar") {
            out.push(format!("{rel}/{name}"));
        }
    }
}

fn http_get(url: &str) -> Result<Vec<u8>, String> {
    static AGENT: LazyLock<ureq::Agent> =
        LazyLock::new(|| ureq::AgentBuilder::new().timeout(Duration::from_secs(600)).build());
    match AGENT.get(url).call() {
        Ok(resp) => {
            if resp.status() != 200 {
                return Err(format!("download failed ({url}): HTTP {}", resp.status()));
            }
            let mut buf = Vec::new();
            resp.into_reader()
                .read_to_end(&mut buf)
                .map_err(|e| format!("download failed ({url}): {e}"))?;
            Ok(buf)
        }
        Err(ureq::Error::Status(code, _)) => Err(format!("download failed ({url}): HTTP {code}")),
        Err(e) => Err(format!("download failed ({url}): {e}")),
    }
}

fn hex_encode(bytes: &[u8]) -> String {
    const HEX: &[u8; 16] = b"0123456789abcdef";
    let mut s = String::with_capacity(bytes.len() * 2);
    for b in bytes {
        s.push(HEX[(b >> 4) as usize] as char);
        s.push(HEX[(b & 0xf) as usize] as char);
    }
    s
}

fn zip_opts() -> zip::write::SimpleFileOptions {
    zip::write::SimpleFileOptions::default().compression_method(zip::CompressionMethod::Deflated)
}

fn put_res<W: Write + std::io::Seek>(
    z: &mut zip::ZipWriter<W>,
    opts: zip::write::SimpleFileOptions,
    name: &str,
    res_name: &str,
) -> Result<(), String> {
    let b = res(res_name)?;
    z.start_file(name, opts).map_err(|e| e.to_string())?;
    z.write_all(&b).map_err(|e| e.to_string())
}

#[cfg(unix)]
fn set_mode(path: &Path, mode: u32) {
    use std::os::unix::fs::PermissionsExt;
    let _ = fs::set_permissions(path, fs::Permissions::from_mode(mode));
}

#[cfg(not(unix))]
fn set_mode(_path: &Path, _mode: u32) {}
