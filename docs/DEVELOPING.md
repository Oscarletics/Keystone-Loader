# Developing Keystone

How to build Keystone, run its tests, and find your way around the code. For writing mods see
[FIRST_MOD.md](FIRST_MOD.md), [API.md](API.md) and [PYTHON_MODS.md](PYTHON_MODS.md). The API update (Stages 1–6) described there is released in v0.1.0-alpha.2.

## Requirements
- **JDK 17+** to run Gradle.
- **JDK 25, 21 and 17** for the 26.x, 1.21.1 and 1.20.1 adapters. Gradle finds installed JDKs; otherwise set `org.gradle.java.installations.paths` in `~/.gradle/gradle.properties`.
- **Rust 1.85+ (rustup) and mingw-w64** for the native installer. Install Rust from [rustup](https://rustup.rs), then `rustup target add x86_64-pc-windows-gnu`. The compiler has to be an official rustup build: one that reports "built from a source tarball" rejects the official Windows standard library (error E0514) even when that folder is on disk. Also install `gcc-mingw-w64-x86-64` and `binutils-mingw-w64-x86-64`, and select the posix gcc (`x86_64-w64-mingw32-gcc-posix`). If `cargo` on `PATH` is not that toolchain, set `KEYSTONE_CARGO` to the rustup `cargo`. `~/opt/rust-1.85.1` is only the copy on one build machine, not the normal install. A missing `KEYSTONE_CARGO` path fails the Gradle build with that same install note. `-PskipNativeExe` builds the jar and server zips without the exe.

The first build downloads Minecraft and Mojang's mappings into `.cache/` (never committed or redistributed).

## Build commands
```bash
./gradlew build                                   # everything, with tests
./gradlew publishToMavenLocal                     # API, plugin and loader into ~/.m2 (for mod projects)
./gradlew :keystone-adapter-26x:prismInstances    # Prism zips for 26.1, 26.1.1, 26.1.2, 26.2, 26.3, 26.4, 26.4.1
./gradlew :keystone-adapter-1211:prismInstance :keystone-adapter-1201:prismInstance
./gradlew :keystone-installer:assemble            # installer jar + Windows exe + server zips (every supported version)
./gradlew :keystone-installer:assemble -PskipNativeExe   # jar and server zips, no exe
./gradlew :keystone-installer:windowsExe          # the exe only
./gradlew :keystone-installer:serverZip           # server zips only
./scripts/verify-packages.sh                      # after assemble: all 9 versions have prism and server zips, no prism-python zip, no duplicate entries, all four example mods
```
Each Prism zip carries Glow Berries, Starloom, Python Berries and Starloom (Python). Python support is on by default and can be turned off in Keystone Settings (restart to apply); while it is off, Python mods are skipped and GraalPy is not downloaded. Server zips carry the same four examples. `prismInstancePython` is an old task name that builds the same zip.

### Native installer (Rust)

The window is one egui/eframe app (`keystone-installer/src/native-rs`) for Windows, Linux and macOS. It paints with **glow** (OpenGL), not wgpu: OpenGL runs under Xvfb with llvmpipe and under Wine, where a Vulkan device often is not there. It follows the OS light or dark theme (dark if the OS does not say), and a Light/Dark button in the header switches it. File dialogs use `rfd` (GTK 3 on Linux, the native dialogs on Windows and macOS).

```bash
# Linux, from keystone-installer/src/native-rs, after Gradle has synced assets:
cargo build --release
# Windows cross build (Gradle windowsExe does this):
cargo build --release --target x86_64-pc-windows-gnu
```

On Linux the build needs `pkg-config`, GTK 3 development files, and the X11/OpenGL/xkbcommon headers. Browse/Save needs `libgtk-3` at runtime. On a Mac, `cargo build --release` in that directory is the build. An optional app bundle is a folder `Keystone Installer.app/Contents/MacOS/` with the binary inside, plus an `Info.plist` (`CFBundleName`, `CFBundleExecutable`, `CFBundleIdentifier`) and the icon if you want one in the Dock; the binary itself already sets its window icon.

The icon and the Java installer's `logo.png` come from `keystone-installer/src/brand/keystone-symbol.svg` (the light stones, so the mark stays visible on a dark taskbar). The light theme's header uses `keystone-symbol-dark.svg`, rendered to `keystone-symbol-dark-256.png`. Regenerate all of them with `python3 keystone-installer/src/brand/render.py` (`rsvg-convert` from `librsvg2-bin`). The wordmarks sit next to the symbols as source art; the window header is the symbol plus text, not the wordmark.

## Tests
Unit tests: `./gradlew build`, or one module, e.g. `./gradlew :keystone-adapter-1211:test` (includes `EnumExtenderTest`).

Game tests (adapters `keystone-adapter-26x`, `-1211`, `-1201`):
```bash
# headless server smoke test
./gradlew :keystone-adapter-1211:runServer -Pkeystone.acceptEula=true -Pkeystone.smokeTest=true
# client smoke test in a world (needs a display, e.g. Xvfb)
./gradlew :keystone-adapter-1211:runClient -Pkeystone.clientSmokeTest=true -Pkeystone.clientWorld=true
```
Options (1.21.1 / 1.20.1 adapters, `gradle/obf-adapter.gradle`):
| Property | Effect |
|---|---|
| `-Pkeystone.extraMods=DIR` | also copy every jar in DIR into the run's `mods` (test Fabric/NeoForge/Forge mods) |
| `-Pkeystone.serverRunDir=DIR` | run the server in another folder (throwaway dedicated-server test) |
| `-Pkeystone.compatProbe=true` | run the scripted compatibility probe (`CompatProbe`, 1.21.1) in the client world |
| `-Pkeystone.clientServer=host:port` | the client joins a separately started `runServer` instead of a singleplayer world (the remote-join smokes; the joining player must be an operator for the example self-tests, which are operator-only) |

A probe run fails if any required step doesn't finish or the client disconnects. Probe results are programmatic
evidence, not manual QA; record them as such in [TESTING.md](TESTING.md).

## Repository layout
| Path | Contents |
|---|---|
| `keystone-api/` | Stable modding API (Java 8): the only cross-version contract |
| `keystone-loader/` | Loader core: discovery, manifests, class loading, Mixin, compatibility conversion (`compat/`) |
| `keystone-adapter-26x/`, `-1211/`, `-1201/` | Per-version adapters (Java 25 / 21 / 17) |
| `compat-shims/` | Fabric / NeoForge / Forge API re-implementations, per version (`v26x`, `v1211`, `v1201`, `common`) |
| `keystone-python/` | GraalPy runtime and the `keystone` Python package |
| `keystone-installer/` | Installer (jar, Windows exe, server zips) |
| `keystone-gradle/`, `keystone-checker/`, `keystone-manifest/` | Mod Gradle plugin, `keystone-check`, manifest model |
| `templates/` | `mod-template`, `python-mod-template` |
| `examples/` | `glowberries` (Java), `pythonberries` (Python), `starloom` (Java) and `starloom-python` (Python) showcases of the Stage 1–6 API |
| `scripts/` | `verify-packages.sh` (package check), `smoke-mc26.sh` (26.x server smoke) |

Architecture: [DESIGN.md](DESIGN.md).

## API scope
- **Stable API** (`keystone-api`): mods using only it run unchanged on 26.1–26.4.1, 1.21.1 and 1.20.1. `keystone-check` enforces API-only bytecode (Mixin packages excepted).
- **Direct access**: version-specific modules declared in `keystone.mod.json` (`"direct": [{ "versions": ..., "entry": ..., "mixins": ... }]`); they load only on the versions they name. See [MOD_FORMAT.md](MOD_FORMAT.md).
- **Converted mods**: no cross-version guarantee; tied to their original game version.
- **Python**: entrypoints `"main": "py:mymod.main:init"`; API, examples and limits in [PYTHON_MODS.md](PYTHON_MODS.md); template in `templates/python-mod-template`.

## Compatibility internals
| Piece | Where | Role |
|---|---|---|
| Conversion | `keystone-loader/.../compat/ModConverter.java` | scan, version check, remap (intermediary / SRG to Mojang), rewrite, analyse, cache (`FORMAT` bump invalidates) |
| Per-mod patches / blocks | `.../compat/CompatPatches.java` | e.g. block NeoForge Sodium and FerriteCore, warn on Fabric Sodium |
| Patched members | `.../compat/PatchedMembers.java` | redirect calls to NeoForge-patched vanilla methods (Supplier overloads, `getItemColors`, super-calls) to shims |
| Report | `.../compat/CompatSupport.java` | writes `logs/keystone-compat.txt` |
| NeoForge 1.21.1 shims | `compat-shims/v1211/java/` | event bus, networking, registries, client hooks, `RecipeBookManager` |
| Enum extensions | `compat-shims/v1211/java/dev/keystone/compat/neoforge/EnumExtender.java` | adds `enumextensions.json` constants at class definition (see [COMPAT.md](COMPAT.md#8-neoforge-enum-extensions-dev7)) |
| Menu networking | `compat-shims/v1211/java/dev/keystone/compat/neoforge/MenuData.java` | menu extra data sent in one `keystone:open_menu` payload |

How conversion and the results table work for users: [COMPAT.md](COMPAT.md).

## Contributing rules
- Keep docs honest: say "probe" for automated checks, "QA" only for human testing; "emulated" when vanilla behaviour is imitated rather than the full event.
- Never commit or redistribute Minecraft code, mappings, or third-party mods.
