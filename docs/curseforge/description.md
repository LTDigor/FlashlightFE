**Summary (short field):** Rechargeable flashlight and headlamp powered by FE, with a configurable directional beam.

---

# Flux Flashlight

Two rechargeable lamps that light where you look: a handheld flashlight and a headlamp. Both run on Forge Energy (FE) and charge in any compatible FE item charger.

## Lamps

**Flashlight.** Use it in either hand. Its button moves when you press it.

**Headlamp.** Right-click to put it on. With Curios it uses an existing `head` slot, so you can keep your helmet. Without such a slot it goes in the vanilla helmet slot.

New lamps start empty. This mod adds no charger: **in survival you need another mod with an FE item charger.** By default, a full 10,000 FE charge lasts about 5.5 hours of light. In creative mode lamps work without charge.

## Recipes

| Flashlight | Headlamp |
| --- | --- |
| ` G ` | `SWS` |
| `IRI` | `IGI` |
| ` C ` | `CRC` |

G: glass. I: iron ingot. R: redstone. C: copper ingot. S: string. W: any wool.

## Controls

- **Right mouse button:** toggle the flashlight in your main hand, or in your offhand if the main hand is empty. In both cases the click goes to the lamp, not to the block or villager in front of you. With a tool or block in the main hand the click works as usual; if it does nothing, the offhand flashlight toggles.
- **I:** toggle the headlamp.

Both can be changed in Controls. One lamp shines at a time: main hand first, then offhand, then headlamp. Rebind the key if you prefer otherwise.

## Lighting

The mod needs no other mods for light. By default the server places temporary invisible light along the beam and removes it when the beam moves. This is normal Minecraft block light, so it is blocky and spreads a little. Lit cells still allow fire, nether portals and tree growth. A temporary light copied by `/clone` or a structure block stays until its chunk reloads.

If every player in the dimension has **LambDynamicLights**, clients draw the beam instead and the server places no light blocks.

With **Sodium and LambDynamicLights** and no shader pack, your own first-person beam is a smooth round spotlight.

With **LambDynamicLights 4.8.11, Iris 1.8.14-beta.1 and Complementary Reimagined r5.9.3**, your own first-person beam becomes a smooth round spotlight. Other shader packs and versions use the regular beam.

## Settings

`fluxflashlight-server.toml` sets battery capacity, energy use, underwater operation, and the beam's range, angle, brightness and softness. Restart the world or server to apply changes.

## Requirements

- Minecraft 1.21.1, NeoForge 21.1.249 or later in 21.1
- Install on both client and server
- A charger for FE items from another mod (survival)
- Optional: Curios 9.5.1+, JEI 19.18+, LambDynamicLights, Sodium

License: MIT.
