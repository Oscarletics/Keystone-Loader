# Create your first Keystone mod

This takes about ten minutes. You need **JDK 17 or newer** to run Gradle and **JDK 25** for `runClient` / `runServer`, because Minecraft 26.x needs Java 25. Gradle finds installed JDKs by itself. If it can't, add `org.gradle.java.installations.paths=/path/to/jdk25` to `~/.gradle/gradle.properties`.

## 1. Publish Keystone locally (once)

The Keystone artifacts aren't on a public Maven repository yet, so you publish them to your local Maven repository:

```bash
git clone https://github.com/Oscarletics/Keystone-Loader && cd Keystone-Loader
./gradlew publishToMavenLocal
```

This installs `dev.keystone:keystone-api`, `keystone-manifest`, `keystone-loader`, `keystone-checker`, `keystone-adapter-26x` and the Gradle plugin `dev.keystone.mod` into `~/.m2`.

## 2. Copy the template

```bash
cp -r templates/mod-template ~/mymod && cd ~/mymod
```

| File | What it is |
|---|---|
| `build.gradle` | `plugins { id 'dev.keystone.mod' }` plus `keystone { minecraft = '26.3' }` |
| `src/main/resources/keystone.mod.json` | Your mod's id, name, version, authors, entrypoints ([format](MOD_FORMAT.md)) |
| `src/main/java/com/example/mymod/MyMod.java` | The entrypoint: registers an item and a `/hello` command |
| `src/main/resources/assets/mymod/` | Textures, models, lang files (same layout as a resource pack) |

To rename the mod, change `id` in `keystone.mod.json`, the `@Mod("...")` value, the `assets/<id>` folder and the package. Pick a lowercase id such as `coolmod`.

## 3. Build and check

```bash
./gradlew build
```

This compiles to Java 8 bytecode against the stable API only, builds `build/libs/mymod-0.1.0.jar` and runs **keystone-check**:

```
> Task :keystoneCheck
build/libs/mymod-0.1.0.jar: OK, 0 warning(s)
```

`keystone-check` fails the build if the manifest is invalid or if code outside a declared `direct` package touches Minecraft or Mixin classes, so your jar keeps working across game versions.

## 4. Run the game

```bash
./gradlew runClient                                # Minecraft with Keystone + your mod, offline player "Dev"
./gradlew runServer -Pkeystone.acceptEula=true     # dedicated server on port 25565
```

On the first run, the plugin downloads Minecraft from Mojang into `~/.gradle/caches/keystone/`. The game itself runs from `run/client` or `run/server` in your project. Your mod shows up under **Mods** on the title screen. If it throws during start-up, you get an error screen that names your mod and the reason, and the full stack trace goes into `run/client/crash-reports/keystone-*.txt`.

Running `runServer` means you agree to the [Minecraft EULA](https://aka.ms/MinecraftEULA).

## 5. Next steps

* The full guides are the [Java API guide](JAVA_API_GUIDE.md) and the [Python API guide](PYTHON_API_GUIDE.md). The API reference is in [API.md](API.md). For the javadoc, run `./gradlew javadocAll` in the Keystone repo, then open `build/docs/javadoc-all/index.html`.
* [Glow Berries](../examples/glowberries) is a bigger example with blocks, items, events, config, commands, networking and an optional Mixin.
* To share your mod, give people `build/libs/*.jar`. Players put it in their instance's `mods/` folder (see [TESTING.md](TESTING.md) for the Prism instance and installer).
