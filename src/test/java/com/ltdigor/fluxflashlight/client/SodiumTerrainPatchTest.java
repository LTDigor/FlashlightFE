package com.ltdigor.fluxflashlight.client;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipFile;
import java.util.zip.ZipInputStream;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class SodiumTerrainPatchTest {
    // Minimal stand-ins holding only the lines the patch anchors on.
    static final String VERTEX = """
        #version 330 core
        out vec4 v_Color;
        void main() {
            vec3 position = vec3(0.0);
            v_Color = _vert_color * texture(u_LightTex, _vert_tex_light_coord);
        }
        """;
    static final String FRAGMENT = """
        #version 330 core
        in vec4 v_Color;
        void main() {
            vec4 color = vec4(1.0);
            color *= v_Color; // modulator
        }
        """;

    @Test void patchesBothStages() {
        var patched = SodiumTerrainPatch.patch(VERTEX, FRAGMENT).orElseThrow();
        assertTrue(patched.vertex().contains("out vec3 v_FluxPos;"));
        assertTrue(patched.vertex().contains("v_FluxPos = position;"));
        assertTrue(patched.vertex().contains("v_FluxTint = _vert_color;"));
        assertTrue(patched.fragment().contains("uniform vec4 fluxflashlightTerrainParams;"));
        assertTrue(patched.fragment().contains(
            "color *= vec4(max(v_Color.rgb, v_FluxTint.rgb * fluxflashlightBeam(v_FluxPos)), v_Color.a);"));
        assertFalse(patched.fragment().contains("color *= v_Color;"));
    }

    @Test void anUnknownStageLeavesBothUnpatched() {
        assertTrue(SodiumTerrainPatch.patch(VERTEX.replace("texture(u_LightTex", "sample(u_LightTex"), FRAGMENT).isEmpty());
        assertTrue(SodiumTerrainPatch.patch(VERTEX, FRAGMENT.replace("color *= v_Color;", "color *= tint;")).isEmpty());
        assertTrue(SodiumTerrainPatch.patch(VERTEX, FRAGMENT.replace("// modulator", "\n    color *= v_Color;")).isEmpty());
        assertTrue(SodiumTerrainPatch.patch(VERTEX.replace("vec3 position", "vec3 pos"), FRAGMENT).isEmpty());
        assertTrue(SodiumTerrainPatch.patch(null, FRAGMENT).isEmpty());
    }

    @Test void aStageEditedByAnotherModKeepsItsPartnerUnpatchedToo() {
        String edited = VERTEX.replace("texture(u_LightTex", "sample(u_LightTex");
        assertEquals(FRAGMENT, SodiumTerrainPatch.stage(FRAGMENT, false, edited));
        assertEquals(edited, SodiumTerrainPatch.stage(edited, true, FRAGMENT));
        assertTrue(SodiumTerrainPatch.stage(FRAGMENT, false, VERTEX).contains("fluxflashlightBeam"));
        assertTrue(SodiumTerrainPatch.stage(VERTEX, true, FRAGMENT).contains("v_FluxPos = position;"));
    }

    /** Sodium's begin also runs with Iris programs bound, so a shared name would blank the other beam. */
    @Test void terrainUniformsNeverShareANameWithTheShaderPackBeam() throws IOException {
        var terrain = uniforms("terrain_beam.glsl");
        assertFalse(terrain.isEmpty());
        assertTrue(java.util.Collections.disjoint(terrain, uniforms("spotlight.glsl")), terrain.toString());
    }

    private static java.util.Set<String> uniforms(String shader) throws IOException {
        try (var stream = SodiumTerrainPatchTest.class.getResourceAsStream("/assets/fluxflashlight/shaders/" + shader)) {
            return java.util.regex.Pattern.compile("uniform\\s+\\w+\\s+(\\w+)")
                .matcher(new String(stream.readAllBytes(), StandardCharsets.UTF_8)).results()
                .map(match -> match.group(1)).collect(java.util.stream.Collectors.toSet());
        }
    }

    /** Real Sodium 0.8.13 sources, read from a locally installed jar that is never committed. */
    @Test void patchesTheInstalledSodiumShaders() throws IOException {
        String jar = System.getProperty("fluxflashlight.sodiumJar", "");
        assumeTrue(!jar.isEmpty() && Files.isRegularFile(Path.of(jar)), "Pass -PsodiumJar to run");
        var vertex = shader(Path.of(jar), "assets/sodium/shaders/blocks/block_layer_opaque.vsh");
        var fragment = shader(Path.of(jar), "assets/sodium/shaders/blocks/block_layer_opaque.fsh");
        var patched = SodiumTerrainPatch.patch(vertex, fragment).orElseThrow();
        assertNotEquals(vertex, patched.vertex());
        assertNotEquals(fragment, patched.fragment());
    }

    private static String shader(Path jar, String name) throws IOException {
        try (var zip = new ZipFile(jar.toFile())) {
            var entry = zip.getEntry(name);
            if (entry != null) return new String(zip.getInputStream(entry).readAllBytes(), StandardCharsets.UTF_8);
            for (var nested : zip.stream().filter(e -> e.getName().startsWith("META-INF/jarjar/")
                    && e.getName().endsWith("-mod.jar")).toList()) {
                try (var inner = new ZipInputStream(zip.getInputStream(nested))) {
                    for (var e = inner.getNextEntry(); e != null; e = inner.getNextEntry())
                        if (e.getName().equals(name)) return new String(inner.readAllBytes(), StandardCharsets.UTF_8);
                }
            }
        }
        throw new AssertionError(name + " not found in " + jar);
    }
}
