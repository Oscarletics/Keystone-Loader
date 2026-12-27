# 26.x large gaps — plan only

Oscar decides whether any of this is in the compatibility update. Nothing here is implemented. Estimates are rough working days for one person who already knows this tree, including a smoke on the versions the change touches. They are not a commitment.

## NeoForge fluid types

**Scope.** Mods can already ask for a `FluidType`. `FluidTypes` maps empty, water and lava, `BaseFlowingFluid.getFluidType()` returns the type the mod built, and `FluidStack` names and descriptions go through the type. `FluidInteractionRegistry` looks interactions up by type. `FluidType` stores the usual properties (motion scale, drown, extinguish, hydrate, boating, path type, density, temperature, viscosity, sounds). Queries that only read those fields return them.

What a player still does not get: vanilla entity and fluid code never asks those fields. A custom fluid does not slow movement, drown, extinguish fire, hydrate farmland, float a boat, or change mob pathfinding. Fog and fluid rendering are not wired. A full fluid-mask bake of `neoforge:fluid_container` is still the leftover called out in `docs/COMPAT.md`.

**Approach.**

1. Stop `FluidTypes.of` from naming `Fluids.FLOWING_WATER` and `Fluids.FLOWING_LAVA` by bytecode. 26.3 still has those fields. 26.4 and 26.4.1 `Fluids` has only `EMPTY`, `WATER` and `LAVA`. The references sit in the method body, so the class loads, and the first `of` / `getFluidType()` call on 26.4 throws `NoSuchFieldError`. Compare fluid identity through the registry (or resolve the flowing fields reflectively and treat a missing field as "no flowing form") before any other fluid work. This is a crash, not a behaviour port, and it should land on its own with a 26.4 call that touches a vanilla fluid.
2. Pick the vanilla methods that already special-case water and lava (entity travel, drown, fire extinguish, farmland hydration, boat floating, pathfinding) and branch on the `FluidType` query instead of the fluid identity. Do this per version: 26.1 through 26.4 do not share those method bodies. Keep the vanilla water and lava results identical to an unmodded game; `FluidTypes` already sets those flags to match.
3. Leave `@StubRest` hooks that mods rarely override as throwing stubs until a real mod calls one. Rendering and fog are a separate pass after the gameplay flags. The fluid-container model bake stays out of this plan unless a mod on the 26.x content set is blocked on it.

**Risk.** A wrong branch changes how ordinary water and lava feel. Each version's entity and fluid methods have to be checked in the jar, not assumed from 26.3. The flowing-field crash is easy to miss because it only happens when `FluidTypes.of` runs.

**Time.** About half a day for the 26.4 field crash and a dedicated-server call that used to throw. About four to six days for the gameplay flags across the seven 26.x versions, with one server smoke that stands in a custom fluid and one that checks vanilla water still behaves. Rendering and fog are another two to three days and are not included in that.

## NeoForge biome modifiers on 26.x

**Scope.** On 1.21.1, `BiomeModifierLoader` reads `data/<namespace>/neoforge/biome_modifier/*.json`, decodes the built-in modifiers (`none`, `add_features`, `remove_features`, `add_spawns`, `remove_spawns`) plus mod codecs, rewrites each biome holder in place, and refreshes `ChunkGenerator.featuresPerStep`. Farmer's Delight wild crops and mushroom colonies on 1.21.1 go through this.

On 26.x those files are excluded (`compat-shims/v26x/neo-excluded.txt`: `net/neoforged/neoforge/common/world/`, `BiomeModifierLoader.java`, `NoneBiomeModifier.java`). `docs/COMPAT.md` already says biome modifiers are not applied. 26.1, 26.3 and 26.4 `Biome` still has `getGenerationSettings()`, and `BiomeGenerationSettings` still has `features()`, `getCarvers()` and `CODEC`. That is the surface a port would use. It does not mean the 1.21.1 field writes (`climateSettings`, `generationSettings`, `mobSettings`) still compile.

**Approach.**

