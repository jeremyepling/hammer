# Hammer development

Use a fresh matching Field Day save for save-based playtests. See [testing instructions](docs/testing.md) for `scripts/test_hammer.ps1` and rebuild missing baselines with the workspace recipe. Keep generated saves out of Git.

Start integration on **1.21.1 NeoForge**. Every feature, control, UI change and fix must reach every supported version and both loaders in this checkout. Keep one shared implementation and regression case. Limit version-specific adapters to API, resource format and provider differences. After focused checks, run `./Invoke-MinecraftParity.ps1 -Checkout <this-checkout>` from the Minecraft workspace to test, assemble and compile scripted fixtures for every declared target. Verify affected gameplay paths on the applicable targets. Report build, server and client coverage separately.

CI runs in the background. Never wait for CI or the automatic patch workflow to merge, package or finish a task. Follow the workspace publishing rules after focused local checks. Report CI failures with the affected commit and run link, then defer repairs until requested.

When this checkout is part of Jeremy's local Minecraft workspace, also read `C:\code\minecraft\AGENTS.md` for shared worktree, testing and publishing rules.

Run the checked-in Gradle wrapper with Java 25. The 1.21.1 targets use a Java 21 toolchain. Stonecutter builds 1.21.1, 26.1.2, 26.3, 26.4.1 from one checkout with 26.1.2 NeoForge as the VCS version. The target directories under `versions/` pin Minecraft and loader dependencies. Use `src/main` for shared logic and `src/fabric` or `src/neoforge` for loader adapters. Keep gameplay, recipes, progression, controls and player interfaces shared across all targets. Use Stonecutter version conditions for Minecraft API changes and loader conditions for small loader-specific hooks. Use `hammer` for Hammer registry and resource IDs. NeoForge requires only Minecraft and NeoForge. Fabric requires Minecraft, Fabric Loader, and Fabric API.

Test the behavior affected by each edit. JUnit, headless GameTests and the scripted quarry or action-wheel client can overlap independent work in other worktrees. The scripted client sends input inside Minecraft. Reserve the desktop only for steps that use real input or focus.

For wheel input or stair mining across gaps, use the matching [player action check](DEVELOPMENT.md#player-action-checks) and its selector.

- For shape cycling or configuration, use `./gradlew :1.21.1-neoforge:test --tests '*HammerConfigTest'` or the relevant JUnit class.
- For world behavior, run one GameTest or group, for example `./gradlew "-PgameTestFilter=hammer:hammer_tunnel_gaps" :1.21.1-neoforge:runGameTestServer`.
- For controls, rendering and save/reload, run `./scripts/test_hammer.ps1 -Target 1.21.1 -Loader neoforge -SourceWorld <closed-save-directory>` under PowerShell 7. After a headless test you can use its generated `versions/26.1.2-neoforge/run/gameTestServer/gametestserver/gametestworld`. The runner makes a disposable copy.
- For an explicitly requested wider pass, check the requested targets and report test names and counts.
- Keep worlds, screenshots, generated test output and local settings out of source control. Commit models, tags and other shipped resources under `src/main/resources`. The client quarry fixture and automation belong to `src/playtest`.

## Shared Minecraft Toolkit

Read the workspace minecraft-toolkit skill when changing shared code. Check module selection and revision in `gradle/toolkit/toolkit.properties`. Edit shared Java in `minecraft-toolkit` and use its `Sync-Toolkit.ps1` to refresh the checked-in snapshot. The build generates private classes per target. Run final tests and packaging without the local `toolkitDir` override. Players need no separate toolkit jar.

## Engineering context

[Architecture](ARCHITECTURE.md) · [Integrations](INTEGRATIONS.md) · [Testing](docs/testing.md) · [Ecosystem](https://github.com/jeremyepling/minecraft-workspace/blob/main/workspace/ARCHITECTURE.md)
For shared changes, check the workspace impact report and the participating repositories before editing. Verify standalone behavior as well as each affected contract.
