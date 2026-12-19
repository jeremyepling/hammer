# Hammer

**Carve a staircase into the ground. Spot lava before you swing. Throw your Hammer at a vein on the far wall and catch it on the way back, ore and all.**

One unbreakable multi-tool takes you from your first branch mine to a full underground base. Start with four iron ingots, a diamond and two sticks. Upgrade twice to unlock all **10 mining shapes**, **Seismic Scan** and **Surface Teleport**.

**Minecraft Java Edition** · 1.21.1, 26.1.2, 26.3, 26.4 and 26.4.1 · **Fabric & NeoForge**

[Craft your Hammer](#craft-your-hammer) · [Controls](#controls) · [Installation](#installation)

## Dig your first tunnel

Your **Forged Hammer** starts unbreakable and unenchanted, with normal drops and Standard speed.

1. Hold **C** and click **Walkable** on the left wheel. Click the center of the right wheel, turn on **Auto torches** and release **C**.
2. Aim at the bottom block of a wall. **Violet** outlines preview the cut. **Orange** marks faces touching lava.
3. Break the block to carve a passage three blocks high and five deep. In the dark, the Hammer can place a regular torch from your offhand or inventory on the right wall.

On the way home, keep those torches on your left.

## Pick a shape for the job

| Job | Mining shape |
|---|---|
| Staircases | Choose **Stairs Up** or **Stairs Down** to cut five steps, clear headroom and lay cobblestone stairs across gaps. Teal outlines show where each step will go. |
| Tunnels | **Walkable** cuts a 1×3×5 passage. **Large** opens it up to 3×3×5. Use **Bore** to scout seven blocks ahead with a 1×1 shaft. |
| Excavation | Aim at the center of a wall, floor or ceiling to clear a **3×3**, **5×5** or **7×7** square. Use **Single Block** to tidy the edges. |
| Ore mining | **Vein** follows up to 64 connected blocks, even around corners. **Same ore** follows iron into deepslate. **Exact block** stops at the change. |

**Back at the base?** Pair **3×3** with **Till** and right-click to prepare a field. Use the same shape to **Strip** logs or turn grass into a **Path**. **Auto** picks the tool action for you and falls back to a throw when there's nothing to use or change.

## One Hammer, two kinds of loot

Want extra diamonds today and intact ore blocks for a build tomorrow? Enchant your Hammer at an **enchanting table** or use **enchanted books at an anvil**. Add the other drop enchantment with a book, then hold **C** and open **Settings** in the center of the right wheel.

- **Enchantment** cycles through Normal, your earned **Fortune I–III** and **Silk Touch**. Only one drop effect applies at a time, including on charged throws.
- **Mining Speed** switches between Standard and your earned **Efficiency I–V**. A **Tempest Hammer with Efficiency V** also unlocks **Instabreak**.

The wheel skips effects you haven't earned. Switching an effect off keeps it for later. A grindstone removes even the enchantments you've switched off. The Hammer never wears out, so it doesn't accept Mending or Unbreaking.

## Find ore and bring it home

Upgrade to a **Resonant Hammer** to unlock **5×5**, **7×7**, **Large**, **Vein** and charged ore strikes. Pair a strike with **Seismic Scan** to reach ore high in a cave wall.

1. **Find a deposit.** Select **Seismic Scan** on the right wheel and right-click while standing on the ground. The scan marks up to 24 deposits within 24 blocks. Only you see the markers, and they fade after five seconds.
2. **Expose one block.** Dig toward a marker. If you’ve earned **Silk Touch**, select it to bring the ore blocks home.
3. **Bring back the vein.** Select **Throw**, aim at the exposed ore and hold right-click until **Ore strike ready** appears. Release to mine connected ore from a distance. The Hammer returns the drops to your inventory. Overflow lands at your feet and XP stays at the vein.

Tap right-click for a free quick throw at any tier. A charged strike costs **1 charge per ore block mined**. Misses are free. Each scan costs **16 charge**, even if it finds nothing, and takes eight seconds to cool down.

## Unleash the Tempest

The **Tempest Hammer** adds three abilities. Pair it with **Efficiency V** for the fastest mining setting, **Instabreak**. Hard blocks can still take a few swings.

- **Lightning** calls down a bolt where you aim.
- **Kinetic Ground Slam** sends nearby hostile mobs flying without damaging your build. Right-click in midair and keep the Hammer equipped until you land. It costs 12 charge, has a five-second cooldown and cushions only two blocks of fall distance.
- **Surface Teleport** takes you to the first safe spot directly overhead. That might be another cavern. If there's no room to land, you stay put.

## Craft your Hammer

Use a crafting table for all three recipes. A single ingredient in a row goes in the center slot.

| Recipe | Top row | Middle row | Bottom row |
|---|---|---|---|
| **Forged Hammer** | Iron ingot · Diamond · Iron ingot | Iron ingot · Stick · Iron ingot | Stick |
| **Resonance Core** | Amethyst shard | Redstone dust · Diamond · Redstone dust | Nether quartz |
| **Tempest Core** | Blaze rod | Eye of Ender · Netherite ingot · Eye of Ender | Blaze rod |

At a **smithing table**, leave the template slot empty. Put your Hammer in the middle and the core on the right. Your Hammer keeps its name, enchantments, favorites and settings.

- **Forged + Resonance Core** gives you a Resonant Hammer with **64/64 charge**.
- **Resonant + Tempest Core** raises capacity to **96** and keeps your remaining charge.

Hold the Hammer in either hand to recover **one charge per second**. The purple bar shows your reserves. Mining, tool actions, Lightning and Surface Teleport are free.

Playing in Creative? Find all three Hammers under **Tools & Utilities**.

## Controls

| Default input | Action |
|---|---|
| Hold **C** for 300 ms | Click a shape on the left wheel and an ability on the right. Each click saves immediately. Release **C** to close. |
| Right-click a shape or press **F** over it | Star or unstar a favorite. Each Hammer remembers its own choices. |
| Tap **C** | Cycle through favorites, or all unlocked shapes if you haven't starred any. |
| Double-tap **C** within 250 ms | Return to **Single Block** without losing your favorites. |
| Click the center of the right wheel | Switch between abilities and settings for enchantments, speed, vein matching and auto torches. |
| Right-click while grounded | Use your selected ability. |

Prefer the keyboard? Use **Tab** to switch wheels, the **arrow keys** to move and **Enter** to choose. You can also bind **Use Hammer** in Minecraft's controls.

## Installation

Install the Hammer file matching your Minecraft version and loader on both the client and server. **Fabric** also needs **Fabric API**. **NeoForge** needs no additional mods.

Use Java 21 for Minecraft 1.21.1 and Java 25 for 26.1.2, 26.3, 26.4 and 26.4.1. If you're on 26.1 or 26.1.1, update to 26.1.2 first. Back up older worlds before upgrading from a version that predates the `hammer` namespace.

[Changelog](CHANGELOG.md) · [Developer guide](DEVELOPMENT.md)

## Engineering context

[Architecture](ARCHITECTURE.md) · [Integrations](INTEGRATIONS.md) · [Testing](docs/testing.md) · [Ecosystem](https://github.com/jeremyepling/minecraft-workspace/blob/main/workspace/ARCHITECTURE.md)
