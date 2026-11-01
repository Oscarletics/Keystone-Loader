# Mod format

The formal schema is [keystone.mod.schema.json](keystone.mod.schema.json) (JSON Schema 2020-12). `keystone-manifest` implements the same rules in Java and reports every problem at once, with player-readable messages.

A Keystone mod is a normal `.jar` (zip):
```
glowberries-1.0.0.jar
├── keystone.mod.json        manifest
├── com/example/...class     Java code, Java 8 bytecode target, API calls only
├── python/<package>/...     Python sources (py: entrypoints)
├── assets/ data/            resources (resource/data pack layout)
└── direct/1.21.1/...        optional version-specific direct-access modules
```

## Manifest
```json
{
  "schema": 1,
  "id": "glowberries",
  "version": "1.0.0",
  "name": "Glow Berries",
  "authors": ["Oscar"],
  "license": "LGPL-3.0-only",
  "api": ">=1.0 <2.0",
  "modules": ["core", "items", "blocks", "events", "commands"],
  "entrypoints": {
    "main":   "com.example.GlowBerries",
    "client": "com.example.GlowBerriesClient"
  },
  "depends":  { "otherlib": ">=2.0" },
  "optional": { "jei_compat": "*" },
  "side": "both",
  "direct": [
    { "versions": "1.21.1", "entry": "com.example.direct.v1211.Hooks", "mixins": "glow.mixins.1211.json", "required": false },
    { "versions": ">=1.20.1 <1.21 || 1.12.2", "entry": "com.example.direct.v1201.Hooks", "required": false }
  ]
}
```
- An entrypoint is either a Java class name or `py:<package.module>:<function>` for a Python mod (for example `"main": "py:pythonberries.main:init"`). The module must exist as `python/<package>/<module>.py` (or `.../__init__.py`) in the jar. See [PYTHON_MODS.md](PYTHON_MODS.md).
- Version ranges: `*`, an exact version, space-separated comparators that must all hold (`>=1.20.1 <1.21`), and alternatives joined by `||`. Versions compare numerically, so `26.1` > `1.21.11`.
- `api` and `modules` are what make a jar cross-version: the loader runs it on any game version whose adapter provides those modules at a compatible API version.
- Each `direct` block is loaded only on matching game versions. With `required: false` the mod runs without it; with `true` the loader shows "Glow Berries is not supported on 1.12.2 (its direct-access code only targets 1.20.1–1.21.1)."

## Resources and version overlays

`assets/` and `data/` in the mod jar load as a built-in pack. When a data format differs between game versions, put the
version-specific file under an overlay folder; on that version it replaces the base file with the same path:

| Folder | Used on | Example |
|---|---|---|
| (base) `data/`, `assets/` | 26.x | `data/glowberries/recipe/glow_pie.json` |
| `mc1_21_1/data/...` | 1.21.1 | recipe ingredients as objects, `result.id` |
| `mc1_20_1/data/...` | 1.20.1 | plural folders: `recipes/`, `loot_tables/blocks/`; `result.item` |

## Load-time checks
1. Validate the manifest schema.
2. Check API version and module availability for this adapter.
3. Resolve dependencies and conflicts.
4. Pick direct-access blocks. A bytecode scan verifies that the "API-only" code really names no `net.minecraft.*`, `com.mojang.*`, Forge, NeoForge, Fabric or Mixin classes (classes in a direct module's package are exempt), and that all classes target Java 8 (class version 52). This is `keystone-check`, which the dev kit runs on every build; the loader runs the same check before loading.
5. Show any problems on an error screen before the game loads.

## Converted mods (cache)
`.keystone/cache/converted/<sha256>/`: the rewritten jar, a generated manifest (with `"origin": "forge"` and `"mcVersion": "1.20.1"`) and `report.json`.
