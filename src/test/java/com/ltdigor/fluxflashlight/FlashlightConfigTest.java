package com.ltdigor.fluxflashlight;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FlashlightConfigTest {
    @Test void capacityIsReadableBeforeAServerConfigIsLoaded() {
        if (!FlashlightConfig.SPEC.isLoaded())
            assertThrows(IllegalStateException.class, FlashlightConfig.ENERGY_CAPACITY::get);
        assertEquals(10_000, FlashlightConfig.energyCapacity());
    }

    @Test void generatedConfigCommentsAreEnglish() {
        for (var path : java.util.List.of("energyCapacity", "energyPerTick", "worksUnderwater", "beamRange",
            "coneAngleDegrees", "beamBrightness", "beamSoftness",
            "haloBrightness", "haloAngleDegrees", "nearGlow", "handLight")) {
            String comment = FlashlightConfig.SPEC.getLevelComment(java.util.List.of(path));
            var value = (net.neoforged.neoforge.common.ModConfigSpec.ValueSpec) FlashlightConfig.SPEC.getSpec().get(path);
            assertNotNull(value.getComment(), path);
            assertTrue((value.getComment() + comment).codePoints().noneMatch(c -> Character.UnicodeScript.of(c)
                == Character.UnicodeScript.CYRILLIC), path);
        }
    }
}
