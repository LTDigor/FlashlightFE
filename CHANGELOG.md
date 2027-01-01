# Changelog

## 1.1.0

- Round, smooth first-person beam without a shader pack when Sodium and LambDynamicLights are installed. Mobs, dropped items, block entities and particles in the beam are lit with it.
- A held flashlight, in either hand, now toggles on right-click only when the click has nothing else to do. Chests, barrels, doors, levers, crafting tables and villagers come first; holding the button switches only once.
- A right-hand flashlight no longer stops chests from opening, and the left hand does nothing on the press that switched it.
- The offhand flashlight also works with a tool in the main hand, while placing, stripping, eating and shields keep the click.
- An unsupported Sodium version keeps the regular beam and logs one warning.

## 1.0.0

First release of Flux Flashlight for Minecraft 1.21.1 / NeoForge.

- Rechargeable handheld flashlight and headlamp, both powered by FE.
- Headlamp worn in an existing Curios `head` slot, or in the vanilla helmet slot without one.
- Directional beam with configurable range, angle, brightness and edge softness.
- Works without other mods through temporary server light; uses LambDynamicLights when every client in the dimension has it.
- Smooth per-pixel spotlight with LambDynamicLights 4.8.11, Iris 1.8.14-beta.1 and Complementary Reimagined r5.9.3.
- An Iris version without the internals the spotlight needs keeps the regular beam instead of crashing the game.
- Original models with a moving button, charge bar and tooltips. English, Russian and Simplified Chinese.
- Multiplayer: beams from several players combine, and FE use is decided by the server.
- Temporary light does not stop fire, nether portals or tree growth, never blocks pistons, keeps water intact and is removed before the world is saved on shutdown.

Uses the new mod ID `fluxflashlight`. Items, settings and key bindings from earlier test builds under other IDs are not carried over.
