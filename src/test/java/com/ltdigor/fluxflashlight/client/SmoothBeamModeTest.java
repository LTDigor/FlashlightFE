package com.ltdigor.fluxflashlight.client;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SmoothBeamModeTest {
    @Test void needsEveryConditionAndNoShaderPack() {
        assertTrue(SmoothBeamMath.usable(true, true, true, false));
        assertFalse(SmoothBeamMath.usable(false, true, true, false), "terrain program not patched");
        assertFalse(SmoothBeamMath.usable(true, false, true, false), "server fallback or no LDL");
        assertFalse(SmoothBeamMath.usable(true, true, false, false), "third person or spectating");
        assertFalse(SmoothBeamMath.usable(true, true, true, true), "shader pack keeps the old path");
    }
}
