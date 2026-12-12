# Hammer

**Mine a staircase across a cave, light the tunnel behind you, then throw your Hammer at an exposed vein to bring the ore back.** Start with one unbreakable Forged Hammer and upgrade it twice at a smithing table. Each Hammer remembers its own mining shape, favorites, ability and settings.

**Minecraft Java 1.21.1, 26.1.2, 26.3 and 26.4 · Fabric and NeoForge**

Install the Hammer jar for your Minecraft version and loader on both the client and server. Fabric also requires Fabric API. If you're on 26.1 or 26.1.1, update to 26.1.2 first. Back up older worlds before upgrading from a build that predates the `hammer` namespace.

[Crafting](#survival-progression) · [Controls](#hammer-controls) · [Mining shapes](#mining-shapes) · [Abilities and charge](#abilities-and-charge) · [Commands](#commands) · [Build and test](#build-and-test)

## Your first tunnel

1. Craft the [Forged Hammer](#survival-progression) with four iron ingots, a diamond and two sticks. It starts in **Single Block** mode with **Fortune III** and **Efficiency**.
2. Hold **C**. Click **Walkable** on the left wheel, then click the center of the right wheel to open **Settings**. Turn on **Auto torches** and release **C**.
3. Carry regular torches. Aim at the bottom block of a wall. Violet lines preview the cut, and orange faces warn where it would expose lava.
4. Mine the block to cut a passage one block wide, three high and five deep. The Hammer can place a torch on the right wall if the passage is dark enough.
5. Double-tap **C** to return to **Single Block** for precision work.

## Survival progression

Use a crafting table for the Hammer and both cores. Each row below runs from left to right. A centered ingredient occupies the middle slot with both sides empty.

| Craft | Top row | Middle row | Bottom row |
|---|---|---|---|
| Forged Hammer | Iron ingot · Diamond · Iron ingot | Iron ingot · Stick · Iron ingot | Centered stick |
| Resonance Core | Centered amethyst shard | Redstone dust · Diamond · Redstone dust | Centered Nether quartz |
| Tempest Core | Centered blaze rod | Eye of Ender · Netherite ingot · Eye of Ender | Centered blaze rod |

At a **smithing table**, leave the template slot empty. Place the Hammer in the middle and the next core on the right. Upgrades keep the name, enchantments, settings and favorites.

| Stage | How to get it | What it unlocks |
|---|---|---|
| Forged | Craft the Hammer | Single Block, 3×3, Walkable, Bore, Stairs Up and Down, Strip, Path, Till, quick throws, previews and auto torches |
| Resonant | Forged + Resonance Core | 5×5, 7×7, Large, Vein, Seismic Scan and charged ore strikes. Starts at 64/64 charge. |
| Tempest | Resonant + Tempest Core | Lightning, Surface Teleport, Kinetic Ground Slam and Instabreak. Keeps your remaining charge and raises capacity to 96. |

Hover over a locked wedge to see the required core. All three stages share the Hammer model. Check the item name or wheel header to see your stage.

## Hammer controls

| Default input | What happens |
|---|---|
| Tap **C** | Cycle through unlocked shapes, or just your favorites when any are starred. |
| Double-tap **C** within 250 ms | Switch to Single Block without clearing favorites. |
| Hold **C** for 300 ms | Open both wheels. Keep holding while you choose. |
| Click a wedge | Apply the choice immediately. Pick a mining shape on the left and an ability on the right, in either order. |
| Right-click a shape or press **F** over it | Add or remove a favorite. Remove the last star to cycle through every unlocked shape again. |
| Release **C** or press **Esc** | Close the wheels. Hovering alone leaves your choices unchanged. |
| **Use** (right-click) | Activate the selected ability while grounded. In the air, a Tempest Hammer attempts a Ground Slam. |
| **Use Hammer** (unassigned) | Optional second binding for the same action. |

For keyboard navigation, use **Tab** to reach a wheel, the arrow keys to move between wedges and **Enter** to select. Click the center of the right wheel to switch between **Abilities** and **Settings**.

### Tool Config

| Setting | Default | Other choices |
|---|---|---|
| Enchantment | Fortune III | Silk Touch |
| Mining Speed | Efficiency | Standard or Instabreak (Tempest) |
| Vein matching | Same ore | Exact block |
| Auto torches | Off | On |

Standard uses the original mining speed. Efficiency sets it to 35 and Instabreak to 100. Harder blocks can still take time to break. You can switch between Fortune III and Silk Touch at any stage.

## Mining shapes

| Wheel choice | Where to aim | Result |
|---|---|---|
| Single | Any block | Break just that block. |
| 3×3, 5×5 or 7×7 | Center of the area | Cut a flat square parallel to the face you hit. |
| Walkable | Bottom of a wall | Cut 1 wide × 3 high × 5 deep. |
| Large | Center of a wall | Cut 3 wide × 3 high × 5 deep. |
| Bore | Start of the bore | Cut 1 wide × 1 high × 7 deep. |
| Stairs Up | Wall face | Ascend five steps. The first tread starts one block below the hit. |
| Stairs Down | Wall face or floor | Descend five steps. A wall hit starts two blocks below the hit. A floor hit follows your heading. |
| Vein | One matching block | Follow connected blocks through faces, edges and corners, up to 64 blocks including the first. |

**Vein matching.** With **Same ore**, an iron vein can cross from stone into deepslate without taking adjacent copper. Choose **Exact block** to stop at the boundary between the two iron variants. The same setting applies to charged ore strikes.

### Multi-block mining

- **Violet outlines** show the extra blocks in the cut. Cracks update as you mine, including when a neighbor changes mid-swing.
- **Teal outlines** show where cobblestone stair treads will go, even through rock and across air gaps.
- **Orange outlines** mark faces that touch flowing or source lava. Switch to Single Block to check just the targeted block.

The face you first strike sets the cut direction. Walkable, Large and Bore can also cut vertically into a floor or ceiling. Stairs Up on a floor and either stair mode on a ceiling break just the targeted block.

Stair cuts clear five blocks vertically in each column before placing the tread. Air gaps count toward the five-step length, so the Hammer can bridge a gap without extending the cut. A denied center break leaves neighboring blocks alone. Each extra block gets its own break check. Changing tools interrupts the remaining cut and stair placement.

### Tunnel lighting

**Auto torches** can place one regular torch per cut in a horizontal Walkable or Large Tunnel, or on either staircase. The Hammer waits for light levels to settle, then looks for a suitable wall on the right at light level 7 or below. It checks your offhand first, then your inventory. Survival consumes a torch on successful placement. Creative requires a torch and keeps it.

## Abilities and charge

A Resonant or Tempest Hammer recovers **one charge per second** while held in either hand. The purple inventory bar shows the remaining charge, even when full. Hover over the Hammer for the exact amount.

| Action | Charge cost | Cooldown |
|---|---|---|
| Mining, Strip, Path, Till and quick throws | Free | None |
| Seismic Scan | 16 per scan, even if empty | 8 seconds |
| Charged ore strike | 1 per ore block successfully mined | Wait for the Hammer to return |
| Kinetic Ground Slam | 12 on activation | 5 seconds |
| Lightning and Surface Teleport | Free | None |

### Auto, Strip, Path and Till

**Auto** tries to strip wood, flatten a path or till soil using your current mining pattern. If no block changes, the default fallback is Throw. Usable blocks such as chests still get their normal interaction before that fallback.

Select **Strip**, **Path** or **Till** to restrict the action to one job. For example, choose 3×3 and Till, then right-click the center of a patch of dirt to prepare a field. Each position respects Adventure placement rules and block-use protection. A protected neighbor stays intact while the rest of the pattern can proceed.

### Seismic Scan

Select **Seismic Scan**, stand on the ground and right-click. A violet pulse searches loaded terrain within 24 blocks. Only you see the markers for up to 24 nearby deposits. They fade after five seconds. Each marker indicates the approximate center of a deposit, so dig toward it to expose a block before throwing.

### Charged Hammer Throw

Select **Throw** and aim at exposed ore. Tap **Use** for a normal throw, or hold until **Ore strike ready** appears after 20 server ticks, then release. The Forged Hammer always throws normally. Switching away during the windup cancels it.

A charged hit mines connected ore using the thrown Hammer’s Fortune III or Silk Touch, vein matching, block limit and available charge. Misses, non-ore hits and denied breaks cost nothing. A normal throw starts returning after 32 blocks if it hasn't hit anything sooner.

The returning Hammer brings the drops to your inventory. Excess items land at your feet, and mining experience stays at the impact site. If a drop is blocked after the Hammer returns, the remaining loot can retry after a save and reload without returning a second Hammer.

### Lightning and Surface Teleport

With a Tempest Hammer, select **Lightning** to call down a bolt at the targeted block. Using it in open air aims along your view up to ten blocks away.

**Surface Teleport** looks straight up for the first safe landing with two air blocks above it. In a cave system, that may be another cavern. If there's no safe landing, you stay where you are.

### Kinetic Ground Slam

Jump or fall with a Tempest Hammer and press **Use** in the air. Keep the same Hammer equipped until landing. The shockwave pushes nearby hostiles away and deals up to 4 HP of damage within 4.5 blocks. It spares terrain, friendly mobs and other players.

A slam cushions two blocks of fall distance. Long drops can still hurt. Swimming, climbing, flying, gliding, riding and spectating prevent activation. An airborne attempt consumes the click even when the slam is unavailable.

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
| `TOOL_CONFIG` | Enchantment, mining speed, vein matching and auto torches |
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

Stonecutter builds eight targets from this checkout, with 26.1.2 NeoForge as the editable default. Gameplay and UI live in `src/main`. Loader entrypoints, event adapters, and loader-specific resources live in `src/fabric` and `src/neoforge`. ModDevGradle builds the NeoForge targets and Loom builds the Fabric targets. Run the Gradle wrapper with Java 25. The 1.21.1 jars run on Java 21 and the 26.x jars run on Java 25. Stonecutter evaluates loader conditions such as `//? if neoforge {` and Minecraft version conditions such as `//? if <26.3 {` before Java compilation. For example, both loaders use the same mining-speed calculation, with a NeoForge break-speed event and a Fabric mixin calling it.

```sh
./gradlew :1.21.1-fabric:build :1.21.1-fabric:runGameTestServer
./gradlew :1.21.1-neoforge:build :1.21.1-neoforge:runGameTestServer
./gradlew :26.1.2-fabric:build :26.1.2-fabric:runGameTestServer
./gradlew :26.3-fabric:build :26.3-fabric:runGameTestServer
./gradlew :26.4-fabric:build :26.4-fabric:runGameTestServer
./gradlew :26.1.2-neoforge:build :26.1.2-neoforge:runGameTestServer
./gradlew :26.3-neoforge:build :26.3-neoforge:runGameTestServer
./gradlew :26.4-neoforge:build :26.4-neoforge:runGameTestServer
```

Use `gradlew.bat` on Windows. Each target writes `hammer-<minecraft>-<loader>-<mod-version>.jar` to `versions/<minecraft>-<loader>/build/libs/`. Set the Hammer version for all targets with `mod_version` in the root `gradle.properties`. To run a single server test, pass `-PgameTestFilter=hammer:hammer_tunnel_gaps` to the version's GameTest task.

Both loaders write a GameTest XML report to `versions/<target>/run/gameTestServer/gametest.xml`. Each CI target uploads that report, its server log, any crash report, and the JUnit XML available from the run in the `tests-<target>` artifact.

For client checks, run `./scripts/test_hammer.ps1 -Target 26.1.2 -SourceWorld <closed-save-directory>` in PowerShell 7. Add `-Loader fabric` to run against Fabric. Choose a save from the same Minecraft version. All four game versions and both loaders support the quarry and stair-outline scenarios. You can also select `-Scenario powers`, `radial`, `throw-input` or `progression`. Disposable saves, screenshots and logs are under `.tmp/world-playtests/`.

### Player action checks

Use the [client runner](#build-and-test) with the indicated `-Scenario`, target, loader and a closed save for that Minecraft version.

- **Choose both wheels in one hold** (`-Scenario radial`). With Seismic Scan unlocked, hold **C**, click Walkable Tunnel on the left, click Seismic Scan on the right, hover over Throw, then release. The wheels close and the held Hammer keeps Walkable and Scan on the server. The scripted client remaps **C** to **V** and also checks the reverse click order and a hover-only release.
- **Preview all nine blocks before a swing** (`-Scenario hammer`, GameTest `hammer:hammer_flat_3x3_all_faces`). Select 3×3 and aim at the center of a stone wall. The scripted client checks violet lines on the eight neighboring outlines and along the seams around the targeted block before mining. During a slow swing the fixture replaces one neighbor with bedrock and verifies the crack count drops from nine to eight, then to zero when interrupted. The headless test covers all six faces.
- **Match the descending stair preview across air** (`-Scenario stair-outline`). Start mining the wall face, then aim at the top of the same block during the swing. The client preview must retain the five original wall-facing tread positions across the gap. The server must place a north-facing cobblestone stair at each previewed position. To check the visible teal outline through rock, use `-Scenario hammer`. Its quarry also checks the five treads, cleared headroom and intact stone around the cut.
- **Cut across a two-column cave** (GameTest `hammer:hammer_tunnel_gaps`). Strike the wall in ascending and descending stair modes. The swing bridges the two empty columns, preserves bedrock in its path and ends at the fifth column. This headless case checks the resulting blocks. Use the client checks above for the preview.

- **Return a named Hammer** (`-Scenario throw-input`). Throw the Hammer, wait for the catch and verify the original item returns once. The server test `hammer:hammer_charged_survival_reload` also covers a partially full inventory. On NeoForge it rejects an overflow drop and reloads the projectile before retrying.
- **Respect protected blocks** (GameTest `hammer:hammer_block_action_dispatch`). Veto one neighbor, allow another and check both positions after Auto, Strip, Path and Till.

### Publishing

Set the registry project IDs in [`.github/mod-publishing.json`](.github/mod-publishing.json) after registering each project. Use separate Modrinth projects for testing and production. Add the release notes to [CHANGELOG.md](CHANGELOG.md) and follow the [shared publishing setup](https://github.com/jeremyepling/minecraft-workspace/blob/1b8576868ec11aedd06df143a5afbd9c98b3a7b1/ci/README.md).

## Agent skills for Hammer

Start with the [Hammer agent guide](AGENTS.md) in the active checkout for tool controls, loader boundaries, and test conventions. Install shared skills through the [Minecraft workspace setup](https://github.com/jeremyepling/minecraft-workspace/blob/main/README.md).

- Use [minecraft-model-iteration](https://github.com/jeremyepling/minecraft-workspace/blob/main/workspace/skills/minecraft-model-iteration/SKILL.md) for item models and textures and [minecraft-item-custody](https://github.com/jeremyepling/minecraft-workspace/blob/main/workspace/skills/minecraft-item-custody/SKILL.md) for thrown-Hammer recovery, mining drops, and item components.
- Use [minecraft-mod-playtest](https://github.com/jeremyepling/minecraft-workspace/blob/main/workspace/skills/minecraft-mod-playtest/SKILL.md) for mining, controls, and abilities. Use [minecraft-scenario-authoring](https://github.com/jeremyepling/minecraft-workspace/blob/main/workspace/skills/minecraft-scenario-authoring/SKILL.md) when a regression needs a repeatable player-action check.
- Use [minecraft-mod-compatibility](https://github.com/jeremyepling/minecraft-workspace/blob/main/workspace/skills/minecraft-mod-compatibility/SKILL.md) for cross-mod interactions. Use [minecraft-version-parity](https://github.com/jeremyepling/minecraft-workspace/blob/main/workspace/skills/minecraft-version-parity/SKILL.md) for behavior across Stonecutter targets and loaders.
