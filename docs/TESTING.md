# Testing Keystone

This file is a **log of test runs**, kept as recorded at the time (oldest first). Older sections describe the state
of that build, not the current one. For the current status see [COMPAT.md](COMPAT.md) and
[PLAYERS.md](PLAYERS.md#known-caveats-dev7); for how to run the tests see [DEVELOPING.md](DEVELOPING.md#tests).
"Probe" means an automated, scripted check (programmatic input in a throwaway world); "QA" or "real input" means a
person (Oscar or the Project Tester) playing.

## In Prism Launcher (primary)

1. Build the instance zip (needs JDK 17+ to run Gradle; Java 25 toolchain for the adapter):
   `./gradlew :keystone-adapter-26x:prismInstance`
   → `keystone-adapter-26x/build/distributions/Keystone-26.3-prism.zip`
2. In Prism: **Add Instance → Import → Browse**, pick the zip, OK. It appears as **Keystone 26.3**.
3. **Java 25 is required** for Minecraft 26.x. Prism normally picks/downloads the right Java from Mojang's metadata;
   if it doesn't: *Edit → Settings → Java*, tick *Java installation*, choose a Java 25 runtime (Prism can auto-download one).
4. Launch and sign in as normal. Prism downloads Minecraft 26.3 and LWJGL; the Keystone component swaps the main class
   for `dev.keystone.loader.launch.KeystoneLauncher`, which loads the game through Keystone.
5. Check *Edit → Version*: you should see **Minecraft 26.3** and **Keystone Loader 0.1.0-SNAPSHOT**.
   *Edit → Mods* (or the `minecraft/mods` folder) holds `glowberries-*.jar`.

### What's inside the zip
| Path | Purpose |
|---|---|
| `instance.cfg` | Instance name, notes, `-Dkeystone.gameVersion=26.3` JVM arg |
| `mmc-pack.json` | Components: `net.minecraft` 26.3 + `dev.keystone.loader` |
| `patches/dev.keystone.loader.json` | Keystone component: `mainClass` override + local libraries |
| `libraries/` | Keystone loader, API, manifest, 26.x adapter, ASM 9.8 (`MMC-hint: local`) |
| `minecraft/mods/` | Glow Berries example mod |

### What to try (single player)
- Log shows `[Keystone] Bound into vanilla registries: items [glowberries:glow_lamp, glowberries:glow_pie] …`
- `/glow` gives a Glow Pie; `/give @s glowberries:glow_pie 3`; `/setblock ~ ~ ~ glowberries:glow_lamp` (light 15).
- Breaking a sweet berry bush prints **Berries!** in chat (toggle in `minecraft/config/glowberries.toml`).
- Glow Pie in the Food & Drinks creative tab, Glow Lamp in Building Blocks.

### Status
**Confirmed by Oscar (1 Nov 2026):** the first Prism zip imports and launches in his Prism Launcher. Keystone loads,
the Glow Berries items and block exist and `/glow` is present. Textures, models and names were missing in that build.

**Confirmed by Oscar (1 Nov 2026, v0.1.0-dev2):** the *same* `glowberries-0.1.0.jar` works in real games on **26.3 and 1.21.1**
(1.20.1 was verified here by the automated server and client smoke tests).

### Known limits (client)
Expect missing textures/models/names
(no resource generation yet), and joining a *vanilla* server is unaffected. See `docs/VERSIONS_26X.md` → client plan.
Please send `logs/latest.log` from the instance if launch fails.

## Installer (official launcher, Prism, server)
* **Windows:** `Keystone-Installer-<v>.exe`. Native window, no Java to install. See the size note below.
* **macOS / Linux / Windows with Java:** `keystone-installer-<v>.jar`. This is a universal jar: Java 8+, FlatLaf included, double-click it or run `java -jar`.
* **Linux / macOS without Java:** the same native GUI as the exe (`cargo build --release` in `keystone-installer/src/native-rs`).

Build with `./gradlew :keystone-installer:assemble` (exe in `build/distributions/`, jar in `build/libs/`). `-PskipNativeExe` skips the exe. Building the exe needs Rust 1.85 from rustup and mingw-w64, not Go or Node.

The installer has light and dark themes, **Client** (Minecraft Launcher / Prism instance / Prism zip) and **Server** tabs, and a Minecraft version list.
It finds the launcher folders itself (or use Browse), warns if Java 25 isn't found, and can add the Glow Berries example mod.
It shows progress and a log while it works, and next steps when it's done.

![client tab](img/installer-client.png)
![server tab, dark](img/installer-server-dark.png)
![done](img/installer-success.png)

* **Minecraft Launcher**: writes `versions/keystone-<v>-26.3/*.json` (inherits from 26.3, main class KeystoneLauncher,
  Keystone jars under `libraries/dev/keystone/local/`) and a "Keystone 26.3" profile in `launcher_profiles.json`
  (a backup is saved as `launcher_profiles.json.keystone-backup`; re-running replaces the profile, it doesn't duplicate it).
  Pick that installation in the launcher and press Play; the launcher downloads 26.3 itself if needed.
* **Prism Launcher: create an instance**: makes `instances/Keystone 26.3/` in the Prism data folder (found per OS, including Flatpak). Press F5 in Prism.
* **Prism instance zip**: same as `Keystone-26.3-prism.zip`; import it via Add Instance > Import.
* **Dedicated server**: downloads the server from Mojang (SHA-1 checked), writes `.keystone/server.args`, `start.sh` and `start.bat`.

CLI: `java -jar keystone-installer.jar --official|--prism|--prism-zip|--server [--dir PATH] [--no-profile] [--example]` (`--help` lists the defaults).
Errors are plain sentences (for example "…/.minecraft does not exist. Start the Minecraft Launcher once, or choose the right folder."), and the exit code is 1.

**Server zip**: `Keystone-26.3-server.zip` (`./gradlew :keystone-installer:serverZip`). Unzip it, run `./start.sh` (or `start.bat`) with Java 25 on the PATH,
set `eula=true` in `eula.txt`, then start it again. It includes Glow Berries in `mods/`.

### Tested on the box (Nov 1 2026)
| Test | Result |
|---|---|
| `--official` into a temp `.minecraft` with an existing profile | version JSON (10 libraries, `inheritsFrom` 26.3), profile added, existing profile kept, second run doesn't duplicate it |
| Launch using the libraries the official install wrote | title screen, `CLIENT-SMOKE ALL PASSED` |
| `--prism` into a temp Prism dir | `instances/Keystone 26.3/` with patches, mmc-pack, instance.cfg, libraries |
| `--prism-zip` | importable zip |
| Missing folder | friendly message, exit 1 |
| Server zip: start, accept EULA, start again | server downloaded, Glow Berries initialized, `Done`, "Server started … with 1 Keystone mod(s)" |
| `--example` on every target | `glowberries.jar` in `mods/` (also in the Prism zip) |
| GUI under Xvfb | light and dark themes, both tabs, success page (screenshots above) |
| Windows exe | Rust tests check the output against the jar (see below). The GUI has not been run under Wine or on real Windows in this build |
| Universal jar | all 340 classes are Java 8 (major 52); FlatLaf's 5 Java 9 classes are under `META-INF/versions` (Multi-Release); FlatLaf natives for Windows, macOS and Linux included |

### Windows exe: native, no Java
Earlier Windows builds were flagged by some antivirus engines, and the last one didn't run properly on a real PC. It painted mostly a white window and Norton blocked it.
* The Launch4j exe got 3 detections.
* The Go launcher that unpacked a bundled Java got a few small-vendor detections.

The native installer is one egui window (`keystone-installer/src/native-rs`) for Windows, Linux and macOS, cross-compiled for Windows on Linux with mingw-w64. The Go sources in `src/native` are the previous implementation and are no longer built.
* No Java, no packer, no self-extraction. It writes no executables and starts no programs except the folder opener ("Open folder": Explorer on Windows, `open` on macOS, `xdg-open` elsewhere).
* The Keystone jars and the example mods are embedded as plain files and only written where you install.
* The window uses the site's stone-and-ember colours. It starts in the OS theme and falls back to dark when the OS theme is unknown. A Light/Dark button in the header switches; the ember accent stays, and the light theme darkens text, borders, the log and the success/warning colours so they stay readable on paper. The header mark is the light-stone symbol on dark and the dark-stone symbol on light. Painting is **glow** (OpenGL), chosen because it runs under Xvfb/llvmpipe and under Wine; wgpu wants a Vulkan device those environments often lack. The install runs on a worker thread and the window polls it.
* It has the same features as the jar: Client tab (Minecraft Launcher profile / Prism instance / Prism zip), Server tab, version list, Browse/Save (`rfd`), example mods, progress, a log that wraps long lines, and a success page.
* It finds `%APPDATA%\.minecraft` and Prism: `%APPDATA%\PrismLauncher`, portable installs (next to the installer, `%LOCALAPPDATA%\Programs\PrismLauncher`), and Scoop. On Windows the home directory is `USERPROFILE`, then `HOME`.
* It warns when the Java version that Minecraft needs isn't found (it reads the `release` files of installed JDKs; nothing is run).
* The server download comes from Mojang and is SHA-1 checked.
* Command line: the same flags as the jar (`Keystone-Installer.exe --prism-zip --dir C:\x.zip --example`); output goes to the console it was started from (the exe reattaches to cmd/PowerShell).
* Log: `%LOCALAPPDATA%\Keystone\installer.log` (startup, Java found, every install step, errors, crashes). Please send it if something fails.
* The icon, manifest (DPI awareness, common controls, long paths, `asInvoker`) and version info are embedded at link time (`build.rs` / windres). The window icon is also set at runtime from the new gradient mark. There is no post-build PE edit. Release builds strip debug symbols.
* The mark is `src/brand/keystone-symbol.svg`, regenerated into `src/windows/keystone.ico` (16, 20, 24, 32, 48, 64, 128, 256), `logo.png` and `src/brand/keystone-symbol-dark-256.png` by `src/brand/render.py`.
* The screenshots below are this egui window on Linux (`DISPLAY=:2`), which is the same UI the Windows exe builds. They are not Wine and not a Windows desktop. A real Prism-zip install was run from the window (the success page, dark theme). Browse/Save was not opened (it is a GTK dialog). Wine and a real Windows or Mac desktop were not used. The light shots were opened with `KEYSTONE_INSTALLER_THEME=light` (a screenshot hook, not a user setting).

![client tab](img/installer-windows-client.png)
![server tab](img/installer-windows-server.png)
![done](img/installer-windows-success.png)
![client tab, light](img/installer-light-client.png)
![server tab, light](img/installer-light-server.png)
![done, light](img/installer-light-success.png)

Tests (`./gradlew :keystone-installer:nativeTest`, part of `check`). Plain `cargo test` in `src/native-rs` runs the tests that do not need the jar. The five Java comparisons are `#[ignore]`d until `KEYSTONE_INSTALLER_JAR` is set; Gradle passes `--include-ignored` and the jar path. A comparison run without the jar fails instead of passing.
* The Rust installer and the Java jar install into temp folders, and every file must be identical (timestamps aside):
  * official: existing profiles run twice (no duplicate, backup written), no profiles file, empty profiles, `--no-profile`
  * Prism instance run twice (makes "(2)")
  * Prism zip with and without the example mods
  * server with a pre-seeded game jar
* Missing folders and a bad `launcher_profiles.json` give the same messages.
* A fake Mojang server checks the server download, the SHA-1 mismatch case and `--if-missing`.
* The Windows default paths (Prism portable) and Java detection are tested on Linux through a fake environment.
* Every supported Minecraft version's Prism zip matches the jar, including the Java 25 native-access flags.

The exe is x64, GUI subsystem, with an icon, a manifest (common controls v6, per-monitor DPI v2, `asInvoker`) and version info (company "Keystone Project", product "Keystone", "Keystone Installer"). It is statically linked against the mingw runtime so it does not need `libgcc_s_seh-1.dll` or `libwinpthread-1.dll`.

**Not signed.** A new unsigned exe can still get a Windows SmartScreen "unrecognized app" warning or a Norton reputation check until it's code-signed or has been downloaded enough.
VirusTotal hasn't been rerun on this build (no API key on the box).

## Mods screen, branding and error screen
The title screen has a **Mods** button (the Realms button is split in two) and a "Keystone <v> (N mods)" line above the version.
F3 and the server list brand show `keystone`.

![title](img/title-mods-button.png) ![mods](img/mods-screen.png)

If a mod throws during start-up, the game still opens and shows which mod failed and why. A report with the full stack
trace goes to `crash-reports/keystone-<date>.txt`; the log gets one ERROR line plus the trace. In the Mods screen, the
failed mod is shown in red. A dedicated server with a failed mod logs the same report and continues with the
mods that loaded. It still stops (exit code 1) when a dependency, Minecraft version or duplicate mod id check fails,
so a world is not opened with the wrong mod set.

![error](img/error-screen.png) ![failed](img/mods-screen-failed.png)

Reproduce: put a mod whose `init` throws into `mods/` (the test used `brokenmod`, which throws
`IllegalStateException: config file broken.toml is missing the 'power' setting`).

## For mod developers
See [FIRST_MOD.md](FIRST_MOD.md): `./gradlew publishToMavenLocal`, copy `templates/mod-template`, then `./gradlew build`
(runs keystone-check), `runClient`, `runServer`. Tested from a copy in /tmp: build + check OK, runServer reaches "Done"
with the template mod, runClient opens the game with it. Javadoc: `./gradlew javadocAll` → `build/docs/javadoc-all/`.

## Headless server smoke test (CI-friendly)
`./gradlew :keystone-adapter-26x:runServer -Pkeystone.acceptEula=true -Pkeystone.smokeTest=true`
(passing `acceptEula` means you accept https://aka.ms/MinecraftEULA). Look for `SMOKE result: ALL PASSED`.

## Unit tests
`./gradlew build` runs API, manifest, checker, loader (config files) and adapter (bytecode hooks against the real jar) tests.

## Update: textures, models, lang, loot and recipes (client)

Mod jars are now added as built-in resource/data packs (`keystone/<modid>`, enabled and on top), so
`assets/` and `data/` inside a mod jar work like vanilla's. The glowberries example ships item/block
textures, models, blockstates, `en_us` names, a block loot table and two recipes
(shapeless Glow Pie: 2 glow berries + sugar + egg; shaped Glow Lamp: glass ring around a glow berry → 2).
Client entrypoints (`"client"` in `keystone.mod.json`, `ClientModInitializer`) run after the client
starts; `ctx.side()` reports `CLIENT` in the game client and `SERVER` on a dedicated server.

Verified headlessly on 26.3 (Xvfb + Mesa llvmpipe): title screen and a singleplayer world, all client
checks passing (lang, item models, held item, loot table, recipes).

![title](img/client-title-26.3.png)
![world](img/client-world-26.3.png)

What to check in Prism: the textured Glow Lamp / Glow Pie, names shown as "Glow Lamp"/"Glow Pie",
breaking a lamp in survival drops it, and both recipes appear in the crafting table.

## Phase 3: one jar on 26.3, 1.21.1 and 1.20.1

The byte-identical `glowberries-0.1.0-SNAPSHOT.jar` (SHA-256 `9ab667eb0a329b67a2ae90272c2f4b5cb0ae0d143cae33f6f5a0085aac9b5330`)
was copied into each run's `mods/` and passed every check:

| Minecraft | Java | Server (`runServer -Pkeystone.smokeTest=true`) | Client title + Mods screen | Client world (handshake, packets, lang, models, loot, recipes) |
|---|---|---|---|---|
| 26.3 | 25 | `SMOKE result: ALL PASSED` | `CLIENT-SMOKE result: ALL PASSED` | `CLIENT-SMOKE result: ALL PASSED` |
| 1.21.1 | 21 | `SMOKE result: ALL PASSED` | `CLIENT-SMOKE result: ALL PASSED` | `CLIENT-SMOKE result: ALL PASSED` |
| 1.20.1 | 17 | `SMOKE result: ALL PASSED` | `CLIENT-SMOKE result: ALL PASSED` | `CLIENT-SMOKE result: ALL PASSED` |

Reproduce (clients under Xvfb, `DISPLAY=:79`; run `runServer` first, since the world test opens a copy of its world):

```bash
for a in 26x 1211 1201; do
  ./gradlew :keystone-adapter-$a:runServer -Pkeystone.acceptEula=true -Pkeystone.smokeTest=true
  ./gradlew :keystone-adapter-$a:runClient -Pkeystone.clientSmokeTest=true
  ./gradlew :keystone-adapter-$a:runClient -Pkeystone.clientSmokeTest=true -Pkeystone.clientWorld=true
done
```

How it works:
- **Adapter selection:** each adapter jar declares `Keystone-Adapter-For` (`26.*`, `1.21.1`, `1.20.1`). The launcher keeps the one
  matching `-Dkeystone.gameVersion` and hides the others, and logs `starting Minecraft <v> (Java <n>) with adapter <jar>`.
- **Remapping:** 1.21.1 and 1.20.1 ship obfuscated. On first launch Keystone downloads Mojang's mappings (SHA-1 checked)
  and remaps the game jar to Mojang names (`Remapped 6148 classes` on the 1.21.1 server, `5460` on 1.20.1), cached in
  `~/.keystone/cache`. Adapters and mod Mixins use Mojang names, so no refmap is needed.
- **Version overlays:** `mc1_21_1/` and `mc1_20_1/` in the mod jar replace base files on that version (1.21.1 uses vanilla
  pack overlays; 1.20.1 has none, so Keystone implements the lookup).
- **Installers:** both installers (exe and jar) offer all three versions (`--minecraft`), write the right Java flags for each, and
  the installer-made 1.20.1 (Java 17) and 1.21.1 (Java 21) servers passed the smoke test.

| 1.21.1 Mods screen | 1.20.1 Mods screen |
|---|---|
| ![1.21.1](img/mods-screen-1.21.1.png) | ![1.20.1](img/mods-screen-1.20.1.png) |

![1.21.1 title](img/client-title-1.21.1.png) ![1.20.1 title](img/client-title-1.20.1.png)

Not covered by the automated runs: sounds (the tests use an empty asset index) and a real Microsoft-account login.

## Phase 4: Python mods (Nov 1 2026)

`pythonberries-0.1.0-SNAPSHOT.jar` is a mod written only in Python. The same jar, alongside Glow Berries, passed on every version:

| Minecraft | Java | Server smoke (Python item/block/command/config) | Client world (Python packet round trip, lang, models) |
|---|---|---|---|
| 26.3 | 25 | `SMOKE result: ALL PASSED` | `CLIENT-SMOKE result: ALL PASSED` |
| 1.21.1 | 21 | `SMOKE result: ALL PASSED` | `CLIENT-SMOKE result: ALL PASSED` |
| 1.20.1 | 17 | `SMOKE result: ALL PASSED` | `CLIENT-SMOKE result: ALL PASSED` |

| 26.3 | 1.21.1 | 1.20.1 |
|---|---|---|
| ![26.3](img/python-berries-26.3.png) | ![1.21.1](img/python-berries-1.21.1.png) | ![1.20.1](img/python-berries-1.20.1.png) |

Also checked:
- **Installer:** `--server --minecraft 1.20.1 --python-example` made a server that started with Java 17 and logged `Python ready: GraalPy 24.2.2 Community ... in 2996 ms` and `pythonberries: py:pythonberries.main:init ran in 3077 ms`. The Go installer's tests compare its output with the Java installer's for `--example --python-example`.
- **Template:** a copy of `templates/python-mod-template` builds, passes `keystoneCheck`, and its `runServer` initializes `mymod` (`My Python mod is ready on Minecraft 26.3`).
- **Errors:** a mod raising `NameError` opens the error screen with `PythonError: NameError: name 'make_berries' is not defined (at pybroken/main.py:7)` (see [PYTHON_MODS.md](PYTHON_MODS.md)).
- **No Python, no cost:** with `-Pkeystone.mods=glowberries` the runtime isn't downloaded or started.
- Unit tests: `GraalPyHostTest` (tracebacks, paths) and the manifest/checker tests for `py:` entrypoints.

Try it in Prism: import `Keystone-<mc>-prism.zip` (Python examples are included). The first launch downloads GraalPy (about 198 MB) unless Python support is turned off in Keystone Settings. In a world, run `/pyberries` and break a sweet berry bush.

## Compatibility smoke tests (dev4)
Put third-party test jars in a folder outside the repo (they are never committed or redistributed) and pass it with `-Pkeystone.extraMods=<dir>`:

```
gradlew :keystone-adapter-1211:runServer -Pkeystone.acceptEula=true -Pkeystone.smokeTest=true -Pkeystone.extraMods=<dir>
gradlew :keystone-adapter-1211:runClient -Pkeystone.clientSmokeTest=true -Pkeystone.clientWorld=true -Pkeystone.extraMods=<dir>
```
Delete `run/client-<version>/saves/world` first for a fresh world. The client smoke opens the Mods screen on any failed mod (compat report) and checks that the examples' join/leave listeners fire. Results are in [COMPAT.md](COMPAT.md#7-results-dev5-baseline-jei--farmers-delight--sodium-rows-updated-for-dev7).

## Compatibility smoke tests (dev5, 1 Nov 2026)
Put test mods (downloaded yourself, never committed) in a folder and run the client smoke with them:

```
./gradlew :keystone-adapter-1211:runClient -Pkeystone.clientSmoke=true -Pkeystone.extraMods=/path/to/mods   # 1.21.1
./gradlew :keystone-adapter-1201:runClient -Pkeystone.clientSmoke=true -Pkeystone.extraMods=/path/to/mods   # 1.20.1
./gradlew :keystone-adapter-26x:runClient  -Pkeystone.clientSmoke=true -Pkeystone.extraMods=/path/to/mods   # 26.3 (new in dev5)
```

| Set | MC | Mods converted | Result |
|---|---|---|---|
| Fabric (11 jars incl. Fabric API) | 1.21.1 | 15 loaded | ALL PASSED |
| NeoForge (24 jars) | 1.21.1 | 25 loaded, 4 blocked | ALL PASSED |
| Sodium 0.8.13 (Fabric) | 1.21.1 | 7 loaded | ALL PASSED (partial, 2 warnings) |
| Farmer's Delight 1.3.4 (NeoForge) | 1.21.1 | 3 loaded | ALL PASSED (partial) |
| Forge set (7 jars) | 1.20.1 | 9 loaded | ALL PASSED |
| Fabric 26.3 set (10 jars incl. Fabric API 0.165) | 26.3 | 13 loaded | ALL PASSED (AppleSkin, JEI partial) |
| NeoForge 26.3 set | 26.3 | NeoForge jars blocked with a message | ALL PASSED |

## First-boot regression smoke (dev6)
`-Pkeystone.onboarding=true` deletes the run's `options.txt` so the first-boot accessibility onboarding screen opens; the smoke checks it renders, then closes it. Catches mods whose mixins into widgets need access wideners (No Chat Reports crashed here on 26.3 in dev5).

```
./gradlew :keystone-adapter-26x:runClient  -Pkeystone.clientSmokeTest=true -Pkeystone.onboarding=true -Pkeystone.extraMods=/path/to/mods
./gradlew :keystone-adapter-1211:runClient -Pkeystone.clientSmokeTest=true -Pkeystone.onboarding=true -Pkeystone.extraMods=/path/to/mods
```

## Feature probes: JEI and Farmer's Delight on NeoForge 1.21.1 (7 Nov 2026, branch batch/jei-fd)

Run the 1.21.1 client smoke test with `-Pkeystone.compatProbe=true` (and `-Pkeystone.extraMods=<dir>`). It runs
`CompatProbe` in a fresh world and checks features, not only startup:

- FD (server side): recipe counts (cutting ≥105, cooking ≥28); custom ingredients `knife_dig`/`axe_strip` match the right
  tools and re-encode; a global loot modifier (grass drops straw with a knife and never with a stick, 200 rolls each); the
  `neoforge:can_item_perform_ability` loot table loads; cutting board (beef + knife → minced beef); cooking pot over a
  campfire turns 2 tomatoes into tomato sauce.
- JEI (client side, through JEI's runtime API): runtime available, categories, recipe and uses lookups, recipes screen opens,
  ingredient list overlay is shown on the inventory screen, search filter returns hits. Screenshots are taken of the recipes
  screen and of the inventory with the overlay.

Results: JEI + FD all pass; JEI with the 25-mod NeoForge pack (t-neo3) all pass. Regressions passed: Fabric 1.21.1, Sodium
1.21.1, FD alone, Forge 1.20.1.

Honest limits:
- Mouse and keyboard input to JEI is wired (ScreenEvent mouse/key/char events) but was **not** exercised with real input in
  the probe; it calls JEI's API. A manual click/type/hotkey check (R/U on a hovered item, bookmarks, search box) is still
  needed.
- `PotionBrewing.getRecipes()` returns an **empty list**: NeoForge custom brewing recipes are not supported, so JEI shows only
  vanilla brewing.
- Not done: FD break-progress hiding mixin, skillet arm pose (EnumProxy), FD recipe-book category, fluid types, item arm
  poses/hand transforms, key-modifier rebinding UI.
- Mouse Tweaks (in t-neo3) still fails to initialise (`Main.mc` is null); the pack otherwise passes.
- 26.3 could not be validated on this box: both `main` and this branch fail to create an OpenGL (or Vulkan) window on Xvfb
  ("Couldn't find matching GLX visual"), so this is an environment problem, not a regression. The known JEI-on-26.3
  "unbound recipe_serializer" error shows on both. NeoForge on 26.x remains deferred.
  **Update (v0.1.0-alpha.1, 29 Nov 2026):** this environment note is historical. NeoForge 26.x client and server compatibility is implemented (tester PASS of `b832415`); the dedicated-join recipe-decode gap was fixed by `keystone:registry_ids`. Remaining 26.x gaps are listed in [PLAYERS.md](PLAYERS.md#known-caveats) and [VERSIONS_26X.md](VERSIONS_26X.md).

### Tooltip, input and farming probes (QA retest of d5dfa65 hover crash)

QA found that hovering any JEI ingredient crashed (`ClientTooltipFlag.of` was a stub). Fixed, and the probe now covers the
real path: it moves the real cursor (GLFW) over the JEI overlay until JEI reports an ingredient under the mouse, renders
tooltip frames for 20 ticks and screenshots it; it builds the tooltip of every JEI stack; clicks the JEI search box and
types "cake" through `KeyboardHandler.charTyped`; grows FD crops by random ticks; drinks hot cocoa and a milk bottle.

Results (t-jeifd 29 probes, t-neo3, t-sodium-mix 33, Fabric 1.21.1, Forge 1.20.1): ALL PASSED.

Emulated, not full event support (no NeoForge event is posted, vanilla behaviour is kept):
- `CommonHooks.canCropGrow` returns vanilla's answer; no `CropGrowEvent.Pre/Post`.
- `EventHooks.canEntityGrief` reads the `mobGriefing` gamerule; no `EntityMobGriefingEvent`.
- `EventHooks.onEffectRemoved` never cancels; no `MobEffectEvent.Remove`. Effect cures are NeoForge's defaults (milk and
  totem for every effect, honey for poison); mod effects that override `fillEffectCures` are not consulted.
- `FarmlandWaterManager.hasBlockWaterTicket` is always false (no water tickets).
- Tooltips: `ClientHooks.gatherTooltipComponents*` converts lines and mod tooltip components (factories from
  `RegisterClientTooltipComponentFactoriesEvent` are now used, also by vanilla tooltips), but does not post
  `RenderTooltipEvent.GatherComponents` and does not wrap long lines to the screen width.
- `BasicItemListing` exists, but `VillagerTradesEvent`/`WandererTradesEvent` are not posted, so FD villager trades are absent.

### Cooking pot tooltip crash (QA retest of b0dc30f)

QA: searching "cooking pot" in JEI and hovering it crashed with `Unknown TooltipComponent`. Root cause: Keystone put every
`@EventBusSubscriber` class on the bus its annotation names (default GAME), so listeners for mod-bus events in classes
without `bus = MOD` never ran. Farmer's Delight names no bus on any subscriber, so its tooltip factory, particle,
menu-screen, renderer, GUI-layer, recipe-book and other mod-bus listeners were all dead. Keystone now does what NeoForge
does: each `@SubscribeEvent` method goes to the bus of its event type (`IModBusEvent` -> mod bus, else game bus).
Factory lookup failures still throw; nothing is dropped.

This enabled FD's particle registration, which exposed a second problem: Keystone posts `RegisterParticleProvidersEvent`
after the particle engine's first load, so sprite sets stayed empty (crash when a cooking pot steams). Late sprite sets
are now bound from `particles/<id>.json` and the particle atlas.

FD's custom tooltip types (audited): one, `CookingPotTooltip$CookingPotTooltipComponent` -> `CookingPotTooltip`, shown for
every cooking pot item (empty or with a meal). Probes render an empty and a filled (3 beef stew) pot through vanilla
`GuiGraphics.renderTooltip` and JEI's `RenderHelper.renderTooltip`, then filter JEI to "cooking pot" and hover it with the
real cursor (screenshot shows the "Empty" image line). FD's `TooltipEvents` (game bus) now registers, but Keystone does
not post `ItemTooltipEvent`, so its extra lines on vanilla soups are absent.

The farming probe now plants first and ticks growth 15 ticks later beside glowstone (it had been flaky on dark runs).

### Key Binds crash (QA retest of a64d41d)

QA: Options > Controls > Key Binds crashed (NPE in `KeyMapping.compareTo`). Vanilla sorts key mappings by
`KeyMapping.CATEGORY_SORT_ORDER` and has no entry for mod categories (JEI's eight, Jade's...). Keystone now adds each new
mod category after the known ones, in registration order, when the key is registered (as NeoForge and Fabric API do);
no key is dropped. Probe: opens the real `KeyBindsScreen`, checks every key's category is ordered and the list sorts,
screenshots it. Then it presses T and / through `KeyboardHandler.keyPress` with no screen open: T opens chat and / opens
chat with "/". QA's report that T and / did nothing was not reproduced through this path; its cause is unproven.

### JEI tag info and in-world clicks (QA retest of 7fef55f)

- JEI's Item Tags page crashed (`Tags.getTagTranslationKey` missing). Implemented with NeoForge's key format
  (`tag.item.c.crops.tomato`; non-minecraft registries get their namespace first).
- Audit of every NeoForge member the converted JEI and FD jars reference, against Keystone's classes. Fixed:
  `Tags.getTagTranslationKey`, `KeyModifier.getCombinedName` ("Ctrl + R"), `IModFileInfo.getFile()` /
  `IModFile.findResource` (JEI mod icons; it returned a String before). Still missing or stubbed, not fixed:
  `RenderTooltipEvent.Pre` getters (event never posted); FD's `EnumProxy` (implemented later, see "NeoForge enum
  extensions"); FD datagen-only members and `Tags.Items`
  DYES_*/DRINKS*/FOODS_DOUGH (referenced by FD datagen classes only); brewing/villager/tooltip events as listed above.
- In-world right-click and left-click did nothing: vanilla maps each key to ONE mapping, and JEI's GUI mouse mappings
  (bound to the mouse buttons) replaced attack/use. Every mapping bound to a key is now pressed, as NeoForge does.
- Probes (programmatic, not manual): U on tomato opens the recipe screen and every category is drawn by the real screen
  (crafting, Item Tags with a screenshot, cooking, information); R on tomato sauce then the bound JEI back key
  (Backspace, through `KeyboardHandler.keyPress`) returns to the uses; camera aimed at a crafting table and right-click
  via `MouseHandler.onPress` opens it; the same on a cutting board places a cabbage, then with an iron knife cuts it
  into cabbage leaves.

Tester scene (new creative world, cheats on, not opened to LAN). Stand on flat ground facing south and run:
```
/time set day
/gamerule doDaylightCycle false
/fill ~-3 ~-1 ~1 ~3 ~-1 ~5 minecraft:stone
/fill ~-3 ~ ~1 ~3 ~3 ~5 minecraft:air
/setblock ~ ~ ~2 minecraft:crafting_table
/setblock ~2 ~ ~2 farmersdelight:cutting_board
/setblock ~-2 ~ ~2 minecraft:campfire
/setblock ~-2 ~1 ~2 farmersdelight:cooking_pot
/give @s farmersdelight:cabbage 8
/give @s farmersdelight:iron_knife
/give @s farmersdelight:tomato 8
/give @s minecraft:oak_planks 16
```
Coordinates are relative to where you stand: crafting table 2 blocks south, cutting board 2 east of it, cooking pot on
a lit campfire 2 west of it.

### Cooking pot open: menu extra data (QA retest of 01b1d3f)

QA: right-clicking a cooking pot disconnected (Network Protocol Error; `CookingPotMenu` got null extra data). Two
causes: the extra data went in a separate payload, and Keystone re-queued every client payload to a later task, so it
ran after the open-screen packet that followed it. Now, as in NeoForge, `openMenu(provider, extraData)` replaces
vanilla's open-screen packet with ONE `keystone:open_menu` payload (window id, menu type, title, data); the client
builds the menu while handling it, and the data is visible to `IContainerFactory` only during that call. Nothing is
shared between server and client in memory, so a dedicated server sends the same bytes (the probe also round-trips the
payload through its codec). Client payloads now run immediately when already on the client thread (packet order kept).

Probe: a pot on a campfire, aimed at and right-clicked through `MouseHandler.onPress`. The menu now gets its data and
its block entity, but `CookingPotScreen` then throws `No enum constant RecipeBookType.FARMERSDELIGHT_COOKING` and the
client disconnects: FD adds enum constants through NeoForge enum extensions, which Keystone does not implement yet.
The probe failed until enum extensions existed (next section).

### NeoForge enum extensions (cooking pot screen, recipe book, skillet)

FD adds `RecipeBookType.FARMERSDELIGHT_COOKING`, four `RecipeBookCategories` and `HumanoidModel.ArmPose.FARMERSDELIGHT_SKILLET_FLIP`
through `META-INF/enumextensions.json` + `EnumProxy`. `EnumExtender` (a class transformer, modelled on FML 1.21.1's
`RuntimeEnumExtender`, read from the FML/NeoForge 1.21.1 sources) adds the constants while the enum class is defined:
new `public static final` fields created in `<clinit>` before `$values()`, `$values()` grown, then `EnumProxy.setValue`.
No reflection on finished enums. Entries come from each mod's `neoforge.mods.toml` `enumExtensions` file and are
sorted by (mod id, field name), so identical mod sets give identical ordinals on client and server (`RecipeBookType`
is written per `values()` in the recipe-book packet). Parameters: constant lists, `EnumProxy` fields and
`(int, Class)` method references, unboxed as FML does.

Targets: enums implementing `IExtensibleEnum`, plus the three NeoForge-patched vanilla enums FD needs
(`RecipeBookType`, `RecipeBookCategories` with NeoForge's `(Supplier<List<ItemStack>>)` constructor, `ArmPose` with
`(boolean, IArmPoseTransformer)`; vanilla constructors reserved as in NeoForge). Other vanilla enums NeoForge marks
extensible are NOT supported yet. Unsupported entries (unknown/non-extensible enum, non-javac enum shape without
`$values`, `@IndexedEnum`/`@NamedEnum`, missing or reserved constructor, wrong parameter count/type, duplicate or
un-prefixed name) are rejected one by one with a log line and a compat failure for the mod; the enum is otherwise left
as is (the mod's own lookup then fails, not class loading).

NeoForge patches mirrored (mixins): `RecipeBookCategories.getCategories` default branch (vanilla's switch throws
`MatchException` on new types) and supplied icons; `ClientRecipeBook` category finders and aggregate search tabs;
`RecipeBookManager` + `RegisterRecipeBookCategoriesEvent` (posted on the mod bus in client setup);
`RecipeBookSettings` NBT keys for modded types (`isFarmersdelightCookingGuiOpen`; without it a player with saved data
could not rejoin a dedicated server: "Invalid player data", found by the dedicated test); `PlayerRenderer.getArmPose`
asks `IClientItemExtensions`; `HumanoidModel` arm-pose default branch runs the `IArmPoseTransformer`. Switches over
these enums use ordinal/`$SwitchMap` tables, so new constants take the default branch, which is where the hooks sit.

Not done: NeoForge's filtering of modded `RecipeBookType`s for vanilla servers (`getFilteredRecipeBookTypeValues`) —
client and server must have the same mods (Keystone handshake); the recipe "group defaults to id" patch.

Tests (programmatic, not manual):
- `./gradlew :keystone-adapter-1211:test` — `EnumExtenderTest`: javac enums transformed and loaded in a fresh class
  loader; all parameter kinds, ordinals, `$values`, `valueOf`, switch default branch, `EnumProxy.getValue`, the same
  order from shuffled input, and seven rejection cases leaving the enum usable.
- Probe (`-Pkeystone.compatProbe=true`, t-jeifd, t-sodium-mix): enum ordinals, `getCategories`, icons, aggregates,
  finder-sorted recipe collections, `RecipeBookSettings` network + NBT round trips and `replaceFrom`, skillet pose via
  `PlayerRenderer.getArmPose` and `HumanoidModel.setupAnim` (arm moves), then the open-menu payload codec round trip
  (before anything opens), right-click on a heated pot through `MouseHandler.onPress`, `CookingPotScreen` with the
  recipe book toggled open and its four FD tabs, steam particles. A disconnect after joining fails the run, and every
  required probe step must report completion (a missing one fails).
- Dedicated server: `runServer -Pkeystone.serverRunDir=<dir>` (online-mode=false, player op) and
  `runClient -Pkeystone.clientServer=localhost:<port> -Pkeystone.compatProbe=true` with the same mods; the scene is
  built with op commands over the connection and the client runs the same enum/skillet/pot/recipe-book/steam probes,
  joined twice (the second join loads the saved player data).

### Filled cooking pot broken in Survival (QA retest of e84c402)

QA: breaking a filled pot with an iron pickaxe in Survival crashed the server tick:
`NoSuchMethodError DataComponentMap$Builder.set(Supplier, Object)` from FD's `collectImplicitComponents` (block loot ->
`CopyComponentsFunction`). NeoForge adds that overload (`IDataComponentMapBuilderExtensions`); Keystone only mapped the
`Supplier` overloads on `ItemStack`. Now mapped generically: `DataComponentMap.Builder.set`, the
`DataComponentHolder` interface (`get`/`getOrDefault`/`has`/`addToTooltip`), `ItemStack.addToTooltip(Supplier, ...)`,
`BlockEntity.DataComponentInput.get(Supplier)`. Super calls (`invokespecial`) to NeoForge-added methods are redirected
like virtual calls (FD's `removeFromBlockToItemMap` override called `super`). Also `Minecraft.getItemColors()` (JEI).
Audit: every `net/minecraft` method the converted FD and JEI jars reference was resolved against the 1.21.1 classes,
Keystone's classes and mixin-added interfaces; what is left is datagen-only (`DataGenerator`, tag providers with
`ExistingFileHelper`, `RecipeOutput.withConditions`) and `List.getFirst` (Java 21 runtime).

Probe (integrated and dedicated, programmatic): set a pot over a campfire with 2 tomatoes, 3 beef stew (meal slot) and
2 bowls; `/gamemode survival`, iron pickaxe; aim and mine with `MultiPlayerGameMode.startDestroyBlock` /
`continueDestroyBlock` each tick (the left-click path, normal block loot on the server). Checks: the pot breaks, the
pot item carries `farmersdelight:meal` = 3 beef stew, tomatoes and bowls drop (FD drops every slot but the meal),
pickup into the inventory, tooltip image + vanilla tooltip render, right-click on the campfire places it back, and
reopening it over the network shows the meal. Every step must report completion.

Accepted risk (Oscar, 7 Nov 2026): in 2 of ~8 automated breaks a dropped item (tomatoes once; pot and tomatoes once)
was not where the probe looked. Logged runs showed every drop spawned on the server and was never destroyed (one
failure was vanilla auto-pickup, now counted); the other cases were not fully traced, so an occasional missing or
displaced drop is unexplained. No destruction was proven. Manual QA (real input, Survival) of break / pickup /
tooltip / place / reopen kept the meal.

### Sodium and chat probes (same flag)

- Sodium (when present): `SodiumWorldRenderer` is active and has visible chunks; toggling an option, saving and reloading
  keeps the change; Sodium's video settings screen opens (screenshot). Passed: Fabric Sodium alone, and Fabric Sodium + JEI + FD
  (NeoForge). Not measured: frame rate/performance (software GL). NeoForge Sodium is blocked by design (see COMPAT.md).
- Chat (when No Chat Reports/Restrictions are present): a chat message sent by the player is shown in the chat HUD; chat
  status allows chat. This does not test reporting/signing behaviour.

### FD gap probes (batch/fd-gaps, 9 Nov 2026, same flag)
Server step `fdEvents` (t=135) and client step `fdTooltipEvent` (t=140), required when Farmer's Delight is loaded:
farmer level-1 trades include FD crops -> emerald, wanderer sells FD seeds/crops, re-loading trades is idempotent; 9 FD
biome modifiers applied (plains has wild carrots, desert has none, beach has wild cabbages); mushroom stew stacks to 16;
eating it gives Nourishment (`LivingEntityUseItemEvent.Finish`); feeding a horse via `Player.interactOn` returns SUCCESS
(`EntityInteract`); a listener doubling `LivingIncomingDamageEvent` is seen by `LivingDamageEvent.Pre/Post`; a cancelled
`LivingKnockBackEvent` leaves velocity unchanged; mushroom stew tooltip contains "Nourishment (03:00)"; a 1960 px
tooltip line wraps (8 lines). On a pot-drop failure the probe now logs the server's item entities near the pot.

Results on 9ab2f22: 1.21.1 JEI+FD ALL PASSED (the first run after reconversion/new world had 3 timing failures:
crafting-table aim and the pot drop not yet visible client-side; the pot was later picked up with its meal; rerun ALL
PASSED); Fabric Sodium + NeoForge FD + JEI ALL PASSED; NeoForge 3-mod set, Fabric 1.21.1 set, 1.21.1 native ALL
PASSED; 1.20.1 native and Forge 1.20.1 set ALL PASSED; 26.x adapter builds (client not runnable on the test box);
1.21.1 dedicated server with JEI+FD starts ("Applied 9 NeoForge biome modifier(s)").
Forge FD 1.20.1-1.3.4 (checked, not fixed): converts with 85 missing Forge APIs and the world fails to load (FD's
worldgen feature/placement types are never registered), so it is not a cheap follow-up.

QA crash fix (2b080e5 -> next commit): saving a player with FD's Nourishment crashed (`Unregistered holder ... DeferredHolder`).
New probe step in `fdEvents`: DeferredHolder and registry reference equal both ways with one hash; Nourishment + Comfort
applied through FD's holders, Comfort heals at 0 saturation; `saveWithoutId` + `PlayerList.saveAll` write both effects;
`load` back and `hasEffect(DeferredHolder)` finds them. Passed, with JEI+FD, Fabric Sodium + FD + JEI (148 passes) and
the NeoForge 3-mod set ALL PASSED. FD 1.3.4 (1.21.1) gives no food Comfort (only `ModEffects.COMFORT` exists, used by
its HUD overlay), so no Comfort tooltip line is expected.


### NeoForge 26.x server probes (batch/neo-26x, 9 Nov 2026)
`:keystone-adapter-26x:runServer -Pkeystone.smokeTest=true -Pkeystone.extraMods=<dir>` on a 26.3 dedicated server
(the 26.3 client can now run headless with `-Pkeystone.headless=true`; this probe is still the dedicated-server smoke). When Advanced Netherite 2.4.4 (NeoForge 26.3, local test jar) is
loaded, the server smoke adds: 48 items / 4 blocks registered through `DeferredRegister`; the iron pickaxe is in
`minecraft:pickaxes` and mines iron ore; block item for `netherite_iron_block`; `setblock` places it and its state has
a network id; 53 recipes load, including ones using `c:ingots/iron` (convention tags from the compat-data pack);
`advancednetherite-local.toml` and `-synced.toml` written; a creative tab lists the pickaxe; 3 global loot modifiers
read from `loot_modifiers/*.json`; 40 iron ore drops: 40 raw iron with a netherite pickaxe vs 57 with the mod's pickaxe
(ore-drop GLM); vanilla `/give` of a mod item. Result: ALL PASSED (36 checks), also with the NeoForge 26.3 set
(Chunky, Clumps, No Chat Reports, AppleSkin, Cloth Config, JEI) in the same server; FerriteCore and Lithium are blocked
by their compat patches as on 1.21.1. Regression: 1.21.1 dedicated server with FD ALL PASSED; Fabric 26.3 set (without
JEI) ALL PASSED. Fabric JEI 26.3 fails to initialise (`fabric.api.recipe.v1.sync.RecipeSynchronization` is not
provided); these changes touch no Fabric shim.

### NeoForge 26.x content set (batch/neo-26x, 15 Nov 2026)
Same server smoke with `-Pkeystone.extraMods=t-neo26-content`: 27 NeoForge 26.3 mods (Biomes O' Plenty, TerraBlender,
GlitchCore, Serene Seasons, Nature's Compass, Terralith, Lithostitched + Apollib, Balm + Kuma API, Waystones, Cooking for
Blockheads, Shogi, Crafting Tweaks, Corpse, Gravestone, Easy Villagers, Macaw's Bridges/Doors/Windows, Sophisticated
Backpacks/Core, Traveler's Backpack; local test jars, not committed). All mods construct, register and pass their
setup events; datapacks load (Lithostitched's data pack registry, Waystones' registry aliases, Cooking for Blockheads'
`neoforge:conditions` recipes); the world loads and the server reaches "Done"; smoke result ALL PASSED; breaking a block
drops only its own loot (global loot modifiers with `neoforge:loot_table_id` decode and match). Gaps found and fixed on
the way, all generic: mixins hooking an `@At(INVOKE)` call only NeoForge's patched code makes (skipped with a warning),
`NewDatapackRegistryEvent`, registry aliases, conditions on data pack registry entries, `*()` in access transformers,
NeoForge's rule-generated access widening (e.g. `CreativeModeTabs` ids), `SidedThreadGroups`, 3-argument
`SavedDataType`. Not exercised: worldgen results, block-entity item/fluid transfer in play, any client feature.
Regression (same day): NeoForge 26.3 sets `t-neo-26` (Advanced Netherite, Chunky, Clumps, NCR, AppleSkin, Cloth Config,
JEI), `t-neo26-an`, `t-neo26-jei`, `t-ncr-26` ALL PASSED.

### Fabric 26.x and first client shims (batch/neo-26x, 15 Nov 2026)
Added Fabric 26.x `RecipeSynchronization` / `SynchronizedRecipes` / `ClientRecipeSynchronizedEvent` (singleplayer path),
`KeyMappingHelper`, `ResourceLoader` (v1, on top of `ResourceManagerHelper`; no listener ordering, built-in packs or
shared-state keys yet), `FabricTooltipFlag`, `EnchantingContext`, and NeoForge client `KeyModifier`,
`KeyConflictContext`, `ClientTooltipFlag` (those first shims were compile-checked only; the 26.x client now runs headless, see below).
Server smoke: `t-fabric-26` (12 mods incl. JEI), `t-neo-26`, `t-neo26-content` ALL PASSED.

### NeoForge 26.x client (batch/neo-26x, 22 Nov 2026)
Headless `runClient -Pkeystone.headless=true` with the NeoForge 26.3 set `t-neo-26` (Chunky, Clumps, No Chat Reports,
AppleSkin, Cloth Config, Fast IP Ping, JEI + MezzConfig; FerriteCore and Lithium NeoForge builds blocked as designed).
Converter format 83 adds rewrites for `KeyMapping` constructors that take `KeyMapping.Category` and for
`Screen.getMinecraft()`. Title-screen smoke and singleplayer world smoke (`-Pkeystone.clientWorld=true`) both
CLIENT-SMOKE ALL PASSED: title and mods screens render (9 loaded mods), Glow Berries textures and item models draw in
the world, handshake and recipe/loot checks pass. JEI runs NeoForge client setup events with no error; its overlay and
recipe GUI have not been opened yet.
A title-screen smoke of `t-neo26-content` then reaches the Keystone error screen because Traveler's Backpack fails to
initialize (`FluidModel.Unbaked` constructor with `FluidTintSource`; fluid models are not ported yet). The other mods
in that set, including Sophisticated Core and Sophisticated Backpacks, initialize after KeyMapping.Category constructor
rewrites, a `KeyMapping.getKeyModifier()` mixin, `ClientHooks.registerLayerDefinition`, `StandaloneModelKey`, and
`ObfuscationReflectionHelper` (official-name reflection; 26.3 NeoForge no longer ships that FML helper).

### Official recipe/attachment payloads and dedicated content join (batch/neo-26x, 22 Nov 2026)
`runServer` plus `runClient -Pkeystone.headless=true -Pkeystone.clientSmokeTest=true -Pkeystone.clientServer=localhost:25599` with `t-neo26-content`. Official `neoforge:recipe_content` and `neoforge:sync_attachments` codecs are registered. After `OnDatapackSyncEvent`, the dedicated server sent `RecipeContentPayload` (3476 recipes / 5 types) and the client posted `RecipesReceivedEvent`. CLIENT-SMOKE ALL PASSED (Europe/London 14:40): world, inventory, ping, both backpack GUIs. Screenshots under `/workspace/qa/neo26-client/` (`*-dedicated.png`). Adding JEI 31.17.0.109 to the same world is CLIENT-SMOKE ALL PASSED (Europe/London 15:15): `keystone:registry_ids` remaps built-in registry raw ids during configuration, official `RecipeContentPayload` decodes (3954 recipes / 11 types), and JEI overlay/crafting plus both backpack GUIs open. Sophisticated Backpacks' JEI plugin used to hit the `ICustomIngredient.toVanilla` stub after payload decode; that is fixed (see the visible-client note below).

`RenderTooltipEvent`, `ClientChatEvent` and HUD layer compositing (26 layers after `RegisterGuiLayersEvent`) are wired; `FluidUtil` interact/pickup is implemented. Advanced Netherite 2.4.4 title + mods smoke is ALL PASSED after `ModLoadingContext` keeps an active container during `postMod`. Hopper prepare/verify on `t-neo26-content` in `run/26.3` was re-run after the payload/attachment wiring and is ALL PASSED (Europe/London 14:30:37 and 14:31:09).

### Own access rules instead of the NeoForge AT file (batch/neo-26x, 15 Nov 2026)

The adapters no longer bundle `keystone/neoforge_at.cfg` (copied from the reference jar); access is derived from the
mods (`AccessNeeds`). Server smoke ALL PASSED: 26.3 `t-neo26-content` (100 rules), `t-neo-26`, `t-neo26-an`,
`t-neo26-jei`, `t-ncr-26`, `t-fabric-26`; 1.21.1 `t-neoforge-1.21.1`, `t-fd`, `t-fabric-1.21.1`; 1.20.1
`t-forge-1.20.1`, `t-fabric-1.20.1`. Client smoke ALL PASSED: 1.21.1 JEI + Farmer's Delight, 1.20.1 Forge set.

### Fabric 26.x client APIs for JEI (batch/neo-26x, 15 Nov 2026)
Added `ScreenEvents`/`ScreenKeyboardEvents`/`ScreenMouseEvents`/`Screens` (mixins on Screen, Gui, MouseHandler,
KeyboardHandler), client commands v2 (ClientSuggestionProvider is the command source; client commands run before
the command is sent, and are merged into suggestions), `ClientReceiveMessageEvents` (ChatListener), fluid
`FluidVariantAttributes`/`FluidVariantRendering`, `ContainerItemContext`, `ItemApiLookup`, `SingleSlotStorage`,
`FluidStorage.ITEM` with Keystone's own bucket storage, and multiplayer recipe sync (client hello on join, server
answers and resends after /reload). The class scan finds no Fabric API class JEI 31.17 uses that Keystone lacks.
Server smoke ALL PASSED: `t-fabric-26`, `t-neo-26`, `t-neo26-content`, `t-fabric-1.21.1`, `t-fabric-1.20.1`.
The 26.3 client run reaches window creation and fails there ("Couldn't find matching GLX visual"; Vulkan has no
surface extension), with no mixin errors before that; the new client code is otherwise not exercised.

### Project Tester fixes for 65feb52 (batch/neo-26x, 15 Nov 2026)
Fixed generically, with new smoke checks (run when the mods are present):
- Mod block states had no shape cache (vanilla builds them only for blocks present when `Blocks` loads; mods register
  later). Light-occluding states such as Serene Seasons' season sensor threw in the light engine and broke chunks.
  All adapters now build the caches after mod registration. Check: every mod block state answers
  `getFaceOcclusionShape`; `setblock sereneseasons:season_sensor`.
- Mod `EntityDataSerializer`s registered in NeoForge's registry now get a vanilla id (Corpse). Check: all have ids;
  `corpse:corpse` can be created.
- NeoForge `ModelProperty`/`ModelData` on 26.x (`net.neoforged.neoforge.model.data`) (Traveler's Backpack block
  entity). Check: `setblock travelersbackpack:standard` creates its block entity.
- Hoppers push into and pull from blocks that only expose NeoForge's item capability (as NeoForge's hopper patch),
  on 1.21.1 (`IItemHandler`) and 26.x (`ResourceHandler<ItemResource>`). Checks: hopper -> Cooking for Blockheads
  counter -> hopper (26.3); hopper -> Farmer's Delight cooking pot (1.21.1).
Server smoke ALL PASSED: 26.3 `t-neo26-content`, `t-neo-26`, `t-neo26-an`, `t-neo26-jei`, `t-ncr-26`,
`qa-neo26-orig`, `t-fabric-26`; 1.21.1 `t-fd`, `t-jeifd`, `t-neoforge-1.21.1`, `t-fabric-1.21.1`; 1.20.1
`t-forge-1.20.1`, `t-fabric-1.20.1`. Not covered by the smoke: the season-sensor world after a restart.

### Block entity lifecycle and conversion cache (Project Tester retest at 7618943)
- NeoForge `IBlockEntityExtension` on every BlockEntity (1.21.1 and 26.x): `requestModelDataUpdate` (no-op),
  `getModelData` (empty), `getPersistentData` (saved as "NeoForgeData"), `invalidateCapabilities`, `onLoad` (run at
  the level's next block entity tick after the block entity joins a loaded chunk, as NeoForge) and `onChunkUnloaded`
  (server chunk unload). Check: Traveler's Backpack block entity reloads its saved data (it called
  `requestModelDataUpdate` in `loadAdditional`, so its contents were lost on restart).
- `ServerLifecycleHooks.getCurrentServer()` is real (was a throwing stub), and `runModifiers` exists with NeoForge's
  shape so Lithostitched's mixin into it applies (before, loading the class failed). Sophisticated Backpacks needs
  both (`onLoad` sets up a placed or reloaded backpack; its storage looks up the server). Check: a backpack block
  saved, reloaded with `BlockEntity.loadStatic` + `setBlockEntity`, then a hopper above moves 4 of 4 items in (26.3).
  Biome modifiers are still not applied on 26.x.
- Conversion cache (`~/.keystone/cache/converted`) shared by several instances: one converter per entry (file lock
  `<key>.lock` + in-process lock), every cache file written to a unique temp file and moved with ATOMIC_MOVE, and an
  entry whose jar (or a nested jar) is missing or unreadable is converted again instead of failing in ModDiscovery.
  The broken entry from the tester's race (`8420b2a3...-e37c6f8e.properties` without its jar) was moved out of the
  shared cache (backup in /workspace/cache-repair-backup); no other entry was incomplete.
- 26.3 client runs headless on this box: `-Pkeystone.headless=true` (SDL's offscreen EGL driver, Mesa llvmpipe
  OpenGL 4.5). Under Xvfb, GLX finds no matching visual even with LIBGL_ALWAYS_SOFTWARE / MESA_GL_VERSION_OVERRIDE.
  Fabric JEI 26.3 client: JEI starts (fixes: client entrypoints after the user is set, CLIENT_STARTED at the start of
  the main loop, `EntrypointException`, `FabricItem`/`FabricItemStack`), CLIENT-SMOKE ALL PASSED.
Server smoke ALL PASSED after this: 26.3 `t-neo26-content`, `t-fabric-26`; 1.21.1 `t-fd`; 1.20.1 `t-forge-1.20.1`.


### 26.3 visible-client fixes after the 810a5d9 real-input pass (22 Nov 2026)

Visible SP client under Xvfb (`LD_PRELOAD=.../libno-srgb-glx.so`), tester's content + JEI set; evidence under
`/workspace/qa/keystone-s1fix/` (`shots/`, `client-sp*.log`).

- Renderer rebuild after `RegisterRenderers` ran at the end of `Minecraft.<init>` while the first resource reload was
  still loading models, so a vanilla block-entity renderer could fail to bake (`Failed to create model for
  minecraft:enchanting_table`, or `trapped_chest` here; it is a race). The rebuild now waits for the loading overlay's
  reload to finish. Check: log `Compat: rebuilt entity and block-entity renderers after the startup resource reload`,
  no `failed to rebuild`, enchanting table book renders (`shots/l2a.png`).
- Custom ingredients: `ICustomIngredient`, `IngredientType`, `Ingredient.getCustomIngredient()/isCustom()` and
  `new Ingredient(ICustomIngredient)` are real (an `Ingredient` mixin delegates `test`/`items`/`display`/`isEmpty`/
  `equals`/`hashCode` to the custom ingredient). Check: no `Caught an error from mod plugin` for
  `BackpackJeiPlugin`/`CoreJeiPlugin`, no `Recipe registry plugin crashed`; JEI shows the stack-upgrade and backpack
  dye recipes (`shots/l1c.png`, `shots/l1e.png`). Not yet: custom ingredients through `Ingredient.CODEC` /
  `CONTENTS_STREAM_CODEC`.
- Creative slot diagnostics: the server logs `Compat: server ignored creative slot ...` when it rejects a packet,
  `Compat: server accepted creative slot ...` when it applies one, and `Compat: server accepted creative drop of ...`
  when slot < 0 (vanilla drop of a carried creative stack). The client logs `Compat: client sent/did not send
  creative slot ...` and `Compat: client sent/did not send creative drop of ...`. A Traveler's Backpack (and a
  diamond-block control) click-placed into the dedicated-server creative-search hotbar stays through Escape and relog;
  RCON shows the stacks in the server inventory. A still-carried stack is dropped if you click outside the GUI or close
  with an item on the cursor — that drop is vanilla, and the old reject-only diagnostics were silent for it. Press-drag
  from the creative list that does not finish a quick-craft leaves the item on the cursor (vanilla does the same with
  stone).
- `FluidModel.fluidTintSource()` is provided on 26.x (vanilla only has `tintSource()`). JEI's FluidHelper calls it when
  rendering fluid ingredients; without the method, `travelersbackpack:potion_fluid` threw `NoSuchMethodError` and JEI
  drew a red ERR. Check: search 'backpack' in JEI, hover the potion fluid, no NSME, the still-texture icon renders.
- Fluid names go through `FluidType` as on official NeoForge: `FluidStack.getHoverName()` /
  `getDescriptionId()` delegate to `getFluidType().getDescription(this)` / `getDescriptionId(this)`, and
  `FluidType.getDescriptionId()` uses `Properties.descriptionId` or lazily `Util.makeDescriptionId("fluid_type",
  registry key)`. The old `block.<ns>.<path>` fallback showed raw keys such as `block.travelersbackpack.potion_fluid`
  (TB's lang has `fluid_type.travelersbackpack.potion`, and `PotionFluidType` overrides the id to
  `item.minecraft.potion.effect.*`). Check: JEI hover of the potion fluid shows a translated name, not the raw key.
- Still open (non-blocking, tester PASS of b832415): Sophisticated Backpacks "Alchemy Upgrade" and "Advanced Alchemy
  Upgrade" have correct names but show missing-texture icons in JEI and in the creative inventory on 26.x.
- JEI overlay starting hidden is JEI's own toggle (Ctrl+O, not saved; defaults to on). Fresh run: on (`shots/inv1.png`).

## Packaging check

`./gradlew test` and the in-game smokes do not build the release packages, so run this before shipping: `./gradlew --offline assemble --continue` (Rust 1.85 from rustup, the `x86_64-pc-windows-gnu` target, and mingw-w64 for the Windows installer), then `./scripts/verify-packages.sh`. The script checks that all nine versions have a `-prism` and a `-server` zip, that no `-prism-python` zip was built, that none has a duplicate entry, and that every Prism and server zip carries all four examples (Glow Berries, Starloom, Python Berries, Starloom Python). Python support in those packs is turned off from Keystone Settings.

## API update smokes (batch/api-expansion)

The Stage 1–6 API (unreleased, on `batch/api-expansion`) is covered by the example-mod smokes on every version: a headless server smoke per adapter (`runServer -Pkeystone.smokeTest=true`, prints `SMOKE result: ALL PASSED`) and a client smoke in a world (`runClient -Pkeystone.clientSmokeTest=true -Pkeystone.clientWorld=true`, prints `CLIENT-SMOKE result: ALL PASSED`), for 26.4.1, 26.4, 26.3, 26.2, 26.1.2, 26.1.1, 26.1, 1.21.1 and 1.20.1. The smokes poll for conditions (a loaded chunk, a spawned entity) rather than sleeping fixed times. The remote-join smokes start a dedicated server and join it with `-Pkeystone.clientServer=host:port`; the joining player has to be an operator, because the example self-tests (`/pyberries stage6`, `/pystarloo stage6`) are operator-only, and vanilla's spam check kicks a non-operator who sends a burst of commands. `Worldgen.place` loads the chunks around its position, so the smoke needs no pre-loaded area.
