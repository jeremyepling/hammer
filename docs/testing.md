# Verifying Hammer

Use JDK 25 and the local wrapper. Run `./gradlew :26.1.2-neoforge:test :26.1.2-neoforge:assemble -PskipPlaytestSync` and repeat for Fabric. In the Minecraft workspace use Invoke-MinecraftCheck with Build for Gradle checks, Headless for server tests and ScriptedClient for the in-game fixtures. Use a private game directory and check the input guard.

Check HammerDiagnosticsTest, then the FloraFauna companions fixture on both loaders. For shared controls run `./scripts/test_hammer.ps1 -Scenario shared-wheels -SourceWorld <closed-save> -WorkshopJar <matching-jar>` through the scripted launcher. Verify Hammer selection before switching the same slot to a Mallet.

[Integration contracts](../INTEGRATIONS.md) · [Workspace verification](https://github.com/jeremyepling/minecraft-workspace/blob/main/workspace/docs/testing.md)
