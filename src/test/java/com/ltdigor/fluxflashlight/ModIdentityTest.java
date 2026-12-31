package com.ltdigor.fluxflashlight;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Shipped sources and resources must carry only this mod's identity. */
class ModIdentityTest {
    private static final List<String> FOREIGN = List.of("bestflashlight", "flashlightfe", "flashlight fe",
        "teamcatboyz", "geckolib", "flashlighttoggle", "flashlight_light", "headlamp_upgrade", "\"flashlight:");

    @Test void shippedFilesContainNoForeignOrRetiredIdentifiers() throws IOException {
        Path main = Path.of(System.getProperty("fluxflashlight.projectDir"), "src", "main");
        try (Stream<Path> files = Files.walk(main)) {
            for (Path file : files.filter(Files::isRegularFile).toList()) {
                String text = (main.relativize(file) + "\n" + Files.readString(file, StandardCharsets.ISO_8859_1))
                    .toLowerCase(Locale.ROOT);
                for (String id : FOREIGN) assertFalse(text.contains(id), file + " contains " + id);
            }
        }
    }

    @Test void everyResourceUsesTheModNamespace() throws IOException {
        Path resources = Path.of(System.getProperty("fluxflashlight.projectDir"), "src", "main", "resources");
        for (String root : List.of("assets", "data")) {
            try (Stream<Path> namespaces = Files.list(resources.resolve(root))) {
                for (Path namespace : namespaces.filter(Files::isDirectory).toList()) {
                    String name = namespace.getFileName().toString();
                    assertTrue(name.equals(FluxFlashlight.MOD_ID) || root.equals("data") && (name.equals("curios") || name.equals("minecraft")), name);
                }
            }
        }
    }
}
