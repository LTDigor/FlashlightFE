package com.ltdigor.fluxflashlight;

import com.ltdigor.fluxflashlight.mixin.FluxFlashlightMixinPlugin;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import static org.junit.jupiter.api.Assertions.*;

class IrisCompatibilityTest {
    private static final String ENTRY = "net/irisshaders/iris/Iris";
    private static final String SOURCE = "net/irisshaders/iris/shaderpack/programs/ProgramSource";
    private static final String UNIFORMS = "net/irisshaders/iris/uniforms/CommonUniforms";
    private static final String PIPELINE = "net/irisshaders/iris/pipeline/IrisRenderingPipeline";
    private static final String STRING = "Ljava/lang/String;";
    private static final String FRAGMENT = "()Ljava/util/Optional;";
    private static final String FOUR = "(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)V";
    private static final List<String> MIXINS = List.of("IrisProgramSourceMixin", "IrisUniformsMixin", "IrisPipelineMixin");

    @Test void supportedIrisEnablesEveryIrisMixin() {
        assertMixins(true, iris());
    }

    @Test void missingNameFieldDisablesEveryIrisMixin() {
        Map<String, byte[]> iris = iris();
        iris.put(SOURCE, type(SOURCE, null, method("getFragmentSource", FRAGMENT, 0)));
        assertMixins(false, iris);
    }

    @Test void changedSignaturesDisableEveryIrisMixin() {
        Map<String, byte[]> returnType = iris();
        returnType.put(SOURCE, type(SOURCE, STRING, method("getFragmentSource", "()Ljava/lang/String;", 0)));
        assertMixins(false, returnType);
        Map<String, byte[]> parameters = iris();
        parameters.put(UNIFORMS, type(UNIFORMS, null,
            method("addNonDynamicUniforms", "(Ljava/lang/Object;)V", Opcodes.ACC_STATIC)));
        assertMixins(false, parameters);
        Map<String, byte[]> instance = iris();
        instance.put(UNIFORMS, type(UNIFORMS, null, method("addNonDynamicUniforms", FOUR, 0)));
        assertMixins(false, instance);
        Map<String, byte[]> renamed = iris();
        renamed.put(PIPELINE, type(PIPELINE, null, method("beginLevelRendering", "()V", 0)));
        assertMixins(false, renamed);
        Map<String, byte[]> overload = iris();
        overload.put(PIPELINE, type(PIPELINE, null, method("beginLevelRendering", "()V", 0),
            method("destroy", "()V", 0), method("destroy", "()Z", 0)));
        assertMixins(false, overload);
    }

    @Test void missingClassOrUnreadableBytecodeDisablesEveryIrisMixin() {
        Map<String, byte[]> missing = iris();
        missing.remove(UNIFORMS);
        assertMixins(false, missing);
        Map<String, byte[]> broken = iris();
        broken.put(PIPELINE, new byte[] {1, 2, 3});
        assertMixins(false, broken);
    }

    @Test void absentIrisDisablesEveryIrisMixin() {
        assertMixins(false, new HashMap<>());
    }

    private static void assertMixins(boolean expected, Map<String, byte[]> classes) {
        Function<String, InputStream> resources = path -> {
            byte[] bytes = classes.get(path.replace(".class", ""));
            return bytes == null ? null : new ByteArrayInputStream(bytes);
        };
        var plugin = new FluxFlashlightMixinPlugin(resources);
        for (String mixin : MIXINS) {
            assertEquals(expected, plugin.shouldApplyMixin("unused", "com.ltdigor.fluxflashlight.mixin." + mixin), mixin);
        }
    }

    private static Map<String, byte[]> iris() {
        Map<String, byte[]> classes = new HashMap<>();
        classes.put(ENTRY, type(ENTRY, null));
        classes.put(SOURCE, type(SOURCE, STRING, method("getFragmentSource", FRAGMENT, 0)));
        classes.put(UNIFORMS, type(UNIFORMS, null, method("addNonDynamicUniforms", FOUR, Opcodes.ACC_STATIC)));
        classes.put(PIPELINE, type(PIPELINE, null, method("beginLevelRendering", "()V", 0), method("destroy", "()V", 0)));
        return classes;
    }

    private record Member(String name, String descriptor, int access) {}

    private static Member method(String name, String descriptor, int access) {
        return new Member(name, descriptor, access);
    }

    private static byte[] type(String name, String nameField, Member... methods) {
        ClassWriter writer = new ClassWriter(0);
        writer.visit(Opcodes.V21, Opcodes.ACC_PUBLIC, name, null, "java/lang/Object", null);
        if (nameField != null) writer.visitField(Opcodes.ACC_PRIVATE | Opcodes.ACC_FINAL, "name", nameField, null, null).visitEnd();
        for (Member member : methods) {
            writer.visitMethod(Opcodes.ACC_PUBLIC | member.access(), member.name(), member.descriptor(), null, null).visitEnd();
        }
        writer.visitEnd();
        return writer.toByteArray();
    }
}
