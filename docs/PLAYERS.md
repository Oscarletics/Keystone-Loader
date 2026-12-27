# Player guide

For Keystone **v0.1.0-alpha.2**, "The API Update" ([v0.1.0-alpha.2](https://github.com/Oscarletics/Keystone-Loader/releases/tag/v0.1.0-alpha.2)), an **alpha** pre-release: back up worlds before using it. That release ships pre-built installer, Prism and server packages for all nine supported Minecraft versions: **26.4.1, 26.4, 26.3, 26.2, 26.1.2, 26.1.1, 26.1, 1.21.1 and 1.20.1**. **The API update (Stages 1–6) is included**, together with the Starloom example mods, the Keystone Settings screen and opt-in local crash reports.

- [Requirements](#requirements)
- [Installing](#installing)
- [Upgrading](#upgrading)
- [What's new: the API update](#whats-new-the-api-update)
- [Using Fabric, NeoForge and Forge mods](#using-fabric-neoforge-and-forge-mods)
- [The conversion cache](#the-conversion-cache)
- [Keystone Settings](#keystone-settings)
- [Troubleshooting and crash reports](#troubleshooting-and-crash-reports)
- [Known caveats](#known-caveats)
- [What was tested, and how](#what-was-tested-and-how)

## Requirements
| Minecraft | Java | Native Keystone mods | Compatibility mode |
|---|---|---|---|
| 26.4.1 | 25 | yes (client + server) | Fabric and NeoForge mods whose range includes 26.4.1 (dedicated server smoked; headless client title smoked). A mod built only for 26.3 is still blocked |
| 26.4 | 25 | yes (client + server) | same as 26.4.1 |
| 26.3 | 25 | yes (client + server) | Fabric 26.3 and NeoForge 26.3 mods (client + server). Known gaps on 26.3: Sophisticated Backpacks Alchemy / Advanced Alchemy Upgrade missing-texture icons; custom ingredient codecs; leftover `particle` texture-slot warnings |
| 26.2 | 25 | yes (client + server) | Fabric and NeoForge mods whose range includes 26.2 (dedicated server and client title smoked). Some client events are missing; see [VERSIONS_26X.md](VERSIONS_26X.md) |
| 26.1.2 | 25 | yes (client + server) | dedicated server and client title smoked. No Hud compositing and no Gui screen lifecycle |
| 26.1.1 | 25 | yes (client + server) | Fabric and NeoForge dedicated servers smoked, and the client title smoke passed. No Hud compositing and no Gui screen lifecycle |
| 26.1 | 25 | yes (client + server) | dedicated server and client title smoked. Same client gaps as 26.1.2 |
| 1.21.1 | 21 | yes | Fabric and NeoForge 1.21.1 mods |
| 1.20.1 | 17 | yes | Fabric and Forge 1.20.1 mods (basic) |

Native Keystone mods (Java and Python) run on **26.1, 26.1.1, 26.1.2, 26.2, 26.3, 26.4, 26.4.1**, 1.21.1 and 1.20.1 (client and server). Fabric and NeoForge mods whose declared Minecraft range includes the running version also load on those 26.x releases. A mod built for a different version is still refused, for example `built for Minecraft 26.3, but this is 26.1`, and the game still starts. Remaining gaps (client events, 26.4 command suggestions, convention tags) are in [VERSIONS_26X.md](VERSIONS_26X.md).

The Minecraft Launcher brings its own Java; Prism can download it. A dedicated server needs that Java installed. On
1.21.1 and 1.20.1 the first launch downloads Mojang's mappings and remaps the game locally (a few seconds, cached in
`~/.keystone/cache`).

## Installing
### Installer (Minecraft Launcher or Prism)
1. Download `Keystone-Installer-0.1.0-SNAPSHOT.exe` (Windows) or `keystone-installer-0.1.0-SNAPSHOT.jar` (any OS, Java 8+, run `java -jar keystone-installer-0.1.0-SNAPSHOT.jar`).
2. Pick the Minecraft version, then **Client** and Minecraft Launcher or Prism, or **Server**. Optionally tick the example mods (Glow Berries and Starloom; the Python option adds Python Berries and Starloom (Python), which downloads GraalPy on first start). Click **Install**.
3. Minecraft Launcher: choose the "Keystone <version>" installation and press Play. Prism: press F5 and launch "Keystone <version>".
4. Put mod jars in the `mods` folder the installer shows.

The Windows exe isn't code-signed; SmartScreen or antivirus tools may warn. The installer logs to `%LOCALAPPDATA%\Keystone\installer.log` on Windows.

Command line: `java -jar keystone-installer-0.1.0-SNAPSHOT.jar --official | --prism | --prism-zip | --server [--minecraft 26.4.1|26.4|26.3|26.2|26.1.2|26.1.1|26.1|1.21.1|1.20.1] [--dir PATH] [--example] [--python-example]`; `--example` installs Glow Berries and Starloom, `--python-example` installs Python Berries and Starloom (Python); `--help` lists everything. The installer GUI also has a version picker; the default is 26.4.1. The installer attached to the v0.1.0-alpha.2 release offers all nine versions: **26.4.1, 26.4, 26.3, 26.2, 26.1.2, 26.1.1, 26.1, 1.21.1 and 1.20.1**.

### Prism zip
In Prism Launcher: **Add Instance > Import**, choose `Keystone-<mc>-prism.zip`, launch it, and add mods to the instance's `mods` folder. Each Prism zip includes the Java examples and the Python examples (Python Berries and Starloom (Python)). Python support is on, so the first launch with a Python mod downloads GraalPy (about 198 MB). Turn it off under **Mods > Keystone Settings**, then restart, to skip Python mods and that download. The alpha.2 release bundled 18 zips (a plain and a Python variant per version); current builds ship one Prism zip per version.

### Dedicated server
Unzip `Keystone-<mc>-server.zip`, run `start.sh` (macOS/Linux) or `start.bat` (Windows) with the right Java, and on first start
set `eula=true` in `eula.txt` (Mojang's EULA). Put the **same mods** in the server's and every client's `mods` folder (see
below). A Keystone server with Keystone content refuses vanilla clients and clients with different Keystone mods.

## Upgrading
Upgrading from an older dev build has **not been tested**. The safe route:
1. Back up the world (`saves/` or the server's `world/`) and your `mods` folder.
2. Install the new release as a new installation / new Prism instance / new server folder.
3. Copy the `mods` folder and the world into it.

Converted mods are rebuilt automatically when the converter changes (see the next section); nothing needs deleting.

## What's new: the API update
> **Released in v0.1.0-alpha.2** ("The API Update", 20 December 2026), which includes the Stage 1–6 API, the Starloom example mods, the Keystone Settings screen and opt-in local crash reports.

Mods built on the Keystone API can add much more to the game on every supported version: new ores that generate in the world, recipes, loot, advancements, enchantments, custom item and block rendering, and mods that talk to each other. The **Starloom** example mods show it: craft Star Shards and Star Glass, find Star Ore underground, enchant the Star Needle and Star Circlet at an enchanting table or anvil (they work like iron tools), and try `/starloom tour` (or `/pystarloo tour` for the Python version) for a kit of everything. Prism zips and server zips ship Glow Berries, Starloom and the Python versions. Python support can be turned off in Keystone Settings. Enchanting works the same on every version (on 1.20.1 Keystone resolves vanilla's `sweeping` enchantment under the newer `sweeping_edge` id too). The self-test commands (`/pyberries stage6`) are for operators only; other players get a permission message. A dedicated server's console and log show the English text from Keystone mods' language files instead of raw translation keys.

## Using Fabric, NeoForge and Forge mods
Drop the jar into `mods`. On first launch Keystone detects the loader, checks the Minecraft range, converts it, and
writes a report to `logs/keystone-compat.txt`. Each mod runs only on the game version it was built for.

- **Mixing loaders works:** e.g. Fabric Sodium together with NeoForge Farmer's Delight and JEI on 1.21.1 in the same game.
  Install the Fabric API jar if a Fabric mod needs it, as usual. See [COMPAT.md](COMPAT.md#9-mixing-ecosystems).
- **Sodium:** use the **Fabric** build. The NeoForge/Forge Sodium builds are blocked with a message. FerriteCore: also use the Fabric build.
- **Same mods on both sides:** for NeoForge mods that add enum constants (Farmer's Delight's cooking-pot recipe book
  does) the client and server must have exactly the same mods, or ordinals can disagree.
- Mods that fail checks are listed on the error screen with the reason; Keystone does not half-load them.

Per-mod status: [COMPAT.md](COMPAT.md#7-results-dev5-baseline-jei--farmers-delight--sodium-rows-updated-for-dev7).

## The conversion cache
Converted jars are cached in `~/.keystone/cache/converted`, keyed by the original jar's SHA-256, the game version and
the converter format version. So:
- replacing or updating a mod jar converts it again (new hash);
- a Keystone update that changes conversion bumps the format version and reconverts everything;
- deleting `~/.keystone/cache` is always safe (it only costs a slower next launch, and on 1.21.1 / 1.20.1 a mappings re-download).

## Keystone Settings
**Mods** > **Keystone Settings** opens Keystone's own settings page (Done or Esc returns to the Mods screen). It has three tabs:
- **Privacy & Diagnostics:** the **Python support: On/Off** toggle (on by default), the **Local crash reports: On/Off** toggle (off by default), the **Export crash report** button with the result and exact path shown below it, how many reports are saved, and a note that everything stays on your computer: nothing is uploaded and no telemetry is sent. Python support applies on the next launch. While it is off, Python mods are not loaded at all: they are left out of the mods list, they add no data pack or resource pack, and Keystone does not download or start the Python runtime. The jars can stay in the `mods` folder. The log says each one was skipped because Python support is disabled. That skip is not a crash and not a loading failure. A mod that mixes Java and Python entrypoints is left out too, because its pack ships in the same jar. Java-only mods load as usual. The setting is `python.enabled` in `config/keystone.toml`.
- **Compatibility Cache:** how many converted mods are cached, how many files and how much space they use in `~/.keystone/cache/converted`, and **Clear compatibility cache**. Clearing removes the cached converted jars and their metadata only (mappings, the remapped game and the Python runtime stay); converted mods are rebuilt on the next launch.
- **Mods & Info:** the Keystone and Minecraft versions, how many native and converted mods are loaded, Java and OS, and the update status. Keystone does not check for updates online.

All settings are local; the settings page makes no network requests.

## Troubleshooting and crash reports
1. Read `logs/keystone-compat.txt` (what converted, what was blocked or reported missing) and `logs/latest.log`.
2. If the game crashes, Keystone writes a crash report into `crash-reports/`.
3. Remove compatibility-mode mods one at a time to find the cause; for rendering problems remove Sodium first.
5. **Local crash reports (opt-in, off by default).** Set `crashReports.local = true` in `config/keystone.toml`, or open **Mods**, press **Keystone Settings**, and on the **Privacy & Diagnostics** tab press **Local crash reports: Off** to turn it on. While it is on, every crash the game saves gets a Keystone report in `keystone/crash-reports/` with the time, versions, Java/OS, loaded and converted mods, compatibility warnings and the stack trace (paths under your home folder are written as `~`). **Export crash report** (on the same **Privacy & Diagnostics** tab, and on the Keystone error screen) copies the latest one to `keystone/crash-reports/export/keystone-crash-report-latest.txt` and shows the exact path. Reports stay on your computer; nothing is uploaded. The newest 50 are kept.
4. Check [COMPAT.md](COMPAT.md) for known gaps before reporting. Reports go to the repository's issues; attach both log files and the crash report.

### Safe mode

If the game will not start because of a mod, start it with mods turned off:

- Add the JVM argument `-Dkeystone.safeMode=true`. In Prism: **Edit Instance → Settings → Java arguments**. In the Minecraft Launcher: edit the Keystone installation, **More Options**, JVM arguments. On a dedicated server, add it to `start.sh` / `start.bat`. The value has to be `true`.
- Or create an empty file named `keystone-safe-mode` in the game directory or in the `mods` folder. The game directory is the `--gameDir` folder (the instance folder in Prism and the Minecraft Launcher). A dedicated server has no `--gameDir`; put the file in the folder that contains `mods`.

Keystone logs that safe mode is on and loads no mods, so you can reach the title screen or the server console. Remove the broken jar from `mods`, then remove the JVM argument or delete the `keystone-safe-mode` file, and start again.

A mod that fails on its own — a jar that is not a valid zip, an invalid `keystone.mod.json`, or setup code that throws — is skipped and named in the log and on the Keystone error screen. The other mods still load, including on a dedicated server. A skipped jar is logged as `SKIPPED:`. A mod whose setup code throws is logged as `Skipping <name> (<id> <version>): … Other mods will still load.` A mod that fails a dependency or Minecraft-version check is different: a dedicated server still refuses to start until that is fixed, so a world is not opened with the wrong mod set.

When the game does crash, Keystone's log names the mod whose class is on the stack trace when it can tell (`Crash attributed to mod …`). With local crash reports turned on, the same line is in the report under **Likely responsible mod**.

<a id="known-caveats-dev7"></a>
## Known caveats
**Farmer's Delight (NeoForge 1.21.1)**
- Villager/wanderer trades and wild crops now work (since batch/fd-gaps). Trades are set up when the world starts; `/reload` doesn't change them.
- Crop growth, mob griefing and effect-cure events are **emulated** (vanilla behaviour imitated), not full NeoForge event support.
- Soup tooltip lines and tooltip wrapping work; `RenderTooltipEvent` getters still don't.
- Wild crops only generate in newly generated chunks (as with NeoForge).
- `HideBlockBreakProgressMixin` is retargeted onto the vanilla break-progress method when its extra parameter is unused. The unit test uses the real mixin bytes and a stub dispatcher, and a 1.21.1 client logs the retarget. A 1.21.1 client with Farmer's Delight 1.3.4 watched destroy stage 8: the canvas rug drew no crack overlay and oak planks beside it still did, and the screenshot matches that. NeoForge fluid types aren't supported; datagen-only APIs are not provided.
- **Accepted drop risk:** in automated tests, 2 of about 8 cooking-pot breaks had a drop missing or displaced; one was
  vanilla auto-pickup, the other is unexplained. No item destruction was proven, and human QA kept the meal. Oscar
  accepted this risk (first noted for dev7). Avoid breaking a pot holding something valuable in a world you care about.

**General**
- NeoForge and Fabric compatibility on **Minecraft 26.3** (client + dedicated server; Project Tester PASS of `b832415`) is the content-mod baseline. The same conversion also runs on 26.1 through 26.4.1 when the mod's own version range allows it; see the table above. A 26.3 server plus a Keystone client can join the 27-mod content set (Biomes O' Plenty, TerraBlender, Waystones, Sophisticated Backpacks, Traveler's Backpack and others); official recipe packets arrive, both backpack GUIs open, and a dedicated join with JEI works after `keystone:registry_ids` remaps built-in registry ids. Still open: Sophisticated Backpacks Alchemy / Advanced Alchemy Upgrade icons show a missing texture (names are correct); custom ingredients are not yet serialized through `Ingredient.CODEC` / `CONTENTS_STREAM_CODEC`; leftover `particle` texture-slot warnings on custom backpack models; attachment sync is wired but not fully proven. Forge 1.20.1 supports basic mods only (Forge Farmer's Delight 1.20.1 does not load: 85 missing Forge APIs).
- Only `IExtensibleEnum` enums plus `RecipeBookType`, `RecipeBookCategories` and `ArmPose` can be extended.
- Nothing about chat or messaging mods implies any security or privacy guarantee.

## What was tested, and how
| Area | Status | Evidence |
|---|---|---|
| Native Keystone mods on 26.1, 26.1.1, 26.1.2, 26.2, 26.3, 26.4, 26.4.1, 1.21.1 and 1.20.1 | tested | example mods: automated client + server smoke (and Oscar's own game on 26.1 / 26.3 / 1.21.1 / 1.20.1) |
| JEI 1.21.1 | mostly works | probes + real-input QA (lookups, search, tooltips, key binds) |
| Farmer's Delight 1.21.1 | mostly works, caveats above | probes on integrated and dedicated server; real-input QA of cooking pot, recipe book, cutting board, break/pickup/place |
| Sodium (Fabric build), alone and mixed | works (experimental) | client smoke tests |
| Sodium (NeoForge build) | blocked | — |
| NeoForge + Fabric content mods on 26.3 | implemented (client + server); open items in the caveats | Project Tester PASS of `b832415`; earlier headless smokes |
| Other listed mods | partial | mostly smoke tests only; see COMPAT.md |

Dev7 evidence is split into **probes** (scripted, programmatic input) and **real input** (a person playing). The dated
details are in [TESTING.md](TESTING.md).
