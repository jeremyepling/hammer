# Hammer integrations

The optional FloraFauna debug overlay reads a client callback. Fabric publishes `hammer:tool_diagnostics` through ObjectShare. NeoForge sends `hammer_tool_diagnostics` to `florafauna` via IMC. The callback is a `BiConsumer<ItemStack, List<String>>`. It appends stage-appropriate lines for the current stack. Keep the sender, receiver and companions fixture in sync. No listener is required.

Block & Brush also binds C. Only a held Hammer owns its gesture. Verify the shared-wheels scenario whenever changing input handling or menu confirmation. Other tools can change the world independently. Hammer never writes Block & Brush history.

## Related projects

[Block & Brush](https://github.com/jeremyepling/block-and-brush) · [Frenchies](https://github.com/jeremyepling/frenchies) · [FloraFauna](https://github.com/jeremyepling/florafauna) · [Minecraft Toolkit](https://github.com/jeremyepling/minecraft-toolkit)

[Workspace architecture](https://github.com/jeremyepling/minecraft-workspace/blob/main/workspace/ARCHITECTURE.md) · [Local design](ARCHITECTURE.md) · [Verification](docs/testing.md)
