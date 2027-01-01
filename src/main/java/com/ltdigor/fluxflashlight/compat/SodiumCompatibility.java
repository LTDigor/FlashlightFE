package com.ltdigor.fluxflashlight.compat;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/** Checks the two Sodium methods the smooth beam hooks, without loading Sodium classes. */
public final class SodiumCompatibility {
    private static final String ROOT = "net/caffeinemc/mods/sodium/client/";

    private SodiumCompatibility() {}

    /** Empty when the class resources hold no Sodium; otherwise the list of unmet requirements. */
    public static Optional<List<String>> problems(Function<String, InputStream> resources) {
        try (InputStream loader = resources.apply(ROOT + "gl/shader/ShaderLoader.class")) {
            if (loader == null) return Optional.empty();
        } catch (IOException exception) {
            return Optional.of(List.of("Sodium classes cannot be read: " + exception));
        }
        List<String> problems = new ArrayList<>();
        require(resources, "gl/shader/ShaderLoader", "getShaderSource", problems, method ->
            (method.access & Opcodes.ACC_STATIC) != 0
                && method.desc.equals("(Lnet/minecraft/resources/ResourceLocation;)Ljava/lang/String;"));
        require(resources, "render/chunk/ShaderChunkRenderer", "begin", problems, method -> {
            Type[] arguments = Type.getArgumentTypes(method.desc);
            return (method.access & Opcodes.ACC_STATIC) == 0 && Type.getReturnType(method.desc) == Type.VOID_TYPE
                && arguments.length == 1 && arguments[0].getSort() == Type.OBJECT;
        });
        return Optional.of(problems);
    }

    /** A mixin injects into every overload of a name, so each one has to fit. */
    private static void require(Function<String, InputStream> resources, String owner, String name,
                                List<String> problems, Predicate<MethodNode> fits) {
        try (InputStream stream = resources.apply(ROOT + owner + ".class")) {
            if (stream == null) {
                problems.add(owner + " is missing");
                return;
            }
            ClassNode type = new ClassNode();
            new ClassReader(stream).accept(type, ClassReader.SKIP_CODE);
            var matches = type.methods.stream().filter(method -> method.name.equals(name)).toList();
            if (matches.isEmpty() || !matches.stream().allMatch(fits)) {
                problems.add(owner + "." + name + " is missing or changed");
            }
        } catch (IOException | RuntimeException exception) {
            problems.add(owner + " cannot be read: " + exception);
        }
    }
}
