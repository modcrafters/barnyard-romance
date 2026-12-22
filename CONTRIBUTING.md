# Contributing

## Setup

You need Java 25 for Minecraft 26.3, Java 21 for 1.21.1 and Java 17 for 1.20.1. In IntelliJ IDEA (2025.2 or newer), open the folder that contains `gradlew.bat`, set the Project SDK and the Gradle JVM to Java 25, and refresh the Gradle project. Then start the game with the **Fabric Client** or **NeoForge Client** run configuration. The **Forge** run configurations start on Gradle's Java 17 rather than the project SDK, since Forge 1.20.1 can't run on Java 25.

Minecraft 1.12.2 is a Gradle build of its own in `legacy/forge-1.12.2`, on Gradle 5.6.4 and Java 8, so the sync doesn't import it. The sync writes run configurations that start it through this build on its Java 8 toolchain: **Forge Client (1.12.2)** (`gradlew runClient1.12.2`), with the herd sticks in the creative tab, and **Forge Scenarios (1.12.2)** (`gradlew runScenarios1.12.2`), which plays every scenario on a dedicated server and so accepts [Mojang's EULA](https://aka.ms/MinecraftEULA). A third, **Forge Client with Serene Seasons (1.12.2)** (`gradlew runClientSerene1.12.2`), is the client with the real seasons mod. In `legacy/forge-1.12.2`, `-Pserene=true` adds it to `runClient` and `runScenarios`. IntelliJ's debugger doesn't reach the game in these runs.

`gradlew collectJars` builds every jar and copies them to `build/libs/<mod version>/`.

## How the code is laid out

One codebase builds four jars: Fabric and NeoForge for 26.3, NeoForge for 1.21.1, and Forge for 1.20.1. The build uses [Stonecutter](https://stonecutter.kikugie.dev).

- Common code is in `src/`, Fabric code in `fabric/src`, NeoForge code in `neoforge/src` and Forge code in `forge/src`. Shared code keeps to Java 17, for 1.20.1: no pattern matching in `switch`, and Java 21 library methods such as `Math.clamp` and `List.getFirst` go through `hearthlib.util.Jdk`.
- The plain-Java core, `core/src/main/java`, is the code with no Minecraft in it at all: rules, config, layout maths, text keys. It's shared with every Minecraft version down to 1.12.2, so it builds for Java 8 (`--release 8`, against 1.12.2's Gson 2.8.0 and Guava 21): no records, switch expressions, pattern matching or `var`, and newer library methods such as `List.of` go through `hearthlib.util.Jdk`. Its classes keep their packages and land in each mod jar beside the rest; Stonecutter never touches it, so it has no version comments. Logging goes through `Constants.LOG`, a `hearthlib.util.Log`; a game API that wants an SLF4J logger gets `GameLogger.LOG`. Messages use SLF4J's `{}` placeholders, and `LogCallsScanTest` fails a log call whose arguments don't match them. Its unit tests are in `core/src/test`, and test helpers the version tests share are in `core/src/testFixtures`.
- The public API other mods compile against is its own source set, `src/api`, plus its plain types (`Sex`, `SizeClass`, `AgeStage` and the like) in core. Each loader's `src/api` holds that loader's native events (`api/neoforge`, `api/fabric`). The mod jars include all of it; `apiJar` builds the separate API jars.
- Code that differs between versions is marked with comments such as `//? if >=1.21.6 {`. The optional **Stonecutter Dev** plugin highlights them.
- Some files exist as a copy per version under `versions/<mc>/src`, and the 1.20.1 copies are mostly the same as the 1.21.1 ones. A fix to a `versions/1.21.1` copy usually needs the same fix in its `versions/1.20.1` copy.
- To work on another version, run the Gradle task `Set active project to <mc>`. Run `Reset active project` before you commit: git must always hold the 26.3 state. The one exception is `forge/src`: Forge only has 1.20.1, so its code is written for 1.20.1 and stays that way.

## How the code is split

The common code is split into Hearth Lib, core, features and hooks.

- **Hearth Lib** (`net.modcrafters.minecraft.hearthlib`, in common, the core folder and each loader module) is the generic code the mod family shares: the loader basics (`HearthServices`), text, data keys, the game day, server-scoped state, paths, the probe-gated mixin plugin, and 1.20.1's stand-ins for newer vanilla classes. It ships inside the mod's jar for now and may become its own mod. It imports nothing from Barnyard Romance, and `HearthLibBoundaryScanTest` fails if it does, comments included, since Stonecutter keeps the other versions' code in them.

The plain-Java core folder (`core/`) is a different thing from the core package: it holds classes from every part below, each in its usual package, and the same rules apply to them.

- **Core** (`core` and the packages under it) is what the whole mod shares: the config, text, age, the animal record, events, tick order and registration. Core imports only core.
- A **feature** is a top-level package such as `eggs`, `milk` or `herd`. Other features talk to it only through its `api` package, which holds a `<Name>Api` interface and the values it passes (some are interfaces callers implement, such as stats' `AnimalSubject`). A feature imports core, its own classes and other features' `api` packages. An `api` package imports only core and other `api` packages.
- A **hook** plugs the mod into the game: mixins, `client`, `look`, `command`, `compat`, the `fabric` and `neoforge` modules, `BarnyardRomance` and `BarnyardFeatures`. Hooks and tests may import anything, except that outside `compat` only its top level (`AnimalModCompat`, `AnimalMods`, `JadeBridge`) may be imported.
- **Compat** code for another mod lives in `compat.<modname>`, with that mod's mixins in `compat.<modname>.mixin`. The interfaces and lists the rest of the mod reaches it through are in `compat` itself. No Java outside `compat` names a supported mod's id (`CompatIdsScanTest`).
- Core, features and hooks may all import the public API (the top-level `api` package in `src/api` and the core folder). The API imports nothing from the mod: Gradle keeps `src/api` from seeing `main`, and `ApiSourcesTest` keeps it to Minecraft, the JDK and itself.
- `FeatureBoundaryScanTest` checks every import against these rules, with no exceptions. When an import breaks them, add a method to an `api`, post an event, or move the class.
- To add a feature, write a `<Name>Feature` class in its package and add it to the list in `BarnyardFeatures`. It registers everything the feature brings: items and blocks, its fields in the animal record, attachments, event listeners and tick hooks. List its items by id in `BarnyardTab`; a stack that needs more than an id is registered with `registrar.tabEntry`, named in `BarnyardTab` and listed in `TabEntries`, which start-up checks.
- Give a feature an `api` package only when core or another feature calls into it. Callers get it with `FeaturesRepository.get(<Name>Api.class)`.
- A tick hook's name must also be placed in the order in `AnimalTicks`. A tick hook with no place there stops the game at start-up.
- To support another animal mod, write a `<Mod>Compat` in `compat.<modname>` that implements `AnimalModCompat`: its species, each with its `SpeciesDefaults` (birth, eggs, fighting, taming, milk, breeding ladder, sitting shape), and anything else it registers in `extras`. Add it to `AnimalMods.all()`. Mixins into the mod's classes go in `compat.<modname>.mixin`, listed by a `<Mod>MixinPlugin` (a `ProbedMixinPlugin` naming one class file of the mod for each mixin), in a `barnyard_romance.compat.<modname>.mixins.json` beside the others, with the folder's name added to `compat_mixin_mods` in `gradle.properties`. Add its target class and a handler to `COMPAT_MIXINS` in `FarmModsGameTests` so the farm-mods runs check that the mixin applies.

## Documentation

How the mod plays, its settings and its data pack files are documented on the [wiki](https://github.com/modcrafters/barnyard-romance/wiki), not in this repository. A change to any of them needs its wiki page updated once it's released. The README stays short.

## Tests

| Command | What it runs |
| --- | --- |
| `gradlew :core:test` | Unit tests for the plain-Java core, built for Java 8 |
| `gradlew :26.3:test`, `gradlew :1.21.1:test`, `gradlew :1.20.1:test` | Unit tests that need Minecraft, and the source scans |
| `gradlew :fabric:26.3:runGametest` | Game tests on Fabric |
| `gradlew :neoforge:26.3:runGameTestServer`, `gradlew :neoforge:1.21.1:runGameTestServer` | Game tests on NeoForge |
| `gradlew :forge:1.20.1:runGameTestServer` | Game tests on Forge |
| `gradlew :fabric:26.3:runClientGametest` | Client tests, which open a real game window |

Game tests live in `src/gametest` (shared), `fabric/src/gametest`, `neoforge/src/gametest` and `forge/src/gametest`, with overrides under `versions/1.21.1/src/gametest` and `versions/1.20.1/src/gametest`. They build a small second mod, `barnyard_romance_gametest`, that only the game test runs load, so none of them ship in the mod's jars and main code can't depend on them.

A new shared game test also needs a `@GameTest` wrapper in `fabric/src/gametest/.../fabric/gametest/`. Without one, it's silently skipped on Fabric. It also goes in the hand-kept lists in `ForgeSharedGameTests` (forge) and `NeoForgeBreedingGameTests` (neoforge), or it's skipped there.

Game tests that work differently on 1.20.1:

- The creative tab: Forge 1.20.1 fills a tab only on the client, so the server test checks the list of items the tab is given, and the tab itself is checked by hand.
- The herd book over the network: 1.20.1 sends text as chat JSON, which turns numbers in a translation into text. The book reads the same on screen, so the test checks that what comes back encodes to the same bytes instead of being equal.
- An untracked fox's size: 1.20.1's body size is the mod's own, so no other mod can scale an animal, and the test skips the fox another mod scaled.

### With Naturalist

These runs test compatibility with [Naturalist](https://modrinth.com/mod/naturalist). Each has its own game folder under `runs/naturalist-*`, and Gradle copies the jar into that folder's `mods`, so the mod doesn't compile against Naturalist or ship it. On NeoForge and Forge the IntelliJ run configs copy it too, after a Gradle sync. Fabric's runs start from Gradle only.

| Command | What it runs |
| --- | --- |
| `gradlew :neoforge:1.21.1:runClientNaturalist`, `gradlew :fabric:26.3:runClientNaturalist`, `gradlew :forge:1.20.1:runClientNaturalist` | The game with Naturalist |
| `gradlew :neoforge:1.21.1:runGameTestServerNaturalist`, `gradlew :fabric:26.3:runGametestNaturalist`, `gradlew :forge:1.20.1:runGameTestServerNaturalist` | Game tests with Naturalist loaded |

Naturalist needs a newer NeoForge on 26.3 than the mod builds against, so add `-Pneoforge_version=26.3.0.101` to the `:neoforge:26.3` versions of these commands.

### With the farm-animal mods

These runs test compatibility with the farm-animal mods the mod has hooks for: [Untitled Duck Mod](https://modrinth.com/mod/untitled-duck-mod), [Friends&Foes](https://modrinth.com/mod/friends-and-foes), [Meadow](https://modrinth.com/mod/lets-do-meadow), [Autumnity](https://modrinth.com/mod/autumnity) and [Environmental](https://modrinth.com/mod/environmental), with the libraries they need. Each run has its own game folder under `runs/farm-mods-*`, and Gradle copies exactly the jars for that build into its `mods`, so the mod doesn't compile against them or ship them. On NeoForge and Forge the IntelliJ run configs copy them too, after a Gradle sync. Fabric's runs start from Gradle only. The jars are pinned by Modrinth version id in `gradle/farm-mods-runs.gradle`.

| Command | What it runs |
| --- | --- |
| `gradlew :neoforge:1.21.1:runClientFarmMods`, `gradlew :neoforge:26.3:runClientFarmMods`, `gradlew :fabric:26.3:runClientFarmMods`, `gradlew :forge:1.20.1:runClientFarmMods` | The game with the farm-animal mods |
| `gradlew :neoforge:1.21.1:runGameTestServerFarmMods`, `gradlew :neoforge:26.3:runGameTestServerFarmMods`, `gradlew :fabric:26.3:runGametestFarmMods`, `gradlew :forge:1.20.1:runGameTestServerFarmMods` | Game tests with the mods loaded |

NeoForge 1.21.1 and Forge 1.20.1 load all five mods. Only Untitled Duck Mod and Friends&Foes have a 26.3 build, so the 26.3 runs load just those two. Untitled Duck Mod's 26.3 build needs a newer NeoForge than the mod builds against, so add `-Pneoforge_version=26.3.0.103` to the NeoForge 26.3 runs. A run names the mods it should have in `-Dbarnyard_romance.expect_mods`, and a farm-mod game test fails, rather than passes empty, when one of them is missing.

Untitled Duck Mod needs a newer NeoForge on 26.3 than the mod builds against, so add `-Pneoforge_version=26.3.0.103` to the `:neoforge:26.3` versions of these commands.

### With Serene Seasons

Seasons come from [Serene Seasons](https://modrinth.com/mod/serene-seasons) through Hearth Lib's `Seasons` (`hearthlib.compat.sereneseasons`). The mod compiles against Serene's API and GlitchCore (`compileOnly`, pinned by Modrinth version id in each `gradle.properties`) but never ships them. The season game tests use a test season instead, so they run in every game test run; these runs also load the real mod and check that its season reaches Hearth Lib.

| Command | What it runs |
| --- | --- |
| `gradlew :neoforge:1.21.1:runGameTestServerSereneSeasons`, `gradlew :neoforge:26.3:runGameTestServerSereneSeasons`, `gradlew :fabric:26.3:runGametestSereneSeasons` | Game tests with Serene Seasons and GlitchCore loaded |

Forge 1.20.1 has no such run: Serene's 1.20.1 build and GlitchCore need Forge 47.3, and the runs are on 47.1.3. On 1.12.2 the run is `./gradlew runScenarios -Pserene=true -Pminecraft.eula=true` in `legacy/forge-1.12.2`. CI doesn't run these either, so run them before a pull request that touches seasons.

### With Fresh Animations

`gradlew :fabric:26.3:runClientFreshAnimations`, `gradlew :neoforge:26.3:runClientFreshAnimations`, `gradlew :neoforge:1.21.1:runClientFreshAnimations` or `gradlew :forge:1.20.1:runClientFreshAnimations` starts the game with [Fresh Animations](https://modrinth.com/resourcepack/fresh-animations) and the two mods it needs, Entity Texture Features and Entity Model Features. The run has its own game folder, `runs/fresh-animations-client`. Gradle copies the two jars into its `mods` and the pack into its `resourcepacks`, and switches the pack on in its `options.txt`. On NeoForge and Forge the IntelliJ run config does the same after a Gradle sync.

Forge 1.20.1's mods are published with Minecraft's SRG names, and its dev game runs on Mojang's, so on Forge every one of these runs remaps its jars first (`runModsSource` in `gradle/modrinth-maven.gradle`). A dev run can't show whether a mixin into another mod's class finds its target in a real game: the mod's compat mixins name such a method by both names on 1.20.1. `SrgMixinNamesTest` (in `gradlew :1.20.1:test`) fails when a mixin in the release jar names a Minecraft method without its SRG alias or targets one without a refmap entry; a real Forge server is the check that the hooks apply (see [Before a release](#before-a-release)).

## Before a release

CI runs client tests only on Fabric 26.3. NeoForge 1.21.1 has its own copy of the renderer mixin, which shares almost no lines with 26.3's, so check it by eye before you push a release tag. Start the game with `gradlew :neoforge:1.21.1:runClient` in a creative world:

- A pregnant cow widens sideways as her pregnancy goes on, and only sideways.
- Rams, bulls and billy goats have horns, a calf has none, and a goat shows only the mod's horns, not vanilla's as well.
- Roosters have a comb and wattles, and hens have none.
- A hen sitting in a nesting box is drawn inside it.
- Sneaking while looking at an animal shows its stat card, and the herd book opens, pages and shows heads.

Forge 1.20.1 has its own copies of the screens, the hover card and the renderer mixins, and it draws animals' sizes with its own hooks, so check it the same way with `gradlew :forge:1.20.1:runClient`.

- The herd book opens with its bookmark tabs, turns pages with the mouse wheel and Page Up and Page Down, and its icons show their tooltips.
- The feeder, nesting box and pail windows show their sprites, and a pail shows its milk.
- A pregnant cow widens sideways, and horns, combs and wattles look as they do on 1.21.1, on cattle, goats, sheep and chickens.
- Looking at an animal shows its card, sneaking shows the stat card, and both show the same after a relog on a dedicated server (`gradlew :forge:1.20.1:runServer`).
- Big and small animals look their size side by side, feet on the ground, with shadows to match. A name tag sits just above the head at its usual size, a lead reaches the fence or player, an animal named Dinnerbone hangs upside down within its hitbox (F3+B), and a big horse fits its own inventory screen. A rider on a big horse, camel or ostrich sits on its back, and riding one along a wall or through a 2-wide gap doesn't snap back. The same goes for ducks in `runClientFarmMods` (GeckoLib) and Naturalist's animals.
- The compat hooks apply in a real game, not only in the dev runs, which use Mojang's names: put the release jar (from `forge/versions/1.20.1/build/libs`) and the compat mods' own jars on a real Forge 1.20.1 server started with `-Dmixin.debug.export=true`, summon each compat animal and thrown egg, and check with `javap -c` that the classes in `.mixin.out` call the mod's `barnyardromance$` handlers.
- The same jar loads on NeoForge 1.20.1 (the `net.neoforged:forge:1.20.1-47.1.106` installer from maven.neoforged.net): the world loads, the log has no mixin failures, and a summoned cow has a `sex` in `barnyard_romance:animal_data` (`data get entity`).

## Pull requests

- CI runs all of the above on every pull request. The `all-versions` check must pass before a change can merge.
- If players will notice the change, add short bullets for them at the top of `## Unreleased` in `CHANGELOG.md`. Changes to only CI or docs don't need any.
- New text goes in `assets/barnyard_romance/lang/en_us.json`. `LangFileTest` fails if the code uses a key the file doesn't have, or if the file has a key nothing uses.
