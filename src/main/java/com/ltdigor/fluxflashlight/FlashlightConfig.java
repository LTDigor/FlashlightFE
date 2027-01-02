package com.ltdigor.fluxflashlight;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Server settings are synchronized by NeoForge and take effect on world restart. */
public final class FlashlightConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.IntValue ENERGY_CAPACITY;
    public static final ModConfigSpec.DoubleValue ENERGY_PER_TICK;
    public static final ModConfigSpec.BooleanValue WORKS_UNDERWATER;
    public static final ModConfigSpec.DoubleValue BEAM_RANGE;
    public static final ModConfigSpec.DoubleValue CONE_ANGLE_DEGREES;
    public static final ModConfigSpec.IntValue BEAM_BRIGHTNESS;
    public static final ModConfigSpec.DoubleValue BEAM_SOFTNESS;
    public static final ModConfigSpec.DoubleValue HALO_BRIGHTNESS;
    public static final ModConfigSpec.DoubleValue HALO_ANGLE_DEGREES;
    public static final ModConfigSpec.DoubleValue NEAR_GLOW;
    public static final ModConfigSpec.IntValue HAND_LIGHT;
    static {
        var b = new ModConfigSpec.Builder();
        b.comment("Flux Flashlight settings. Changes apply after restarting the world or server.");
        ENERGY_CAPACITY = b.comment("Battery capacity in FE.")
            .worldRestart().defineInRange("energyCapacity", 10_000, 1, Integer.MAX_VALUE);
        ENERGY_PER_TICK = b.comment("FE used per game tick while a lamp is lit. Fractions are allowed; 0 disables consumption.",
            "At 20 TPS the default 0.025 FE/tick is 0.5 FE/s: 10,000 FE last about 5 hours 33 minutes.")
            .worldRestart().defineInRange("energyPerTick", 0.025, 0.0, (double) Integer.MAX_VALUE);
        WORKS_UNDERWATER = b.comment("Whether a submerged lamp works. If false, it gives no light and uses no energy.")
            .worldRestart().define("worksUnderwater", true);
        BEAM_RANGE = b.comment("Beam length in blocks. Minecraft block light also spreads a little beyond it.")
            .worldRestart().defineInRange("beamRange", 12.0, 1.0, 32.0);
        CONE_ANGLE_DEGREES = b.comment("Full cone angle in degrees. Smaller values make a narrower beam.")
            .worldRestart().defineInRange("coneAngleDegrees", 50.0, 1.0, 90.0);
        BEAM_BRIGHTNESS = b.comment("Maximum beam light level.")
            .worldRestart().defineInRange("beamBrightness", 15, 1, 15);
        BEAM_SOFTNESS = b.comment("Edge softness: 0 is a sharp circle, 1 fades from the centre.")
            .worldRestart().defineInRange("beamSoftness", 0.35, 0.0, 1.0);
        HALO_BRIGHTNESS = b.comment("Weak wide light around the beam, without a shader pack. 0 disables it.")
            .worldRestart().defineInRange("haloBrightness", 0.0, 0.0, 1.0);
        HALO_ANGLE_DEGREES = b.comment("Full angle of that wide light in degrees.")
            .worldRestart().defineInRange("haloAngleDegrees", 120.0, 1.0, 160.0);
        NEAR_GLOW = b.comment("Faint light all around the player while the lamp is lit. 0 disables it.")
            .worldRestart().defineInRange("nearGlow", 0.0, 0.0, 1.0);
        HAND_LIGHT = b.comment("Lowest light level of the items in your hands while the lamp is lit.")
            .worldRestart().defineInRange("handLight", 0, 0, 15);
        SPEC = b.build();
    }
    private FlashlightConfig() {}

    /** Items can be drawn or inspected before a server config exists, for example outside a world. */
    public static int energyCapacity() {
        return SPEC.isLoaded() ? ENERGY_CAPACITY.get() : ENERGY_CAPACITY.getDefault();
    }
}
