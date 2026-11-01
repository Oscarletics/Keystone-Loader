# Mod format

A Keystone mod is a normal `.jar` (zip):
```
glowberries-1.0.0.jar
├── keystone.mod.json        manifest
├── com/example/...class     Java code, Java 8 bytecode target, API calls only
├── python/glowberries/...   optional Python sources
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
  "license": "MIT",
  "api": ">=1.0 <2.0",
  "modules": ["core", "items", "blocks", "events", "commands"],
  "entrypoints": {
    "main":   "com.example.GlowBerries",
    "client": "com.example.GlowBerriesClient",
    "python": "glowberries:GlowBerries"
  },
  "depends":  { "otherlib": ">=2.0" },
  "optional": { "jei_compat": "*" },
  "side": "both",
  "direct": [
    { "versions": "1.21.1", "entry": "com.example.direct.v1211.Hooks", "mixins": "glow.mixins.1211.json", "required": false },
    { "versions": ">=1.20.1 <1.21", "entry": "com.example.direct.v1201.Hooks", "required": false }
  ]
}
```
- `api` and `modules` are what make a jar cross-version: the loader runs it on any game version whose adapter provides those modules at a compatible API version.
- Each `direct` block is loaded only on matching game versions. With `required: false` the mod runs without it; with `true` the loader shows "Glow Berries is not supported on 1.12.2 (its direct-access code only targets 1.20.1–1.21.1)."

## Load-time checks
1. Validate the manifest schema.
2. Check API version and module availability for this adapter.
3. Resolve dependencies and conflicts.
4. Pick direct-access blocks. A bytecode scan verifies that the "API-only" code really names no `net.minecraft.*` classes; violations become warnings in development builds and errors in release.
5. Show any problems on an error screen before the game loads.

## Converted mods (cache)
`.keystone/cache/converted/<sha256>/`: the rewritten jar, a generated manifest (with `"origin": "forge"` and `"mcVersion": "1.20.1"`) and `report.json`.
