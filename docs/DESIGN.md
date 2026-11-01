# Architecture

## Layers
```
 ┌──────────── Mods (Java / Python) ────────────┐
 │  API mods │ mixed mods │ converted Forge mods │
 ├──────────────────────────────────────────────┤
 │  Keystone API (stable, versioned, abstract)   │  ← the "intermediate language"
 ├──────────────────────────────────────────────┤
 │  Version adapter  (1.12.2 … 1.21.x, one each)  │
 ├──────────────────────────────────────────────┤
 │  Loader core: classloading, transformers,     │
 │  Mixin, dependency resolution, mappings       │
 ├──────────────────────────────────────────────┤
 │  Minecraft (vanilla jar, remapped locally)    │
 └──────────────────────────────────────────────┘
```

## The "intermediary language" decision
Oscar's idea was an intermediary language that every mod compiles to. We get that property without inventing a new language: **the intermediate form is ordinary JVM bytecode that calls only the stable Keystone API, plus a metadata manifest.**

Why not a custom language or IR?
- **Tooling:** Java IDEs, debuggers, profilers and Gradle all work unchanged.
- **Speed:** the JIT already optimises bytecode, whereas a custom IR needs an interpreter or our own compiler backend.
- **Effort:** a new IR means writing compilers into it from Java, Python and Forge bytecode, then a runtime for it. That is years of extra work.
- **What actually makes mods cross-version is the API boundary, not the bytecode format.** If a mod never names a Minecraft class, an adapter can serve it on any version.

The Forge converter (see COMPAT.md) rewrites bytecode into calls on a compatibility layer built on this same API.

## Loader core
- **Bootstrap:** a launcher profile starts `KnotLike` main. It builds a layered classloader (game, loader, per-mod), reads manifests, resolves dependencies with semantic versioning, and selects a version adapter.
- **Mappings:** the vanilla jar is remapped locally at install time. We use Mojang's official mappings (1.14.4+) and community or MCP-derived mappings for 1.12.2–1.14.3. Mojang names are used at runtime where possible; production runs intermediary-style stable names so that names do not change between versions.
- **Transformation:** we embed SpongePowered Mixin (MIT licence), plus a small ASM transformer API for loader-internal hooks. The game is not patched at the source level (unlike Forge); everything is done with runtime injection.
- **Adapters:** one module per game version, for example `adapter-1.21.1`. Each adapter implements every API service interface with Mixins and glue code. Adapters are bundled in the loader, not in mods. A mod checks `api >= X`, and the adapter declares which API version and which optional features it supports.
- **Feature flags:** some features don't exist on old versions (for example data components, or the 1.13 "flattening" block states). The API exposes `Features.has(...)`, and adapters degrade gracefully, e.g. by mapping item components onto NBT on versions before 1.20.5.
- **Java versions:** 1.12.2 runs on Java 8, 1.17 on Java 16, 1.18–1.20.4 on Java 17 and 1.20.5+ on Java 21. Mod jars therefore compile to a **Java 8 bytecode target** (via the dev kit, with a lint for newer JDK APIs), and the API avoids newer JDK types.
- **Rendering:** versions up to 1.12.2 use LWJGL2 and fixed-function OpenGL; 1.13+ use LWJGL3; 1.17+ use core-profile shaders. The rendering API is high-level (models, render layers, simple immediate drawing) with a version-specific escape hatch.

## Player experience
- An installer jar (and later a native exe/app) detects the official launcher, Prism, MultiMC and CurseForge, and adds a profile in one click.
- An in-game mod list with config screens, update checks (opt-in) and dependency views.
- **Error screens instead of crash logs:** "Mod X needs Mod Y ≥ 2.0", "Mod Z's direct-access part does not support 1.20.1", and so on. Every error has a "Copy report" button.
- A conversion progress screen when Forge mods are converted on first run.

## Developer experience
- **Gradle plugin `keystone-gradle`:** `runClient` / `runServer` for any adapter version, plus `runMatrix` to launch the same jar on all of them.
- Project templates for Java, Python and mixed mods; a `keystone new` command-line tool.
- Javadoc and a docs site with tutorials.
- Hot reload of Python mods and resources in development.

## Python runtime
See API.md §Python. The proposal is **GraalPy** (Python 3.11-compatible, actively maintained, Java interop). It is downloaded as an optional runtime component so that Java-only installs stay small.
