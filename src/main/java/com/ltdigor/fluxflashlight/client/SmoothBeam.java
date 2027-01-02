package com.ltdigor.fluxflashlight.client;

import com.ltdigor.fluxflashlight.FlashlightConfig;
import com.ltdigor.fluxflashlight.LampSource;
import com.mojang.logging.LogUtils;
import java.lang.reflect.Method;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;
import org.slf4j.Logger;

/**
 * Per-pixel first-person spot without a shader pack. Sodium's terrain shader draws the circle;
 * entities, block entities and particles get their light level raised by the same cone. The beam
 * starts at the camera, so whatever is visible is also unshadowed.
 *
 * Inactive whenever anything is missing, which leaves the LambDynamicLights cone in charge.
 */
public final class SmoothBeam {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String TERRAIN = "blocks/block_layer_opaque";

    private static boolean disabled = Boolean.getBoolean("fluxflashlight.smoothBeam.disabled");
    private static boolean readingPartner;
    private static boolean reported;
    private static boolean terrainPatched;
    private static boolean computed;
    private static ShaderBeamState state = ShaderBeamState.OFF;
    private static Method irisInstance;
    private static Method irisShaderPackInUse;
    private static boolean irisLooked;

    private SmoothBeam() {}

    /** Called with every shader source Sodium loads, including Veil's recompiles. */
    public static String patch(ResourceLocation name, String source) {
        if (disabled || !name.getNamespace().equals("sodium") || !name.getPath().startsWith(TERRAIN + ".")) return source;
        boolean vertex = name.getPath().endsWith(".vsh");
        if (!vertex && !name.getPath().endsWith(".fsh")) return source;
        if (readingPartner) return source;
        // Both stages as they will actually be compiled, including other mods' edits.
        String partner = load(name.withPath(TERRAIN + (vertex ? ".fsh" : ".vsh")));
        String result = SodiumTerrainPatch.stage(source, vertex, partner);
        if (!reported) {
            reported = true;
            if (result.equals(source)) {
                LOGGER.warn("This Sodium terrain shader is not supported by the smooth flashlight; using regular light");
            } else {
                LOGGER.info("Smooth flashlight patched Sodium's terrain shader");
            }
        }
        return result;
    }

    /** Asks Sodium for the other stage; the flag stops that request from being patched in turn. */
    private static String load(ResourceLocation name) {
        readingPartner = true;
        try {
            return (String) Class.forName("net.caffeinemc.mods.sodium.client.gl.shader.ShaderLoader", false,
                SmoothBeam.class.getClassLoader()).getMethod("getShaderSource", ResourceLocation.class).invoke(null, name);
        } catch (ReflectiveOperationException exception) {
            LOGGER.warn("Could not read {}", name, exception);
            return null;
        } finally {
            readingPartner = false;
        }
    }

    /** Called once Sodium has bound a terrain program, before it draws. */
    public static void terrainBound() {
        int program = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
        if (program == 0) return;
        int params = GL20.glGetUniformLocation(program, "fluxflashlightTerrainParams");
        terrainPatched = params >= 0;
        if (!computed) {
            computed = true;
            state = current();
        }
        if (!terrainPatched) return;
        if (!state.active()) {
            GL20.glUniform4f(params, 0, 0, 0, 0);
            return;
        }
        GL20.glUniform4f(params, (float) state.range(), (float) Math.tan(state.halfAngle()),
            state.brightness() / 15f, (float) state.softness());
        GL20.glUniform3f(GL20.glGetUniformLocation(program, "fluxflashlightTerrainDirection"),
            (float) state.direction().x, (float) state.direction().y, (float) state.direction().z);
        GL20.glUniform3f(GL20.glGetUniformLocation(program, "fluxflashlightTerrainGlow"),
            (float) state.halo(), (float) Math.tan(state.haloHalfAngle()), (float) state.nearGlow());
    }

    static void newFrame() {
        computed = false;
        state = ShaderBeamState.OFF;
    }

    private static ShaderBeamState current() {
        Minecraft mc = Minecraft.getInstance();
        if (disabled || mc.level == null || mc.player == null) return ShaderBeamState.OFF;
        boolean ownFirstPerson = mc.options.getCameraType().isFirstPerson() && mc.getCameraEntity() == mc.player
            && mc.player.isAlive() && !mc.player.isSpectator();
        if (!SmoothBeamMath.usable(terrainPatched, OptionalDynamicLights.dynamicBeamMode(), ownFirstPerson,
            shaderPackInUse())) return ShaderBeamState.OFF;
        LampSource lamp = OptionalDynamicLights.selectSource(mc.level, mc.player,
            mc.player.getLookAngle(), mc.player.getEyePosition());
        if (lamp == null) return ShaderBeamState.OFF;
        var camera = mc.gameRenderer.getMainCamera();
        var look = camera.getLookVector();
        return new ShaderBeamState(true, camera.getPosition(), new Vec3(look.x(), look.y(), look.z()).normalize(),
            Math.clamp(FlashlightConfig.BEAM_RANGE.get(), 1, 32),
            Math.toRadians(Math.clamp(FlashlightConfig.CONE_ANGLE_DEGREES.get(), 1, 90) / 2),
            Math.clamp(FlashlightConfig.BEAM_BRIGHTNESS.get(), 1, 15),
            Math.clamp(FlashlightConfig.BEAM_SOFTNESS.get(), 0, 1),
            FlashlightConfig.HALO_BRIGHTNESS.get(),
            Math.toRadians(FlashlightConfig.HALO_ANGLE_DEGREES.get() / 2),
            FlashlightConfig.NEAR_GLOW.get());
    }

    /** An active Iris shader pack keeps the older lighting path. */
    private static boolean shaderPackInUse() {
        try {
            if (!irisLooked) {
                irisLooked = true;
                try {
                    Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                    irisInstance = api.getMethod("getInstance");
                    irisShaderPackInUse = api.getMethod("isShaderPackInUse");
                } catch (ClassNotFoundException ignored) {
                    // No Iris, so no shader pack.
                }
            }
            return irisShaderPackInUse != null && (boolean) irisShaderPackInUse.invoke(irisInstance.invoke(null));
        } catch (ReflectiveOperationException | LinkageError exception) {
            LOGGER.warn("Could not ask Iris about shader packs; turning the smooth flashlight off", exception);
            disabled = true;
            return true;
        }
    }

    static ShaderBeamState state() { return state; }

    static boolean replacesLocalCone() {
        return state.active() && Minecraft.getInstance().options.getCameraType().isFirstPerson()
            && OptionalDynamicLights.dynamicBeamMode();
    }

    public static int entityLight(Entity entity, int packed) {
        // The camera entity's own light also shades the held item; the beam starts in front of it.
        if (!state.active()) return packed;
        if (entity == Minecraft.getInstance().getCameraEntity()) {
            return SmoothBeamMath.raise(packed, FlashlightConfig.HAND_LIGHT.get());
        }
        return SmoothBeamMath.raise(packed, SmoothBeamMath.level(state, entity.getBoundingBox()));
    }

    public static int boxLight(AABB box, int packed) {
        return state.active() ? SmoothBeamMath.raise(packed, SmoothBeamMath.level(state, box)) : packed;
    }
}
