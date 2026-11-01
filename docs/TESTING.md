# Testing Keystone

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

### Known limits (client)
Expect missing textures/models/names
(no resource generation yet), and joining a *vanilla* server is unaffected. See `docs/VERSIONS_26X.md` → client plan.
Please send `logs/latest.log` from the instance if launch fails.

## Installer (official launcher, Prism, server)
* **Windows:** `Keystone-Installer-<v>.exe`. It's one file and needs no Java; a Java 21 runtime is built in.
* **macOS / Linux / Windows with Java:** `keystone-installer-<v>.jar`. This is a universal jar: Java 8+, FlatLaf included, double-click it or run `java -jar`.

Build both with `./gradlew :keystone-installer:assemble` (exe in `build/distributions/`, jar in `build/libs/`).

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
| Windows exe | see below; **not run on Windows yet** (no Windows or Wine on the box) |
| Universal jar | all 340 classes are Java 8 (major 52); FlatLaf's 5 Java 9 classes are under `META-INF/versions` (Multi-Release); FlatLaf natives for Windows, macOS and Linux included |

### Windows exe (single file, no Launch4j, no packer)
The Launch4j `.exe` was flagged by 3 antivirus engines on VirusTotal (Google, Sophos), a known Launch4j false positive, so it's gone.
The new exe is a small Go launcher (`keystone-installer/src/windows/launcher/main.go`), cross-compiled on Linux.
Inside it, a plain zip (Go `embed`, in the `.data` section, no overlay) holds:
* a Java 21 runtime, jlinked from the Temurin Windows jmods with `--strip-debug --no-header-files --no-man-pages`
* the installer jar

On first start it unpacks this to `%LOCALAPPDATA%\Keystone\installer\<hash>` (once per build; folders left by older builds are removed), then runs `runtime\bin\javaw.exe -jar app\keystone-installer.jar`.
If something fails, it shows a message box.

The icon, version info and manifest (`asInvoker`, long paths) are set with the `resedit` npm package. Building needs Go 1.22+ and Node; the Windows JDK is downloaded once into `.cache/`.
The build is reproducible: two clean builds give the same SHA-256 (jlink's timestamps in `java.exe`/`javaw.exe` are pinned).

PE check (pefile):
* x64, GUI subsystem, ASLR/DEP/high-entropy VA, valid checksum, and it imports only `kernel32.dll`.
* An icon (7 sizes), version info ("Keystone Installer", 0.1.0-SNAPSHOT) and a manifest.
* The `.data` section has entropy 8.0 because it holds the zipped runtime. It's a standard zip, not a packer: nothing decrypts or modifies code in memory.

It isn't code-signed. It hasn't been rescanned on VirusTotal (no API key on the box), so upload it before announcing a release.

## Mods screen, branding and error screen
The title screen has a **Mods** button (the Realms button is split in two) and a "Keystone <v> (N mods)" line above the version.
F3 and the server list brand show `keystone`.

![title](img/title-mods-button.png) ![mods](img/mods-screen.png)

If a mod throws during start-up, the game still opens and shows which mod failed and why. A report with the full stack
trace goes to `crash-reports/keystone-<date>.txt`; the log gets one ERROR line plus the trace. In the Mods screen, the
failed mod is shown in red. A dedicated server with a failed mod logs the same report and stops (exit code 1)
instead of running half-loaded.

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
