# Flux Flashlight

![Flux Flashlight icon](assets/icon.png)

Two rechargeable lights for **Minecraft 1.21.1 / NeoForge 21.1.249+ within 21.1**, by **LTDigor**. Install on both client and server. Curios 9.5.1+ within version 9 and JEI 19.18+ within version 19 are optional. GeckoLib is not required.

Version **1.0.0** is the first release under the `fluxflashlight` ID. Items, settings and key bindings from earlier builds under other IDs are not migrated.

## Items and recipes

- **Flashlight** (`fluxflashlight:flashlight`): use in either hand.
- **Headlamp** (`fluxflashlight:headlamp`): an independent lamp with its own battery. Right-click to equip an existing functional Curios `head` slot. Without Curios, or when no usable `head` slot exists, it uses vanilla's head slot instead of a helmet. Occupied Curios slots are not replaced. The mod never creates or resizes Curios slots.

Both recipes produce one discharged lamp. Charge with any compatible FE item charger, including Immersive Engineering's Charging Station. No empty headband, mounting or disassembly recipe exists.

| Flashlight | Headlamp |
| --- | --- |
| ` G ` | `SWS` |
| `IRI` | `IGI` |
| ` C ` | `CRC` |

G = glass, I = iron ingot, R = redstone, C = copper ingot, S = string, W = any wool. Neither lamp is an ingredient in the other's recipe.

## Controls and appearance

**Right mouse button** toggles the main-hand flashlight, once per press, whatever you are looking at: a chest or door in front of you does not open. For an offhand flashlight, the main-hand item, the block and the entity get the click first (chests, doors, levers, villagers work as usual, with or without an item in the main hand); if none of them does anything, the flashlight toggles, once per press. Rebind the handheld action to toggle offhand even with an occupied main hand. **I** toggles the equipped headlamp. Both bindings accept keyboard or mouse buttons; screens/chat ignore them and holding a key does not repeat.

One enabled, usable source emits per player: main hand, offhand, then headlamp. Unequipped lamps do not drain. Creative works with empty batteries without changing FE; survival requires power. Tooltips show charge/state, and a green bar shows partial charge.

The handheld has an octagonal graphite body, ribbed grip, recessed optic and moving orange button. The headlamp has a woven strap, side hinges, forehead optic and rear battery housing. Only enabled lenses are full-bright. Models work in both vanilla equipment and Curios; the latter can coexist with a helmet.

## Lighting and configuration

Server settings live in `config/fluxflashlight-server.toml`. A world's `serverconfig/fluxflashlight-server.toml` overrides that default. Values synchronize to clients and apply after restarting the world/server.

| Setting | Default | Range / meaning |
| --- | ---: | --- |
| `energyCapacity` | 10000 | Maximum stored FE |
| `energyPerTick` | 0.025 | FE per emitting tick; 0 disables consumption |
| `worksUnderwater` | true | Allow submerged emitters |
| `beamRange` | 12.0 | 1–32 blocks |
| `coneAngleDegrees` | 50.0 | 1–90 degrees, full cone angle |
| `beamBrightness` | 15 | 1–15, maximum light level |
| `beamSoftness` | 0.35 | 0–1, radial fraction occupied by the fading edge |
| `haloBrightness` | 0.0 | 0–1, weak wide light around the beam (no shader pack) |
| `haloAngleDegrees` | 120.0 | 1–160 degrees, full angle of that wide light |
| `nearGlow` | 0.0 | 0–1, faint light all around the player while the lamp is lit |
| `handLight` | 0 | 0–15, lowest light level of held items while the lamp is lit |

Default charge lasts about 5 hours 33 minutes at 20 TPS. The beam follows the view direction and clips at obstacles. Near walls, emitter placement falls back safely.

Without LambDynamicLights, temporary server light blocks illuminate the world. Their circular placement and intensity follow the cone, but Minecraft block light remains discrete and spreads beyond its sources. Source and flowing water are preserved; overlapping beams combine by maximum brightness and clear when no longer needed. Carriers removed by other means are restored within a few ticks, never block pistons, and are cleaned up before the world is saved on shutdown.

With **LambDynamicLights 4.8.11 + Iris 1.8.14-beta.1 + Complementary Reimagined r5.9.3**, the local first-person flashlight uses a per-pixel surface spotlight. A perpendicular wall receives a smooth circle; tilted surfaces receive the corresponding ellipse. The beam follows the camera up and down, and its diameter on a surface grows with distance. Existing range, cone angle, brightness and softness settings control this light. Both hands and the headlamp use the same source priority and battery rules.

