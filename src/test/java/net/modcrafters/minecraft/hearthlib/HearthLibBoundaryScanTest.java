package net.modcrafters.minecraft.hearthlib;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Hearth Lib is shared by the mods built on it, so it never reaches into Barnyard Romance: no class under hearthlib, in
// common, a loader module or a version's overrides, names the barnyard's package or its mod id. Comments count too, since Stonecutter
// keeps the other versions' code in comments, and that code is live when its version is active.
class HearthLibBoundaryScanTest {
    private static final String BARNYARD = "net.modcrafters.minecraft.barnyardromance";
    // The mod's id, as in its translation keys and resource ids: text a mod without Barnyard Romance would show raw.
    private static final String BARNYARD_ID = "barnyard_romance";
    private static final String LIB_PATH = "net/modcrafters/minecraft/hearthlib/";

    // The paths whose source names the barnyard's package, in the order given.
    static List<String> violations(Map<String, String> sourcesByPath) {
        return sourcesByPath.entrySet().stream()
                .filter(source -> source.getValue().contains(BARNYARD) || source.getValue().contains(BARNYARD_ID))
                .map(Map.Entry::getKey)
                .toList();
    }

    @Test
    void anImportOfTheBarnyardIsFlagged() {
        assertEquals(List.of("A.java", "B.java"), violations(sources(
                "A.java", "import net.modcrafters.minecraft.barnyardromance.core.Constants;",
                "B.java", "import static net.modcrafters.minecraft.barnyardromance.core.Constants.LOG;")));
    }

    @Test
    void aFullyQualifiedNameIsFlagged() {
        assertEquals(List.of("A.java"), violations(sources(
                "A.java", "Object id = net.modcrafters.minecraft.barnyardromance.core.Constants.MOD_ID;")));
    }

    @Test
    void anotherVersionsCodeInACommentIsFlagged() {
        assertEquals(List.of("A.java"), violations(sources(
                "A.java", "//? if <1.20.5 {\n/*import net.modcrafters.minecraft.barnyardromance.compat.legacy.Ids;\n*///?}")));
    }

    @Test
    void theBarnyardsOwnIdInAStringIsFlagged() {
        assertEquals(List.of("A.java"), violations(sources(
                "A.java", "return of(\"gui.barnyard_romance.percent\", points);")));
    }

    @Test
    void hearthLibAndMinecraftImportsPass() {
        assertEquals(List.of(), violations(sources(
                "A.java", "import net.modcrafters.minecraft.hearthlib.HearthLib;\nimport net.minecraft.world.entity.animal.Animal;")));
    }

    @Test
    void hearthLibImportsNothingFromTheBarnyard() {
        Map<String, String> sources = new LinkedHashMap<>();
        for (Path dir : sourceDirs(repoRoot())) {
            for (Path file : javaFiles(dir)) {
                String path = file.toString().replace('\\', '/');
                if (path.contains(LIB_PATH) && !path.contains("/build/")) {
                    sources.put(path, read(file));
                }
            }
        }
        assertTrue(sources.size() > 0, "found no Hearth Lib sources");
        List<String> broken = violations(sources);
        assertTrue(broken.isEmpty(), () -> "Hearth Lib names Barnyard Romance in:\n" + String.join("\n", broken));
    }

    private static Map<String, String> sources(String... pathsAndSources) {
        Map<String, String> sources = new LinkedHashMap<>();
        for (int i = 0; i < pathsAndSources.length; i += 2) {
            sources.put(pathsAndSources[i], pathsAndSources[i + 1]);
        }
        return sources;
    }

    // Common, core, each loader module and each version's overrides.
    private static List<Path> sourceDirs(Path root) {
        List<Path> dirs = new ArrayList<>(List.of(root.resolve("src/main/java"), root.resolve("core/src/main/java"),
                root.resolve("fabric/src/main/java"), root.resolve("neoforge/src/main/java"),
                root.resolve("forge/src/main/java")));
        try (Stream<Path> versions = Files.list(root.resolve("versions"))) {
            versions.map(version -> version.resolve("src/main/java")).filter(Files::isDirectory).forEach(dirs::add);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return dirs;
    }

    private static Path repoRoot() {
        Path dir = Path.of("").toAbsolutePath();
        while (!Files.exists(dir.resolve("settings.gradle.kts"))) {
            dir = dir.getParent();
        }
        return dir;
    }

    private static List<Path> javaFiles(Path dir) {
        if (!Files.isDirectory(dir)) {
            return List.of();
        }
        try (Stream<Path> files = Files.walk(dir)) {
            return files.filter(file -> file.toString().endsWith(".java")).toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static String read(Path file) {
        try {
            return Files.readString(file);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
