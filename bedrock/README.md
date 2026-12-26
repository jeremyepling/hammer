# Hammer for Bedrock · 3×3 prototype

From the Hammer checkout, run `./gradlew -p bedrock addon` with Java 25.
Open `bedrock/build/Hammer.mcaddon` in Minecraft for Windows. Activate
**Hammer 3x3 Prototype** under Behavior Packs in a fresh Creative world
with cheats enabled. The behavior pack depends on the included resource pack.

1. Run `/give @s hammer:hammer`.
2. Make a wall of ordinary stone and break the center block with the hammer.
   The eight surrounding stone blocks should disappear in the same plane.
3. Try the floor and ceiling. Sneak to break just the center. Replace one
   neighbor with another material to check that it stays in place.

The Java mod and Bedrock pack both use `FlatMining.java`. TeaVM compiles
the shared loop and a small callback bridge into `scripts/geometry.js`.
Bedrock estimates the hit face from the player's view ray after the break.
The extra blocks are cleared directly in Creative. Survival drops, upgrades,
the mode wheel and previews are outside this experiment.