The optional adapter augments the loaded Complementary programs in memory; it does not modify the shader-pack ZIP. It activates only after the supported programs and uniforms are ready, replacing the local player's LDL cone while preserving other LDL sources. The supported pack is named `ComplementaryReimagined_r5.9.3.zip` (or the equivalent unpacked directory). Unsupported lighting structures retain LDL lighting and report an incompatibility. Other shader packs and versions are not covered by this adapter.

**Without a shader pack**, Sodium (tested with 0.8.13) plus LambDynamicLights draws the same round spot: the cone is added to Sodium's terrain shader, and entities, dropped items, block entities and particles take their light level from it. An entity is lit as a whole when the circle touches it. Parts drawn through Flywheel instancing and the first-person hand are not covered. An unrecognised Sodium shader or class layout keeps the regular beam and logs one warning.

Otherwise LDL supplies the existing block-grid approximation. Third-person views and other players also retain that path. There is no glowing volumetric fog effect. The server stops its temporary lights only after all clients in the dimension acknowledge readiness. Mixed clients, disabled LDL, and incompatible APIs keep server fallback; the shader spotlight stays inactive in those sessions.

## Build and test

Smooth beam without shaders: `./gradlew test -PsodiumJar=<sodium jar>` checks the real shader sources, and `python3 scripts/test_smooth_beam.py --minecraft-dir <existing-instance/minecraft>` runs one client pass (circle, tunnel, mobs, water, machines, right click, FPS, shader pack) in `run-smooth-smoke/`. The instance is only read and must already hold the Sodium, Iris, Veil and LambDynamicLights jars, `config/iris.properties`, `config/lambdynlights.toml` and the Complementary r5.9.3 pack; the analysis needs the packages from `scripts/requirements-test.txt`.

Use Java 21 and `./gradlew build smokeClasses runGameTestServer`. Install test-only Python dependencies with `python3 -m pip install -r scripts/requirements-test.txt`, then run offline checks with `python3 -m unittest discover -s scripts -p '*_test.py'`.

Real shader acceptance: `python3 scripts/test_shader_beam.py --minecraft-dir <existing-instance/minecraft>`. It copies cached LDL/Iris/Sodium JARs, Complementary r5.9.3 and its options into ignored `run-shader-smoke/`, explicitly enables shaders there, and creates a disposable world. The play instance is read-only. No mods or shader packs are downloaded. Add `--baseline` to exercise the previous LDL rendering with the adapter disabled, or `--cases wall-35-4.0,ceiling` for a focused run.

The fixture verifies an active Iris shader pipeline, captures off/on/level-15 reference frames, and checks circular contours at 25/50/75% intensity (maximum two-pixel radial error), alignment, brightness and distance scaling. It also exercises ceiling/floor aiming, both hands, headlamp, empty charge, shader reload/toggle, camera handoff, obstacles and a fresh-world transition. Square boundaries and isolated bright blocks fail the target shader mode. Results and screenshots remain under `run-shader-smoke/fixed/` or `baseline/`; `--analyze-only` repeats image analysis. A failed shader launch is a test failure, even if Gradle itself exits successfully.

The real client matrix uses `./gradlew runCompatibilityClient -PcompatCurios=absent|empty|head -PcompatLdl=false|true`. For LDL runs, also pass `-PbeamSmokeModDir=<directory-with-one-lambdynamiclights-jar>`. Run each value separately, or use `python3 scripts/test_compatibility.py --ldl-dir <directory>`.

`absent` removes Curios from the runtime classpath; `empty` loads Curios without slot fixtures; `head` adds an external test-only head-slot pack. Test classes/fixtures are never included in the production JAR. These clients create isolated disposable worlds, capture screenshots and record assertions under ignored `run-compat-*` directories.

Multiplayer: `python3 scripts/test_multiplayer.py`; add `--ldl-dir <directory>` to put real LDL on only the first client and verify mixed-client fallback. All test clients are muted.

CI runs checks and builds only. It does not upload artifacts or publish releases.

## License

MIT. Original industrial models/textures are generated by `scripts/generate_model_assets.py`; `--check` verifies reproducibility. Minecraft and third-party dependencies retain their respective licenses; see [NOTICE](NOTICE).
