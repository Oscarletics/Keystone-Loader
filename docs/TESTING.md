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

## Official launcher (secondary)
Not packaged yet. Manual route: copy the 26.3 version JSON into `versions/keystone-26.3/`, set `mainClass` to
`dev.keystone.loader.launch.KeystoneLauncher`, add the Keystone jars as libraries, add `-Dkeystone.gameVersion=26.3`.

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
