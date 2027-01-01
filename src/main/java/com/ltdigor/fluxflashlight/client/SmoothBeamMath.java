package com.ltdigor.fluxflashlight.client;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** CPU twin of terrain_beam.glsl, for the things the terrain shader does not draw. */
public final class SmoothBeamMath {
    private SmoothBeamMath() {}

    static boolean usable(boolean terrainPatched, boolean dynamicLights, boolean ownFirstPerson, boolean shaderPack) {
        return terrainPatched && dynamicLights && ownFirstPerson && !shaderPack;
    }

    /** 0..1 at a world position; 1 is light level 15. */
    static double intensity(ShaderBeamState beam, Vec3 position) {
        if (!beam.active() || beam.range() <= 0) return 0;
        Vec3 delta = position.subtract(beam.origin());
        double forward = delta.dot(beam.direction());
        if (forward <= 0 || forward >= beam.range()) return 0;
        double radial = delta.subtract(beam.direction().scale(forward)).length()
            / Math.max(forward * Math.tan(beam.halfAngle()), 1.0E-6);
        if (radial >= 1) return 0;
        double profile = 1;
        if (beam.softness() > 0) {
            profile = Math.pow(1 - radial * radial, 2 * beam.softness())
                * smoothstep((1 - radial) / beam.softness());
        }
        double endWidth = Math.min(beam.range(), Math.max(1, beam.range() * 0.2));
        return beam.brightness() / 15.0 * profile * smoothstep((beam.range() - forward) / endWidth);
    }

    /** Light level for a whole model: the part of its box that reaches furthest into the beam. */
    static int level(ShaderBeamState beam, AABB box) {
        if (!beam.active()) return 0;
        Vec3 center = box.getCenter();
        double along = Math.clamp(center.subtract(beam.origin()).dot(beam.direction()), 0, beam.range());
        Vec3 axis = beam.origin().add(beam.direction().scale(along));
        Vec3 nearest = new Vec3(Math.clamp(axis.x, box.minX, box.maxX),
            Math.clamp(axis.y, box.minY, box.maxY), Math.clamp(axis.z, box.minZ, box.maxZ));
        // A box across the end of the range has its nearest and centre points in the dark.
        double full = beam.range() - Math.min(beam.range(), Math.max(1, beam.range() * 0.2));
        Vec3 inner = beam.origin().add(beam.direction().scale(Math.min(along, full)));
        Vec3 front = new Vec3(Math.clamp(inner.x, box.minX, box.maxX),
            Math.clamp(inner.y, box.minY, box.maxY), Math.clamp(inner.z, box.minZ, box.maxZ));
        double light = Math.max(Math.max(intensity(beam, nearest), intensity(beam, center)), intensity(beam, front));
        return (int) Math.ceil(light * 15 - 1.0E-9);
    }

    /** Lifts the block part of a packed light value and leaves the sky part alone. */
    static int raise(int packed, int level) {
        int block = Math.max(packed & 0xFFFF, level << 4);
        return (packed & 0xFFFF0000) | block;
    }

    private static double smoothstep(double value) {
        double t = Math.clamp(value, 0, 1);
        return t * t * (3 - 2 * t);
    }
}
