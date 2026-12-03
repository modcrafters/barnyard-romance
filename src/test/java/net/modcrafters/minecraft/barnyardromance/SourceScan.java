package net.modcrafters.minecraft.barnyardromance;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

// File walking for the tests that read the mod's own sources.
final class SourceScan {
    private static final String MOD_PACKAGE = "net/modcrafters/minecraft/barnyardromance/";
    private static final String LIB_PACKAGE = "net/modcrafters/minecraft/hearthlib/";
    private static final String LIB_PREFIX = "hearthlib:";

    private SourceScan() {
    }

    // The plain Java every Minecraft version shares (core/build.gradle), outside src/ and Stonecutter.
    static final String CORE = "core/src/main/java";

    // The public API's plain types, which live in core.
    static Path coreApi(Path root) {
        return root.resolve(CORE).resolve(MOD_PACKAGE + "api");
    }

    static Path repoRoot() {
        Path dir = Path.of("").toAbsolutePath();
        while (!Files.exists(dir.resolve("settings.gradle.kts"))) {
            dir = dir.getParent();
        }
        return dir;
    }

    // The Stonecutter overrides, versions/<mc>/src/main/java, for each version that has any.
    static List<Path> versionSources(Path root) {
        try (Stream<Path> versions = Files.list(root.resolve("versions"))) {
            return versions.map(version -> version.resolve("src/main/java")).filter(Files::isDirectory).toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static List<Path> javaFiles(Path dir) {
        if (!Files.isDirectory(dir)) {
            return List.of();
        }
        try (Stream<Path> files = Files.walk(dir)) {
            return files.filter(file -> file.toString().endsWith(".java")).toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    // The file's path under the mod's package, without ".java", e.g. rivalry/Courtship. A Hearth Lib file's is its path
    // under the lib's package after "hearthlib:", e.g. hearthlib:util/ServerScoped.
    static String modPath(Path sources, Path file) {
        String name = sources.relativize(file).toString().replace('\\', '/');
        int lib = name.indexOf(LIB_PACKAGE);
        if (lib >= 0) {
            return LIB_PREFIX + name.substring(lib + LIB_PACKAGE.length(), name.length() - ".java".length());
        }
        return name.substring(name.indexOf(MOD_PACKAGE) + MOD_PACKAGE.length(), name.length() - ".java".length());
    }

    // Whether a modPath is a Hearth Lib file, which HearthLibBoundaryScanTest checks instead of the mod's own rules.
    static boolean inLib(String modPath) {
        return modPath.startsWith(LIB_PREFIX);
    }

    static List<String> lines(Path file) {
        try {
            return Files.readAllLines(file);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