1. On each of 26.1, 26.3 and 26.4, confirm whether a biome holder can be replaced or its generation and spawn lists mutated after the registry is frozen. 26.4 `Biome` is a final class. If the components are not writable, the 1.21.1 assignment does not port: the modifier has to produce a new `Biome` and the holder has to be updated the way that version allows, or the modifier has to be applied while biomes are still being decoded.
2. Re-enable the loader and the built-in modifier types only after that write path exists. Check biome JSON shape and `ModifiableBiomeInfo` against the 26.x biome codec (`DIRECT_CODEC` / `NETWORK_CODEC` on 26.4). Conditions (`neoforge:conditions`) have to keep skipping modifiers whose condition fails.
3. Refresh whatever structure now caches features per step. The 1.21.1 `featuresPerStep` supplier may have moved.
4. Prove it with a worldgen probe, not only a "modifier applied" log. The 1.21.1 evidence was Farmer's Delight wild crops and mushroom colonies. A 26.x content mod that ships `neoforge/biome_modifier` JSON is the right fixture if one is already in the content set; otherwise a tiny datapack in the smoke is enough. Do not claim a feature generates because the modifier was decoded.

**Risk.** This rewrites world generation. A bad write corrupts biomes for every new world and can desync the client registry. Saved chunks keep the features they already generated; the change is about new chunks. Applying modifiers twice (integrated server plus a later dedicated reload) has to stay idempotent the way the 1.21.1 weak set tries to.

**Time.** About four to six days: one day to learn the write path on three jars, two to three to port the loader and the five built-in modifiers, one to two for a worldgen probe on 26.1 and 26.4. Mod-specific modifier codecs (Farmer's Delight `add_features_by_filter`) are extra and only worth it if that mod is in the 26.x set.

## Custom ingredient codecs

**Scope.** In memory, 26.x custom ingredients work. `CustomIngredients.wrap` stores an `ICustomIngredient` on the vanilla `Ingredient` (`IngredientExtMixin`), and `test`, `items`, `display` and equality use it. `ICustomIngredient.toVanilla()` is that wrap.

They do not survive JSON or the network. 26.1, 26.3 and 26.4 `Ingredient` still has `CODEC` and `CONTENTS_STREAM_CODEC`. Neither is wrapped. The 1.21.1 `wrapCodec` reads a `type` field and a compound array through `NeoForgeRegistries.INGREDIENT_TYPES`. It cannot be copied: 26.x `Ingredient` is a `HolderSet`, not a list of `Ingredient.Value`, and the 26.x shim has `ICustomIngredient` and `IngredientType` only. `CompoundIngredient`, `DifferenceIngredient` and `IntersectionIngredient` are not ported. `docs/COMPAT.md` already says a custom ingredient is not serialized through those two codecs. Sophisticated Backpacks' JEI dye recipes on 26.3 were the evidence that the in-memory path works and the wire format does not.

**Approach.**

1. Wrap `Ingredient.CODEC` the way 1.21.1 wraps it, adapted to the 26.x JSON shape: an object with `type` decodes through the ingredient-type registry; anything else stays the vanilla codec. Encode writes `type` plus the custom codec. Register the built-in types a real 26.x mod actually sends. Port compound, difference and intersection only if a mod in the content set ships them.
2. Wrap `CONTENTS_STREAM_CODEC` separately. A JSON `Codec` wrapper does not implement a `StreamCodec`. The network form needs its own byte layout (a marker the vanilla codec does not use, then the type id, then the custom codec's bytes) and has to reject unknown types without shifting the rest of the recipe packet.
3. Keep the air-holder filter in `IngredientExtMixin`. A dedicated-server recipe packet can still decode a set that contains air; that path is unrelated to custom types and has to keep working.
4. Prove a custom ingredient round-trips a recipe packet: encode on a dedicated server, decode on a client (or in the smoke's packet pair), and `test` the same stacks as before the packet. A JSON reload of a recipe that uses the ingredient is the second check. Do not bump the converter `FORMAT` unless converted jar bytes change; this is a codec shim.

**Risk.** A bad stream codec disconnects every client when recipes sync, including recipes that are not custom. Unknown type ids must fail that one ingredient, not the packet. Wrapping the codec in a static initializer of `Ingredient` can run before the type registry exists.

**Time.** About three to five days: one to pin the 26.1 and 26.4 codec shapes, two to write the JSON wrapper, the stream wrapper and the type registry, one to two for the recipe-packet smoke. Built-in compound ingredients, if required, add about a day.
