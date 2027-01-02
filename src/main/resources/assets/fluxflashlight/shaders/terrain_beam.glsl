// Positions are relative to the camera in world axes, so the flashlight sits at the origin.
uniform vec3 fluxflashlightTerrainDirection;
// Range, tan(half angle), brightness / 15, softness. Zero range disables the beam.
uniform vec4 fluxflashlightTerrainParams;
// Halo intensity, tan(halo half angle), near glow intensity. All zero: the plain beam.
uniform vec3 fluxflashlightTerrainGlow;

float fluxflashlightBeam(vec3 surfacePos) {
    float range = fluxflashlightTerrainParams.x;
    if (range <= 0.0) return 0.0;
    float forward = dot(surfacePos, fluxflashlightTerrainDirection);
    float sideways = length(surfacePos - forward * fluxflashlightTerrainDirection);
    float radial = sideways
        / max(forward * fluxflashlightTerrainParams.y, 0.000001);
    // Derivatives have to be taken before any per-fragment exit.
    float aa = max(fwidth(radial), 0.00001);
    float near = fluxflashlightTerrainGlow.z
        * (1.0 - smoothstep(1.5, 5.0, length(surfacePos)));
    if (forward <= 0.0 || forward >= range) return near;
    float profile = 1.0 - smoothstep(1.0 - aa, 1.0 + aa, radial);
    float softness = fluxflashlightTerrainParams.w;
    if (softness > 0.0) {
        profile *= pow(max(0.0, 1.0 - radial * radial), 2.0 * softness)
            * smoothstep(0.0, softness, 1.0 - radial);
    }
    float endWidth = min(range, max(1.0, range * 0.2));
    float fade = smoothstep(0.0, endWidth, range - forward);
    float core = fluxflashlightTerrainParams.z * profile * fade;
    float wide = sideways / max(forward * fluxflashlightTerrainGlow.y, 0.000001);
    float halo = fluxflashlightTerrainGlow.x * (1.0 - smoothstep(0.0, 1.0, wide)) * fade;
    return max(near, core + halo * (1.0 - core));
}
