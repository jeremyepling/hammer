# Hammer architecture

## From input to a mining action

The loader registers controls and translates key events. The shared input recognizer decides between tap, double tap and hold. HammerMenuScreen renders the choices using the radial geometry. Hammer owns the available actions, binding, hover state and confirmation. Changing the selected slot must never apply a gesture to a different tool.

HammerRegistry registers item components. HammerStage describes progression from Forged through Resonant to Tempest. MiningModeData and ToolConfig describe the effective selection for the current tool. Treat menu choices as requests. Enforce stage, enchantments and current item state at the point of use. Test an old or downgraded stack as well as a fresh one.

## World and item ownership

Mining and right-click actions use the world’s tool rules. Preserve drops, enchantments and permission checks. ThrownItemRecovery is the recovery boundary for a thrown stack. Track the original components and count across throw, pickup and recovery. Never turn a mining action into a Block & Brush material exchange.

The diagnostic callback reads the current stack on the client. It may append display lines but cannot change tool state or unlock abilities. Keep platform registration separate from the formatter and test the locked and unlocked cases.
