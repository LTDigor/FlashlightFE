package com.ltdigor.fluxflashlight.lighting;

import net.minecraft.world.phys.Vec3;

/**
 * Offset of a lamp lens from the player's eye, in blocks. The server fallback, the optional
 * client cones and the underwater check all use it, so they always agree on where light starts.
 *
 * <p>The handheld lens sits ahead of the holding arm and below the eye. The headlamp lens sits
 * on the forehead and follows the head's pitch.
 */
public record EmitterTransform(double forward, double lateral, double vertical) {
    public static final EmitterTransform HANDHELD = new EmitterTransform(0.625, 0.3125, -0.375);
    public static final EmitterTransform HEADLAMP = new EmitterTransform(0.375, 0.0, 0.1875);

    public static EmitterTransform of(boolean headMounted) {
        return headMounted ? HEADLAMP : HANDHELD;
    }

    /**
     * Lateral uses the yaw-horizontal right vector: it never degenerates when the look
     * is vertical and matches the rendered arm side. Vertical is an offset along world up
     * for the hand (negative: the hand model sits below the eye at any pitch) and along
     * the local up vector for the headlamp (the forehead follows the head pitch).
     */
    public Vec3 origin(Vec3 eye, Vec3 look, double yawRadians, boolean rightSide, boolean headMounted) {
        Vec3 axis = look.lengthSqr() < 1.0E-12 ? new Vec3(0.0, 0.0, 1.0) : look.normalize();
        Vec3 right = new Vec3(-Math.cos(yawRadians), 0.0, -Math.sin(yawRadians));
        Vec3 verticalBasis = headMounted ? localUp(axis, right) : new Vec3(0.0, 1.0, 0.0);
        double side = headMounted ? 0.0 : (rightSide ? lateral : -lateral);
        return eye.add(axis.scale(forward)).add(right.scale(side)).add(verticalBasis.scale(vertical));
    }

    private static Vec3 localUp(Vec3 axis, Vec3 right) {
        Vec3 up = right.cross(axis);
        return up.lengthSqr() < 1.0E-8 ? new Vec3(0.0, 1.0, 0.0) : up.normalize();
    }
}
