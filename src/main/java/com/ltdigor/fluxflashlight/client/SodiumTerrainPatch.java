package com.ltdigor.fluxflashlight.client;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.regex.Pattern;

/** Text edit of Sodium's terrain shader. Both stages have to match, or neither is touched. */
public final class SodiumTerrainPatch {
    private static final Pattern VERTEX_OUT = Pattern.compile("\\bout\\s+vec4\\s+v_Color\\s*;");
    private static final Pattern POSITION = Pattern.compile("\\bvec3\\s+position\\s*=");
    private static final Pattern VERTEX_LIGHT = Pattern.compile(
        "\\bv_Color\\s*=\\s*_vert_color\\s*\\*\\s*texture\\s*\\(\\s*u_LightTex\\s*,\\s*_vert_tex_light_coord\\s*\\)\\s*;");
    private static final Pattern FRAGMENT_IN = Pattern.compile("\\bin\\s+vec4\\s+v_Color\\s*;");
    private static final Pattern FRAGMENT_LIGHT = Pattern.compile("\\bcolor\\s*\\*=\\s*v_Color\\s*;");

    public record Stages(String vertex, String fragment) {}

    private SodiumTerrainPatch() {}

    public static Optional<Stages> patch(String vertex, String fragment) {
        if (vertex == null || fragment == null || !once(VERTEX_OUT, vertex) || !once(POSITION, vertex)
            || !once(VERTEX_LIGHT, vertex) || !once(FRAGMENT_IN, fragment) || !once(FRAGMENT_LIGHT, fragment)) {
            return Optional.empty();
        }
        String newVertex = after(VERTEX_OUT, vertex, "\nout vec3 v_FluxPos;\nout vec4 v_FluxTint;");
        newVertex = after(VERTEX_LIGHT, newVertex, "\n    v_FluxPos = position;\n    v_FluxTint = _vert_color;");
        String newFragment = after(FRAGMENT_IN, fragment, "\nin vec3 v_FluxPos;\nin vec4 v_FluxTint;\n" + Glsl.SOURCE);
        newFragment = FRAGMENT_LIGHT.matcher(newFragment).replaceFirst(
            "color *= vec4(max(v_Color.rgb, v_FluxTint.rgb * fluxflashlightBeam(v_FluxPos)), v_Color.a);");
        return Optional.of(new Stages(newVertex, newFragment));
    }

    /** One stage of the pair; unchanged unless the actual other stage can be patched with it. */
    static String stage(String source, boolean vertex, String other) {
        return patch(vertex ? source : other, vertex ? other : source)
            .map(patched -> vertex ? patched.vertex() : patched.fragment()).orElse(source);
    }

    private static boolean once(Pattern pattern, String source) {
        var matcher = pattern.matcher(source);
        return matcher.find() && !matcher.find();
    }

    private static String after(Pattern pattern, String source, String addition) {
        var matcher = pattern.matcher(source);
        if (!matcher.find()) throw new IllegalStateException("Checked anchor disappeared");
        return source.substring(0, matcher.end()) + addition + source.substring(matcher.end());
    }

    private static final class Glsl {
        private static final String SOURCE = read();

        private static String read() {
            try (var stream = SodiumTerrainPatch.class.getResourceAsStream("/assets/fluxflashlight/shaders/terrain_beam.glsl")) {
                if (stream == null) throw new IllegalStateException("Missing terrain beam shader");
                return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            } catch (IOException exception) {
                throw new IllegalStateException("Cannot read terrain beam shader", exception);
            }
        }
    }
}
