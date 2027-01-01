package com.ltdigor.fluxflashlight;

import com.ltdigor.fluxflashlight.compat.SodiumCompatibility;
import com.ltdigor.fluxflashlight.mixin.FluxFlashlightMixinPlugin;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.zip.ZipFile;
import java.util.zip.ZipInputStream;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class SodiumCompatibilityTest {
    private static final String LOADER = "net/caffeinemc/mods/sodium/client/gl/shader/ShaderLoader";
    private static final String RENDERER = "net/caffeinemc/mods/sodium/client/render/chunk/ShaderChunkRenderer";
    private static final String SOURCE = "(Lnet/minecraft/resources/ResourceLocation;)Ljava/lang/String;";
    private static final String BEGIN = "(Ljava/lang/Object;)V";
    private static final List<String> MIXINS = List.of("SodiumShaderLoaderMixin", "SodiumChunkRendererMixin");

    @Test void knownSodiumEnablesBothMixins() { assertMixins(true, sodium()); }

    @Test void absentSodiumDisablesBothMixins() {
        assertMixins(false, new HashMap<>());
        assertTrue(SodiumCompatibility.problems(path -> null).isEmpty());
    }

    @Test void changedSodiumDisablesBothMixins() {
        var loader = sodium();
        loader.put(LOADER, type(LOADER, "getShaderSource", "()Ljava/lang/String;", Opcodes.ACC_STATIC));
        assertMixins(false, loader);
        var renderer = sodium();
        renderer.put(RENDERER, type(RENDERER, "start", BEGIN, 0));
        assertMixins(false, renderer);
        var missing = sodium();
        missing.remove(RENDERER);
        assertMixins(false, missing);
    }

    @Test void installedSodiumIsSupported() throws IOException {
        String jar = System.getProperty("fluxflashlight.sodiumJar", "");
        assumeTrue(!jar.isEmpty() && Files.isRegularFile(Path.of(jar)), "Pass -PsodiumJar to run");
        var classes = new HashMap<String, byte[]>();
        try (var zip = new ZipFile(jar)) {
            for (var entry : zip.stream().filter(e -> e.getName().endsWith(".class")).toList())
                classes.put(entry.getName().replace(".class", ""), zip.getInputStream(entry).readAllBytes());
            for (var nested : zip.stream().filter(e -> e.getName().endsWith("-mod.jar")).toList()) {
                try (var inner = new ZipInputStream(zip.getInputStream(nested))) {
                    for (var e = inner.getNextEntry(); e != null; e = inner.getNextEntry())
                        if (e.getName().endsWith(".class")) classes.put(e.getName().replace(".class", ""), inner.readAllBytes());
                }
            }
        }
        var problems = SodiumCompatibility.problems(resources(classes));
        assertEquals(List.of(), problems.orElseThrow());
    }

    private static void assertMixins(boolean expected, Map<String, byte[]> classes) {
        var plugin = new FluxFlashlightMixinPlugin(resources(classes));
        for (String mixin : MIXINS) {
            assertEquals(expected, plugin.shouldApplyMixin("unused", "com.ltdigor.fluxflashlight.mixin." + mixin), mixin);
        }
    }

    private static Function<String, InputStream> resources(Map<String, byte[]> classes) {
        return path -> {
            byte[] bytes = classes.get(path.replace(".class", ""));
            return bytes == null ? null : new ByteArrayInputStream(bytes);
        };
    }

    private static Map<String, byte[]> sodium() {
        var classes = new HashMap<String, byte[]>();
        classes.put(LOADER, type(LOADER, "getShaderSource", SOURCE, Opcodes.ACC_STATIC));
        classes.put(RENDERER, type(RENDERER, "begin", BEGIN, 0));
        return classes;
    }

    private static byte[] type(String name, String method, String descriptor, int access) {
        ClassWriter writer = new ClassWriter(0);
        writer.visit(Opcodes.V21, Opcodes.ACC_PUBLIC, name, null, "java/lang/Object", null);
        writer.visitMethod(Opcodes.ACC_PUBLIC | access, method, descriptor, null, null).visitEnd();
        writer.visitEnd();
        return writer.toByteArray();
    }
}
