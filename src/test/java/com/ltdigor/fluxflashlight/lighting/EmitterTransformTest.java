package com.ltdigor.fluxflashlight.lighting;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EmitterTransformTest {
    private static final Vec3 EYE = new Vec3(8.5, 64.4, 8.5);

    @Test void handsMirrorAcrossTheViewAtEveryPitch() {
        for (float yaw : new float[]{0, 90, -135}) {
            for (float pitch : new float[]{-90, -45, 0, 45, 90}) {
                Vec3 look = Vec3.directionFromRotation(pitch, yaw).normalize();
                Vec3 right = EmitterTransform.of(false).origin(EYE, look, Math.toRadians(yaw), true, false);
                Vec3 left = EmitterTransform.of(false).origin(EYE, look, Math.toRadians(yaw), false, false);
                Vec3 middle = right.add(left).scale(0.5).subtract(EYE);
                assertEquals(2 * EmitterTransform.HANDHELD.lateral(), right.distanceTo(left), 1e-6);
                assertEquals(0, middle.distanceTo(look.scale(EmitterTransform.HANDHELD.forward())
                    .add(0, EmitterTransform.HANDHELD.vertical(), 0)), 1e-4);
            }
        }
    }

    @Test void southFacingRightHandIsOnTheWestSide() {
        Vec3 right = EmitterTransform.of(false).origin(EYE, new Vec3(0, 0, 1), 0, true, false);
        assertTrue(right.x < EYE.x && right.z > EYE.z && right.y < EYE.y);
    }

    @Test void headlampFollowsHeadPitchInsteadOfWorldUp() {
        Vec3 level = EmitterTransform.of(true).origin(EYE, new Vec3(0, 0, 1), 0, true, true);
        assertTrue(level.y > EYE.y, "Forehead lens is above the eye when looking ahead");
        Vec3 down = EmitterTransform.of(true).origin(EYE, new Vec3(0, -1, 0), 0, true, true);
        assertEquals(EYE.y - EmitterTransform.HEADLAMP.forward(), down.y, 1e-6,
            "Looking down must lower the lens by the full forward offset");
        assertTrue(down.z > EYE.z, "The forehead tilts forward when looking down");
    }
}
