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

/**
 * Checks the Iris members the shader mixins bind to. It reads bytecode only: loading an Iris class
 * this early would stop mixins from applying, and a missing member crashes the game at apply time.
 */
public final class IrisCompatibility {
    private static final String ROOT = "net/irisshaders/iris/";

    private IrisCompatibility() {}

    /** Empty when the class resources hold no Iris; otherwise the list of unmet requirements. */
    public static Optional<List<String>> problems(Function<String, InputStream> resources) {
        try (InputStream iris = resources.apply(ROOT + "Iris.class")) {
            if (iris == null) return Optional.empty();
        } catch (IOException exception) {
            return Optional.of(List.of("Iris classes cannot be read: " + exception));
        }
        List<String> problems = new ArrayList<>();
        check(resources, "shaderpack/programs/ProgramSource", problems, type -> {
            if (type.fields.stream().noneMatch(field -> field.name.equals("name")
                    && field.desc.equals("Ljava/lang/String;") && (field.access & Opcodes.ACC_STATIC) == 0)) {
                problems.add("ProgramSource.name is missing");
            }
            method(type, "getFragmentSource", problems, method -> !isStatic(method)
                && Type.getReturnType(method.desc).getDescriptor().equals("Ljava/util/Optional;"));
        });
        check(resources, "uniforms/CommonUniforms", problems, type ->
            method(type, "addNonDynamicUniforms", problems, method -> {
                Type[] arguments = Type.getArgumentTypes(method.desc);
                if (!isStatic(method) || !returnsVoid(method) || arguments.length != 4) return false;
                for (Type argument : arguments) if (argument.getSort() != Type.OBJECT) return false;
                return true;
            }));
        check(resources, "pipeline/IrisRenderingPipeline", problems, type -> {
            for (String name : new String[] {"beginLevelRendering", "destroy"}) {
                method(type, name, problems, method -> !isStatic(method) && returnsVoid(method));
            }
        });
        return Optional.of(problems);
    }

    private interface Requirement { void verify(ClassNode type); }

    private static void check(Function<String, InputStream> resources, String name,
                              List<String> problems, Requirement requirement) {
        try (InputStream stream = resources.apply(ROOT + name + ".class")) {
            if (stream == null) {
                problems.add(name + " is missing");
                return;
            }
            ClassNode type = new ClassNode();
            new ClassReader(stream).accept(type, ClassReader.SKIP_CODE);
            requirement.verify(type);
        } catch (IOException | RuntimeException exception) {
            problems.add(name + " cannot be read: " + exception);
        }
    }

    /** A mixin injects into every overload of a name, so each one has to fit. */
    private static void method(ClassNode type, String name, List<String> problems, Predicate<MethodNode> fits) {
        List<MethodNode> matches = type.methods.stream().filter(method -> method.name.equals(name)).toList();
        if (matches.isEmpty() || !matches.stream().allMatch(fits)) {
            problems.add(type.name.substring(type.name.lastIndexOf('/') + 1) + "." + name + " is missing or changed");
        }
    }

    private static boolean isStatic(MethodNode method) { return (method.access & Opcodes.ACC_STATIC) != 0; }

    private static boolean returnsVoid(MethodNode method) { return Type.getReturnType(method.desc) == Type.VOID_TYPE; }
}
