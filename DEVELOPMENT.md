# Hammer development

[Player guide](docs/player-guide.md) · [Build and test](#build-and-test) · [Player action checks](#player-action-checks)

## Commands

Find all three stages under **Tools & Utilities** in Creative. With cheats enabled or operator permissions, use these commands to get a fresh Hammer. Powered versions start fully charged.

| Stage | Command |
|---|---|
| Forged | `/give @s hammer:hammer` |
| Resonant | `/give @s hammer:resonant_hammer` |
| Tempest | `/give @s hammer:tempest_hammer` |

For development, Creative players and operators with gamemaster permission can use `/hammer ability` on the main-hand item. Use `lightning`, `teleport`, `throw`, `mining` or `config` to toggle one component. Use `all` to apply the default set or `clear` to remove it. Try these on a spare item because they change its saved settings.

## Developer reference

### Data Components

| Component | Purpose |
|-----------|---------|
| `MULTI_BLOCK_MINING` | Selected mining shape, pattern parameters and favorite shapes |
| `TOOL_CONFIG` | Selected drops, speed, vein matching and auto torches |
| `INACTIVE_ENCHANTMENTS` | Earned levels switched off in Settings. Vanilla enchantments hold only the active effects. |
| `LIGHTNING_ABILITY` | Spawn lightning at target |
| `TELEPORT_SURFACE_ABILITY` | Teleport to surface |
| `THROWABLE_ABILITY` | Throw item as projectile |
| `HAMMER_ACTION` | Selected right-click action |
| `HAMMER_STAGE` | Forged, Resonant or Tempest |
| `HAMMER_CHARGE` | Shared charge for ore strikes, Seismic Scan and Ground Slam |
| `RIGHT_CLICK_ACTION` | Fallback ability for Auto |
| `MULTI_TOOL_ABILITY` | Enables axe/shovel/hoe actions (strip, path, till) |

Saved mining modes clamp the radius to 0–3 and the vein limit to 1–64. Custom throws with a nonpositive or nonfinite return speed use the default of four blocks per tick. Enabling block breaking on an ordinary Hammer throw spends one charge per successful break.

Seismic Scan uses the common `c:ores` tag, groups face-connected ore blocks and rounds each deposit center to a two-block grid. The server shares the search budget across players.

### Right-Click Action

In Auto, the `RIGHT_CLICK_ACTION` component configures the fallback after block transformations. It stores an Identifier referencing one of the ability components.

| Ability ID | Effect |
|------------|--------|
| `hammer:throwable_ability` | Throw the item as a projectile |
| `hammer:multi_block_mining` | Cycle mining mode |
| `hammer:lightning_ability` | Spawn lightning at target block |
| `hammer:teleport_surface_ability` | Teleport to surface |

### Multi-Tool Ability

The `MULTI_TOOL_ABILITY` component enables tool modifications on right-click:

| Setting | Effect |
|---------|--------|
| `strip` | Strip logs/wood (like axe) |
| `flatten` | Create grass paths (like shovel) |
| `till` | Till dirt to farmland (like hoe) |

In Auto, a successful tool action takes priority over the configured fallback. On NeoForge 1.21.1 and 26.1.2, items need to declare their supported tool actions through `canPerformAction()`.

### Adding Abilities to Items

```java
// In item registration
ItemStack stack = new ItemStack(myItem);
stack.set(HammerRegistry.MULTI_BLOCK_MINING.get(), MiningModeData.DEFAULT);
stack.set(HammerRegistry.TOOL_CONFIG.get(), ToolConfig.DEFAULT);
stack.set(HammerRegistry.THROWABLE_ABILITY.get(), ThrowableAbilityData.DEFAULT);
stack.set(HammerRegistry.RIGHT_CLICK_ACTION.get(), new RightClickAction(Identifier.fromNamespaceAndPath("hammer", "throwable_ability")));
stack.set(HammerRegistry.MULTI_TOOL_ABILITY.get(), MultiToolAbilityData.DEFAULT);
```

### Event Handlers

Mining uses a server game-mode mixin for the completed center break. Other abilities use loader-specific events and mixins. The table lists the NeoForge hooks.

| Event | Handler |
|-------|---------|
| Server player mining action | Retain the hit face and complete multi-block mining once the center is removed |
| `PlayerEvent.BreakSpeed` | Mining speed modification |
| `PlayerInteractEvent.LeftClickBlock` | Visual feedback |
| `PlayerInteractEvent.RightClickBlock` | Right-click abilities and multi-tool |
| `PlayerInteractEvent.RightClickItem` | Right-click abilities (in air) |
| `ExtractBlockOutlineRenderStateEvent` | Block outline rendering |

## Build and test

Stonecutter discovers each target from its `versions/<game>-<loader>/gradle.properties` from this checkout, with 26.1.2 NeoForge as the editable default. Gameplay and UI live in `src/main`. Loader entrypoints, event adapters, and loader-specific resources live in `src/fabric` and `src/neoforge`. ModDevGradle builds the NeoForge targets and Loom builds the Fabric targets. Run the Gradle wrapper with Java 25. The 1.21.1 jars run on Java 21 and the 26.x jars run on Java 25. Stonecutter evaluates loader conditions such as `//? if neoforge {` and Minecraft version conditions such as `//? if <26.3 {` before Java compilation. For example, both loaders use the same mining-speed calculation, with a NeoForge break-speed event and a Fabric mixin calling it.

```sh
./gradlew :1.21.1-fabric:build :1.21.1-fabric:runGameTestServer
./gradlew :1.21.1-neoforge:build :1.21.1-neoforge:runGameTestServer
./gradlew :26.1.2-fabric:build :26.1.2-fabric:runGameTestServer
./gradlew :26.3-fabric:build :26.3-fabric:runGameTestServer
./gradlew :26.4.1-fabric:build :26.4.1-fabric:runGameTestServer
./gradlew :26.1.2-neoforge:build :26.1.2-neoforge:runGameTestServer
./gradlew :26.3-neoforge:build :26.3-neoforge:runGameTestServer
./gradlew :26.4.1-neoforge:build :26.4.1-neoforge:runGameTestServer
```

Use `gradlew.bat` on Windows. Each target writes `hammer-<minecraft>-<loader>-<mod-version>.jar` to `versions/<minecraft>-<loader>/build/libs/`. Set the Hammer version for all targets with `mod_version` in the root `gradle.properties`. To run a single server test, pass `-PgameTestFilter=hammer:hammer_tunnel_gaps` to the version's GameTest task.

Both loaders write a GameTest XML report to `versions/<target>/run/gameTestServer/gametest.xml`. Each CI target uploads that report, its server log, any crash report, and the JUnit XML available from the run in the `tests-<target>` artifact.

For client checks, run `./scripts/test_hammer.ps1 -Target 26.3 -SourceWorld <closed-save-directory>` in PowerShell 7. Add `-Loader neoforge` to run against NeoForge. Choose a save from the same Minecraft version. All supported game versions and both loaders support the quarry and stair-outline scenarios. You can also select `-Scenario powers`, `radial`, `throw-input` or `progression`. Disposable saves, screenshots and logs are under `.tmp/world-playtests/`.

### Player action checks

Run `hammer:hammer_adaptive_*` for unenchanted speed choices, actual block progress and saved Efficiency stacks. Dirt and stone should take two ticks on Adaptive, deepslate four. Only Tempest can switch to Instabreak.

Run `hammer:hammer_progression_enchantments` for Survival anvil costs, switching earned levels and grinding an inactive Hammer. Use `hammer:hammer_give_stages` for table eligibility and `hammer:hammer_progression_locks` for server-side unlock checks.

Use the [client runner](#build-and-test) with the indicated `-Scenario`, target, loader and a closed save for that Minecraft version.

- **Choose both wheels in one hold** (`-Scenario radial`). With Seismic Scan unlocked, hold **C**, click Walkable Tunnel on the left, click Seismic Scan on the right, hover over Throw, then release. The wheels close and the held Hammer keeps Walkable and Scan on the server. The scripted client remaps **C** to **V** and also checks the reverse click order. With no explicit choice, releasing over an enabled shape, ability or setting selects it. Opening Settings alone still allows release selection.
- **Replace a held Hammer** (`-Scenario radial`). While holding the remapped key, swap in a named Tempest in the same slot. The wheels must close before release. Both tools keep their charge and settings, the slot and camera stay put and a fresh hold selects Walkable on the replacement.
- **Share the default C binding with Block & Brush** (`-Scenario shared-wheels -WorkshopJar <matching-workshop.jar>`). Select Walkable, release, then hold **C** again. Swap in a Mallet while the Hammer wheels are open. The server must report Outline (`line`) at the swap and after release, then Roof only after a fresh hold and click. Check the parked Hammer and both screenshots (`shared-wheels-hammer.png` and `shared-wheels-mallet.png`). Block & Brush’s Roof confirmation must appear only in the action bar. Supply additional matching jars with `-ExtraModJar $floraJar,$frenchiesJar` to check coexistence. The runner copies jars into the disposable client only.
- **Preview all nine blocks before a swing** (`-Scenario hammer`, GameTest `hammer:hammer_flat_3x3_all_faces`). Select 3×3 and aim at the center of a stone wall. The scripted client checks violet lines on the eight neighboring outlines and along the seams around the targeted block before mining. During a slow swing the fixture replaces one neighbor with bedrock and verifies the crack count drops from nine to eight, then to zero when interrupted. The headless test covers all six faces.
- **Match the descending stair preview across air** (`-Scenario stair-outline`). Start mining the wall face, then aim at the top of the same block during the swing. The client preview must retain the five original wall-facing tread positions across the gap. The server must place a north-facing cobblestone stair at each previewed position. To check the visible teal outline through rock, use `-Scenario hammer`. Its quarry also checks the five treads, cleared headroom and intact stone around the cut.
- **Cut across a two-column cave** (GameTest `hammer:hammer_tunnel_gaps`). Strike the wall in ascending and descending stair modes. The swing bridges the two empty columns, preserves bedrock in its path and ends at the fifth column. This headless case checks the resulting blocks. Use the client checks above for the preview.
- **Change dimension during a descending cut** (GameTest `hammer:hammer_mining_cross_dimension`). Queue an early stop, switch the fake Survival player’s server level and let the delayed break finish. Neither the old swing nor a repeated stop may touch identical coordinates in the Nether. Veto a fresh center break, check the following tick, then accept a fresh cut there and a delayed cut back in the Overworld. Each accepted cut should drop three cobblestone, bridge the gap and trigger the observer without spending charge.

- **Return a named Hammer** (`-Scenario throw-input`). Throw the Hammer, wait for the catch and verify the original item returns once. The server test `hammer:hammer_charged_survival_reload` also covers a partially full inventory. On NeoForge it rejects an overflow drop and reloads the projectile before retrying.
- **Respect protected blocks** (GameTest `hammer:hammer_block_action_dispatch`). Veto one neighbor, allow another and check both positions after Auto, Strip, Path and Till.

### Publishing

Set the registry project IDs in [`.github/mod-publishing.json`](.github/mod-publishing.json) after registering each project. Use separate Modrinth projects for testing and production. Add the release notes to [CHANGELOG.md](CHANGELOG.md) and follow the [shared publishing setup](https://github.com/jeremyepling/minecraft-workspace/blob/1b8576868ec11aedd06df143a5afbd9c98b3a7b1/ci/README.md).

## Agent skills for Hammer

Start with the [Hammer agent guide](AGENTS.md) in the active checkout for tool controls, loader boundaries, and test conventions. Install shared skills through the [Minecraft workspace setup](https://github.com/jeremyepling/minecraft-workspace/blob/main/README.md).

- Use [minecraft-model-iteration](https://github.com/jeremyepling/minecraft-workspace/blob/main/workspace/skills/minecraft-model-iteration/SKILL.md) for item models and textures and [minecraft-item-custody](https://github.com/jeremyepling/minecraft-workspace/blob/main/workspace/skills/minecraft-item-custody/SKILL.md) for thrown-Hammer recovery, mining drops, and item components.
- Use [minecraft-mod-playtest](https://github.com/jeremyepling/minecraft-workspace/blob/main/workspace/skills/minecraft-mod-playtest/SKILL.md) for mining, controls, and abilities. Use [minecraft-scenario-authoring](https://github.com/jeremyepling/minecraft-workspace/blob/main/workspace/skills/minecraft-scenario-authoring/SKILL.md) when a regression needs a repeatable player-action check.
- Use [minecraft-mod-compatibility](https://github.com/jeremyepling/minecraft-workspace/blob/main/workspace/skills/minecraft-mod-compatibility/SKILL.md) for cross-mod interactions. Use [minecraft-version-parity](https://github.com/jeremyepling/minecraft-workspace/blob/main/workspace/skills/minecraft-version-parity/SKILL.md) for behavior across Stonecutter targets and loaders.

## Engineering context

[Architecture](ARCHITECTURE.md) · [Integrations](INTEGRATIONS.md) · [Testing](docs/testing.md) · [Ecosystem](https://github.com/jeremyepling/minecraft-workspace/blob/main/workspace/ARCHITECTURE.md)
