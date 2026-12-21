# Port notes: Nomadic Tents 1.21.1 -> 26.1.2 (NeoForge)

Branch: `port/26.1.2` (based on `dev`). **Nothing is committed.** Status: compiles, `./gradlew build` produces
`build/libs/nomadictents-26.1.2.0.jar` with Infiniverse jar-in-jar. **Never launched.** Treat everything below
as untested at runtime beyond this:
`./gradlew runGameTestServer` now starts cleanly (JDK 21 installed), loads all recipes, advancements, dimension type
and biome with no ERROR/Exception lines in `run/logs/latest.log`. The client was **not** launched and nothing
gameplay-related was tested.

Fixes found by that first run:
- All 177 `advancement/recipes/*.json`: 26.1 requires `requirements` to list every criterion exactly. They now
  contain a single OR group of all criteria (previously only `has_ingredient` + `has_the_recipe`, with extra
  unused `has_ingredient_N` criteria). Side effect: the recipe now unlocks when any ingredient is picked up.
- `TentColorRecipe` / `TentLayerRecipe` constructors called `ItemStackTemplate.create()` during data load, which
  threw "Components not bound yet". They now build the result template with a `DataComponentPatch` instead.
  Existing component patches on a recipe result are not merged (none of the shipped recipes have any).

Why it was never launched: the NeoForm `downloadAssets` task needs a Java 21 install, and the machine only had
Java 26 and 8 (Gradle's foojay download failed). Install JDK 21, then see "How to test".

## Build and toolchain changes
- NeoForge `26.1.2.130`, ModDevGradle `2.0.151`, Java toolchain 25 (matches NeoForge's 26.1.2 MDK).
- Parchment removed (26.1 is unobfuscated). `data()` run -> `clientData()`.
- Gradle wrapper set to **9.9.4** (MDK uses 9.2.1; 9.2.1 cannot run on Java 26, which was the only JDK here).
  If you build on JDK 25 you can go back to 9.2.1.
- JEI -> `jei-26.1.2-neoforge(-api):29.54.0.123`.
- `mod_version` = `26.1.2.0`, `neo_version_range` = `[26.1,)`, `minecraft_version_range` = `[26.1.2]`.
- Old access transformer (SRG names) deleted; nothing in the code needs it now.

## Infiniverse (vendored)
- No 26.1 artifact is published. Upstream `Commoble/infiniverse` `main` (MIT) already targets 26.x.
- Built locally with only: ModDevGradle 2.0.151, NeoForge 26.1.2.130 instead of a PR build, Gradle 9.9.4,
  foojay plugin 1.0.0. The diff is in `../infiniverse-26.1.2-changes.patch`, base commit in
  `../infiniverse-base-commit.txt`.
- Published to `libs-maven/` (Maven layout, javadoc jar removed), license copy in
  `libs-maven/INFINIVERSE-LICENSE.txt`. `build.gradle` adds it as a repo and `jarJar`s
  `net.commoble.infiniverse:infiniverse:${infiniverse_version}` (`26.1.0.1-nomadictents.1`; the qualifier marks a local
  build). Rebuild steps and the build patch are in `libs-maven/infiniverse-build/`.
- Risk: upstream 26.1 support is marked "tentative" in its own history. Check
  `DynamicDimensionHelper.getOrCreateWorld` actually creates and reloads dimensions.

## Java changes by area
- `ResourceLocation` -> `Identifier` everywhere; `ResourceKey.location()` -> `identifier()`;
  `BuiltInRegistries.X.get(id)` -> `getValue(id)`.
- `registries/RegUtils`, `NTBlockRegistry`, `NTItemRegistry`: block and item `Properties` now need
  `setId(...)` before construction. New helpers `RegUtils.block/item` use `DeferredRegister.register(name, Function<Identifier,T>)`
  to set it. Item blocks use `useBlockDescriptionPrefix()`. `Tiers` -> `ToolMaterial`.
- `block/*`: `updateShape` (new 8-arg signature, `ticks.scheduleTick`) in `FrameBlock`, `DoubleTentBlock`,
  `QuarterTentBlock` (`getTentBlock` takes `LevelReader`); `TentDoorBlock.entityInside` new signature.
- `item/TentItem`, `MalletItem`: tooltip signature (`TooltipDisplay`, `Consumer<Component>`), `releaseUsing`
  returns boolean, `ItemUseAnimation`, cauldron interaction via `CauldronInteractions.WATER`,
  `displayClientMessage` -> `sendOverlayMessage`, `flag.hasShiftDown()`.
- `recipe/*`: now extend the new `ShapedRecipe` (CommonInfo, CraftingBookInfo, `ItemStackTemplate` result).
  Codecs/serializers are static `CODEC`/`STREAM_CODEC`/`createSerializer()`. `getSerializer()` returns
  `RecipeSerializer<ShapedRecipe>` through an **unchecked cast**, because `ShapedRecipe` fixes the type.
- `util/Tent`: no longer implements `INBTSerializable`; plain `serializeNBT()`/`deserializeNBT(CompoundTag)`.
- `tileentity/TentDoorBlockEntity`: `saveAdditional(ValueOutput)` / `loadAdditional(ValueInput)`; tent is stored
  as a `CompoundTag` under the same key, owner UUID via `UUIDUtil.CODEC`, `spawnAtLocation(ServerLevel, ItemStack)`.
- `NTSavedData`: codec-based `SavedDataType` with id `nomadictents:tents`.
- `dimension/*`: `TeleportTransition` + `Entity.teleport`, `EmptyChunkGenerator` signature updates
  (`applyCarvers` lost its step arg, `createStructures` gained `ResourceKey<Level>`).
- `event/NTClientEvents`: block tint via `RegisterColorHandlersEvent.BlockTintSources` (`BlockTintSources.grass()`);
  item tint via new `client/TentColorTintSource` registered as `nomadictents:tent_color`.
- `integration/JEI*Recipe`: rewritten for the new `ICraftingCategoryExtension` (`getIngredients` returns `SlotDisplay`s).
  The old custom `setRecipe` was not actually overriding anything (its `@Override` was commented out).

## Behavior changes (deliberate)
- **Time/sleep sync removed.** The tent dimension type now has `"default_clock": "minecraft:overworld"` so tents
  share the overworld clock. The old `onPlayerWake` / `onPlayerChangeDimension` handlers in `NTEvents` are gone.
  Vanilla 26.1 lets each level advance its default clock when its own players sleep, so a lone sleeper in a tent
  would skip the night for everyone. `NTEvents.onSleepFinished` cancels `SleepFinishedTimeEvent` in a tent when
  `SLEEPING_STRICT` (default true) is on and anyone in the respawn dimension or another tent is awake, matching
  1.21.1. Not yet tested in multiplayer.
- Raids: 1.21.1 `"has_raids": false` maps to the `minecraft:gameplay/can_start_raid` attribute, which defaults to
  true in 26.1. `tent.json` now sets it to false explicitly.
- Chorus fruit restriction now listens to `EntityTeleportEvent.ItemConsumption`.
- **Saved data location and migration.** The tent ID -> dimension UUID map used to live in `<world>/data/nomadictents.dat`.
  It is now overworld saved data `nomadictents:tents` (`dimensions/minecraft/overworld/data/nomadictents/tents.dat`).
  The 26.1 world upgrade (`DimensionStorageFileFix`) only moves vanilla files, so the old file stays where it was.
  `NTSavedData.get` reads it once when the new data does not exist yet (same NBT layout and codec), then saves it to
  the new location. The old file is left in place as a backup. Tent interiors stay at `dimensions/nomadictents/<uuid>/`
  in both versions. The migration runs again in a later session if the new data is still empty (for example after a read
  error), and it never runs over a new-format file that exists, even one that failed to parse. **Not yet tested with a
  real 1.21.1 world.**

## Data/resources
- `dimension_type/tent.json` and `worldgen/biome/tent.json` rewritten to the 26.1 format (attributes, clock, timelines),
  modeled on vanilla overworld/plains. Values like sky/fog color were converted from the old ints.
- All `data/nomadictents/recipe/*.json`: ingredients converted to the 1.21.2+ format (`"item"` -> plain id string,
  `"tag"` -> `"#tag"`) with a regex pass; custom recipe types unchanged apart from that.
- `assets/nomadictents/items/*.json` generated for all 91 items (one per `models/item/*.json`), with
  `minecraft:constant` tint for `indlu_wall` and `nomadictents:tent_color` tint for `*_shamiyana` tents.

## Known limitation: clock item
The vanilla clock spins randomly inside tents. Vanilla `assets/minecraft/items/clock.json` only uses the real-time source for `minecraft:overworld` (`minecraft:context_dimension`), and tent dimensions have dynamic UUID ids. A fix by overriding that vanilla file was tried and **deliberately removed** so the mod does not alter a vanilla item or conflict with other mods. Sleeping and the shared overworld clock are unaffected.

## Not checked (please review)
- Advancement JSON in `data/nomadictents/advancement/recipes` (left as is).
- Structure `.nbt` files, block models and blockstates, lang files, `tags/`.
- Whether the indlu wall block model's `tintindex` matches the registered tint source list (one source, index 0).
- `NTConfig` compiled unchanged; behavior not verified.
- Fixed a bug from 1.21.1: `TentDoorBlockEntity.entityInside` checked `nonplayers_enter_on_collide` for players too,
  so with players on and non-players off, players could not walk in. Each option now applies only to its own group.
- `neoforge.mods.toml` dependencies use `type = "required"` instead of the old `mandatory = true`.

## How to test (Windows, PowerShell)
```powershell
# 1. install JDK 21 (needed by NeoForm's asset download), e.g.
winget install EclipseAdoptium.Temurin.21.JDK
# 2. from this folder
.\gradlew.bat build
.\gradlew.bat runGameTestServer
.\gradlew.bat runClient
```
Checklist: main menu with no registry/data errors; every tent item has model + texture; shamiyana tint;
recipes craft (size, layer, color); build a tent, enter it, exit it; tent time matches overworld; save, quit, reload;
tent keeps its dimension after restart; JEI shows the tent recipes.

## Highest-risk files to read closely
`recipe/Tent*Recipe.java` (+ `NTRecipeRegistry`), `tileentity/TentDoorBlockEntity.java` (save/load),
`dimension/EmptyChunkGenerator.java`, `dimension/DynamicDimensionHelper.java`, `NTSavedData.java`,
`registries/RegUtils.java`, `data/nomadictents/dimension_type/tent.json`, `worldgen/biome/tent.json`.

## Fixes from the subagent code review
- `TentSizeRecipe` / `TentLayerRecipe` copied the input tent's full component map. Since 1.21.2 that also includes
  the input item's default `item_name` and `item_model`, so a size upgrade produced e.g. a giant tent named and drawn
  as a large one. They now copy only the input's component patch.
- `assets/nomadictents/items/indlu_wall.json`: the `minecraft:constant` tint needs an int, not a hex string. It is now
  `6710579` (0x666533). The old value would have failed to load on the client.
- `tent.json`: added `audio/background_music` (copied from vanilla overworld; it defaults to no music in 26.1, and
  1.21.1 tents had normal music) and `gameplay/nether_portal_spawns_piglin: true` (from the old `"natural": true`).
- `NTEvents.onSleepFinished` (lowest priority): every level that shares the tents' clock moves it to the next morning
  when its players finish sleeping. If two levels finish within 100 ticks of each other (overworld and a tent, or
  two tents), the second move would skip a whole extra day, so it is now cancelled.
- The reviewer also reported these from 1.21.1, left unchanged: `spawnpoint != Vec3.ZERO` is a reference comparison
  (harmless); `NTConfig.getFloorBlock` can return air instead of falling back to dirt for an invalid block id; tent
  IDs can be reused after a crash before saved data is written.
