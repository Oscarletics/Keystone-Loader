# Compatibility Update — open findings for next week

Tracks merged onto `batch/compat-update`: `work/universal-prism-python`, `work/mod-failure-isolation`, `work/installer-rust`, and `work/compat-26x` (converter cache `FORMAT = 87`). The items below are left open from the `work/compat-26x` review and are the next fixes to land before full verification, changelog/docs polish, and release prep.

## Open findings

1. **M2 — 26.4 / 26.4.1 NeoForge client `MenuScreens.SCREENS` crash (Medium, pre-existing).**
   NeoForge mods (observed with Chunky 1.5.4) fail during NeoForge client setup on 26.4 and 26.4.1 with `NoSuchFieldError: MenuScreens.SCREENS` at `compat-shims/v1211/java/dev/keystone/compat/neoforge/NeoForgeRuntime.java:196`. 26.4 moved menu screens to `BuiltInClientRegistries.MENU_SCREEN`. Make menu-screen event construction version-aware on 26.4+.
2. **Client smoke hides isolated mod failures.**
   When a converted mod fails during client setup and is isolated by mod-failure isolation (as in M2 above), the client smoke still reports `CLIENT-SMOKE result: ALL PASSED`. Update the client smoke harness so any mod load/setup failure fails the smoke.
3. **L1 — `SmokeTest` reflective `dispatcher` lookup on 26.4 / 26.4.1 (Low, harness bug).**
   `keystone-adapter-26x/src/main/java/dev/keystone/adapter/v26/SmokeTest.java:143` calls `suggestionBox.getClass().getDeclaredField("dispatcher")`, which throws `NoSuchFieldException: dispatcher` because `dispatcher` is a `protected` field declared on superclass `CommandBox`. Walk the class hierarchy so the 26.4 suggestion checks run without a harness patch.
4. **L2 — `LegacyRequirement` `WeakHashMap` keyed by value-equal `ParseContext` records (Low).**
   `compat-shims/v26x/java/dev/keystone/compat/LegacyRequirement.java:13,25` remembers `CommandSourceStack` instances in a `WeakHashMap` keyed by `ParseContext$Simple` records, which compare by value rather than identity. Two sources with the same permission set and level collide (last recorded wins). Switch to identity semantics (or resolve the source directly from the context if 26.4 supports it).
5. **Partial 26.x client hooks.**
   - HUD layer compositing is still missing on 26.1.x and 26.4.
   - 26.4 Fabric client commands execute when typed, but tab completion is not merged yet.
6. **26.4 NeoForge `FluidTypes.of` crash.**
   `FluidTypes.of` references `Fluids.FLOWING_WATER` and `Fluids.FLOWING_LAVA` in bytecode, which 26.4 removed (`Fluids` has only `EMPTY`, `WATER`, `LAVA`), causing `NoSuchFieldError` on the first `of` / `getFluidType()` call. Fix the crash only (registry/reflective identity check) ahead of any broader fluid work.

## Larger post-update work & QA references

- Larger 26.x gaps (NeoForge fluid behaviour/rendering, 26.x biome modifiers, custom ingredient codecs): see `docs/plans/compat-26x-large-gaps.md`.
- QA reports (local box paths, outside repo):
  - `/workspace/qa/integration-batch1/REPORT.md` (first three tracks merged, isolation tidy-ups, installer fixes)
  - `/workspace/qa/compat26x-773a7dd/REPORT.md` (`work/compat-26x` review, including `qa-harness-patch.diff` for L1)
  - `/workspace/qa/integration-batch2/REPORT.md` (merge of `work/compat-26x` and post-merge smoke verification)
