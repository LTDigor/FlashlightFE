// Positions are relative to the camera in world axes, so the flashlight sits at the origin.
uniform vec3 fluxflashlightBeamDirection;
// Range, tan(half angle), brightness / 15, softness. Zero range disables the beam.
uniform vec4 fluxflashlightBeamParams;

float fluxflashlightBeam(vec3 surfacePos) {
    float range = fluxflashlightBeamParams.x;
    if (range <= 0.0) return 0.0;
    float forward = dot(surfacePos, fluxflashlightBeamDirection);
    float radial = length(surfacePos - forward * fluxflashlightBeamDirection)
        / max(forward * fluxflashlightBeamParams.y, 0.000001);
    // Derivatives have to be taken before any per-fragment exit.
    float aa = max(fwidth(radial), 0.00001);
    if (forward <= 0.0 || forward >= range) return 0.0;
    float profile = 1.0 - smoothstep(1.0 - aa, 1.0 + aa, radial);
    float softness = fluxflashlightBeamParams.w;
    if (softness > 0.0) {
        profile *= pow(max(0.0, 1.0 - radial * radial), 2.0 * softness)
            * smoothstep(0.0, softness, 1.0 - radial);
    }
    float endWidth = min(range, max(1.0, range * 0.2));
    return fluxflashlightBeamParams.z * profile * smoothstep(0.0, endWidth, range - forward);
}
