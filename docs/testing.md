# Verifying Hammer

Run `./scripts/test_hammer.ps1 -Scenario hammer -Target 1.21.1 -Loader neoforge` through the scripted client guard to use a fresh Field Day save. Pass a matching archive or a closed save directory with `-SourceWorld`. With `-WorkshopJar` the recipe must include Block & Brush. With arbitrary `-ExtraModJar` use an explicit closed save directory. Add `-PrepareOnly` to verify save preparation without launching Minecraft. [Build missing Field Day baselines with the workspace recipe.](https://github.com/jeremyepling/minecraft-workspace/blob/main/workspace/docs/test-worlds.md)

For wheel artwork, run `scripts/test_hammer.ps1 -Scenario radial -Target 26.1.2 -Loader neoforge -SourceWorld <closed-save>` with the scripted client guard. Repeat on Fabric. Compare the 1280×720 labeled wheels and Settings with the 960×540 compact view and the 680×480 narrow view. Check that favorites, locks and labels clear the rim. The narrow hub can show the gear alone. Clicking a wedge near its edge should still select it.

Keep each `WheelIcon` as a 16×16 transparent PNG under `assets/hammer/textures/gui/wheel`. `WheelContent` scales the artwork and labels independently of the shared hit geometry. `WheelIconTest` checks distinct sprites and neutral wedge colors.

Start with 1.21.1 NeoForge. Run Gradle on JDK 25 with the Java 21 game toolchain. In the Minecraft workspace, run `./Invoke-MinecraftParity.ps1 -Checkout <feature-checkout>` to test, assemble and compile scripted fixtures on every supported version and loader. Use Invoke-MinecraftCheck with Build for Gradle checks, Headless for server tests and ScriptedClient for the in-game fixtures. Use a private game directory and check the input guard.

Check HammerDiagnosticsTest, then the FloraFauna companions fixture on both loaders. For shared controls run `./scripts/test_hammer.ps1 -Scenario shared-wheels -SourceWorld <closed-save> -WorkshopJar <matching-jar>` through the scripted launcher. Verify Hammer selection before switching the same slot to a Mallet.

For [all four mods in Workbench](https://github.com/jeremyepling/florafauna/blob/main/docs/testing.md#all-four-mods-in-workbench), run FloraFauna's `scripts/test_integrations.ps1` with all four checkout paths. It already holds the required locks. The `shared-wheels` case checks that replacing the Hammer closes its wheel, the old hold leaves the Mallet in Outline mode and a fresh press and click select Roof. The server also checks the parked Hammer and its charge.

[Integration contracts](../INTEGRATIONS.md) · [Workspace verification](https://github.com/jeremyepling/minecraft-workspace/blob/main/workspace/docs/testing.md)

## Main builds

The [shared patch action](https://github.com/jeremyepling/minecraft-workspace/blob/main/workspace/docs/release-management.md) advances `mod_version` once per push that changes packaged content. Use the workspace playtest build to advance the patch locally and verify the installed jar. Keep CI in the background. An explicit version increase in the same push takes precedence.
