# Keystone documentation

Current tagged build: **[v0.1.0-alpha.1](https://github.com/Oscarletics/Keystone-Loader/releases/tag/v0.1.0-alpha.1)** (29 Nov 2026). This is alpha software: back up worlds before playing. Native Keystone mods run on **26.1, 26.1.1, 26.1.2, 26.2, 26.3** (plus **26.4 and 26.4.1** on the `batch/api-expansion` branch), 1.21.1 and 1.20.1 (client and server). Fabric/NeoForge compatibility on the 26 line is **26.3 only** for now. `main` is ahead of that tag (native 26.1–26.2 support, and Prism/server packages for those versions). Project overview: [../README.md](../README.md).

> **The API update (Stages 1–6) is not released yet.** It is documented here from the `batch/api-expansion` branch: the public alpha "The API update" is not out and the merge to `main` is on hold. The tagged alpha.1 does not include it.

## Players
- [PLAYERS.md](PLAYERS.md): installing (Minecraft Launcher, Prism, server), upgrading, using Fabric / NeoForge / Forge mods, the conversion cache, troubleshooting and crash reports, known caveats.
- [COMPAT.md](COMPAT.md): how compatibility mode works, the per-mod results table, enum extensions, mixing ecosystems.

## Mod developers
- [FIRST_MOD.md](FIRST_MOD.md): your first Keystone mod from the template.
- [API.md](API.md): the stable Keystone API (the only part with a cross-version guarantee), including the Stage 1–6 additions (unreleased) and the [Starloom](../examples/starloom/README.md) showcase.
- [JAVA_API_GUIDE.md](JAVA_API_GUIDE.md): the full Java API guide for outside mod developers, covering getting started, the manifest, the Gradle plugin and every Stage 1–6 API with compiled examples (unreleased API update).
- [MOD_FORMAT.md](MOD_FORMAT.md): `keystone.mod.json`, version overlays, direct-access modules, the converted-mod cache.
- [PYTHON_MODS.md](PYTHON_MODS.md): Python mods (GraalPy): setup, API, errors, runtime download, limits.
- [PYTHON_API_GUIDE.md](PYTHON_API_GUIDE.md): the full Python API guide, covering the `keystone` package, every Stage 1–6 API from Python, Java interop and GraalPy specifics (unreleased API update).

## Contributors
- [DEVELOPING.md](DEVELOPING.md): building Keystone, dev/test commands, repository layout, compatibility internals.
- [DESIGN.md](DESIGN.md): architecture and the key design decisions.
- [VERSIONS_26X.md](VERSIONS_26X.md): notes on the 26 year-line: native Keystone mods on 26.1–26.4.1; Fabric/NeoForge compat is 26.3 only for now.
- [ROADMAP.md](ROADMAP.md): phases and their honest status.
- [TESTING.md](TESTING.md): the dated log of test runs (historical records, kept as written).

## Terms used
| Term | Meaning |
|---|---|
| Keystone mod / native mod | A mod built on the Keystone API (`keystone.mod.json`), in Java or Python |
| Stable API | `keystone-api`: guaranteed to work the same on every supported Minecraft version |
| Direct access | Optional version-specific code (Minecraft classes, Mixins) a Keystone mod declares per version |
| Compatibility mode / converted mod | A Fabric, NeoForge or Forge jar that Keystone converts and runs on its original game version only |
| Emulated | Keystone imitates the vanilla behaviour an event describes, but does not post every case the original loader would |
| Probe | An automated scripted test in a throwaway world (not a human) |
| QA / real input | A person playing with mouse and keyboard |
| Blocked | Keystone refuses to load the mod on purpose and says why |
