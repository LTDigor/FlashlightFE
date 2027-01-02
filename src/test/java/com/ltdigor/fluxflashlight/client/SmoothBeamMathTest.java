package com.ltdigor.fluxflashlight.client;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SmoothBeamMathTest {
    private static final Vec3 NORTH = new Vec3(0, 0, -1);
    private static final ShaderBeamState BEAM =
        new ShaderBeamState(true, new Vec3(10, 64, 10), NORTH, 12, Math.toRadians(15), 15, .35);

    private static double at(double right, double up, double forward) {
        return SmoothBeamMath.intensity(BEAM, new Vec3(10 + right, 64 + up, 10 - forward));
    }

    @Test void spotIsRoundAndBoundedByAngleAndRange() {
        assertEquals(1, at(0, 0, 4), 1e-9);
        double radius = 4 * Math.tan(Math.toRadians(15));
        for (int degrees = 0; degrees < 360; degrees += 30) {
            double c = Math.cos(Math.toRadians(degrees)), s = Math.sin(Math.toRadians(degrees));
            assertEquals(at(radius * .6, 0, 4), at(radius * .6 * c, radius * .6 * s, 4), 1e-9);
            assertTrue(at(radius * .9 * c, radius * .9 * s, 4) > 0);
            assertEquals(0, at(radius * 1.01 * c, radius * 1.01 * s, 4));
        }
        assertEquals(0, at(0, 0, 12));
        assertEquals(0, at(0, 0, -1));
        assertEquals(0, SmoothBeamMath.intensity(ShaderBeamState.OFF, Vec3.ZERO));
    }

    @Test void brightnessScalesTheSpot() {
        var half = new ShaderBeamState(true, Vec3.ZERO, NORTH, 12, Math.toRadians(15), 6, .35);
        assertEquals(6 / 15.0, SmoothBeamMath.intensity(half, new Vec3(0, 0, -4)), 1e-9);
    }

    @Test void aBodyReachingIntoTheSpotIsLitEvenWhenItsCentreIsOutside() {
        // A two-block mob whose upper body crosses the axis while its centre is below the cone.
        var mob = new AABB(9.7, 62.1, 5.7, 10.3, 64.05, 6.3);
        assertEquals(0, SmoothBeamMath.intensity(BEAM, mob.getCenter().add(0, -.4, 0)));
        assertTrue(SmoothBeamMath.level(BEAM, mob) >= 13);
        assertEquals(0, SmoothBeamMath.level(BEAM, mob.move(6, 0, 0)));
        assertEquals(0, SmoothBeamMath.level(ShaderBeamState.OFF, mob));
    }

    @Test void aBodyStraddlingTheEndOfTheRangeIsStillLit() {
        var box = new AABB(9.5, 63.5, 10 - 12.5, 10.5, 64.5, 10 - 11.0);
        assertTrue(SmoothBeamMath.level(BEAM, box) > 0);
    }

    @Test void haloAndNearGlowAreOffByDefaultAndFaintWhenSet() {
        var soft = new ShaderBeamState(true, Vec3.ZERO, NORTH, 12, Math.toRadians(15), 15, .35,
            .2, Math.toRadians(60), .08);
        var besideSpot = new Vec3(3, 0, -4);
        var behind = new Vec3(0, 0, 1);
        double ring = SmoothBeamMath.intensity(soft, besideSpot);
        assertTrue(ring > 0 && ring < .2, "halo " + ring);
        assertEquals(.08, SmoothBeamMath.intensity(soft, behind), 1e-9);
        assertEquals(0, SmoothBeamMath.intensity(soft, new Vec3(0, 0, 6)));
        assertEquals(1, SmoothBeamMath.intensity(soft, new Vec3(0, 0, -4)), 1e-9);
        assertEquals(0, at(4 * Math.tan(Math.toRadians(30)), 0, 4));
        assertEquals(0, at(0, 0, -1));
    }

    @Test void raisingPackedLightKeepsSkyAndNeverDims() {
        int packed = 4 << 4 | 11 << 20;
        assertEquals(13 << 4 | 11 << 20, SmoothBeamMath.raise(packed, 13));
        assertEquals(packed, SmoothBeamMath.raise(packed, 2));
        assertEquals(packed, SmoothBeamMath.raise(packed, 0));
    }
}
