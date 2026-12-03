package net.modcrafters.minecraft.barnyardromance;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.modcrafters.minecraft.hearthlib.compat.ProbedMixinPlugin;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Each mod's compat mixins have a config of their own, barnyard_romance.compat.<mod>.mixins.json, which the loaders find
// through compat_mixin_mods in gradle.properties. Every config is listed there and every listed one exists; each names its
// own mixin package and plugin; and every mixin class in a compat.<mod>.mixin package is one its plugin can list.
class CompatMixinConfigsTest {
    private static final String COMPAT = "net.modcrafters.minecraft.barnyardromance.compat.";
    private static final String PREFIX = "barnyard_romance.compat.";
    private static final String SUFFIX = ".mixins.json";

    @Test
    void everyCompatConfigIsListedAndEveryListedOneExists() {
        Path root = SourceScan.repoRoot();
        Set<String> files = new TreeSet<>();
        try (Stream<Path> resources = Files.list(root.resolve("src/main/resources"))) {
            resources.map(file -> file.getFileName().toString())
                    .filter(name -> name.startsWith(PREFIX) && name.endsWith(SUFFIX))
                    .forEach(name -> files.add(name.substring(PREFIX.length(), name.length() - SUFFIX.length())));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        assertEquals(new TreeSet<>(listedMods(root)), files);
    }

    @Test
    void eachConfigNamesItsOwnPackageAndPlugin() throws IOException {
        Path root = SourceScan.repoRoot();
        for (String mod : listedMods(root)) {
            JsonObject config = config(root, mod);
            assertEquals(COMPAT + mod + ".mixin", config.get("package").getAsString(), mod);
            assertTrue(config.get("plugin").getAsString().startsWith(COMPAT + mod + "."), mod);
        }
    }

    @Test
    void everyCompatMixinIsOneItsPluginCanList() throws Exception {
        Path root = SourceScan.repoRoot();
        List<String> unlisted = new ArrayList<>();
        for (String mod : listedMods(root)) {
            ProbedMixinPlugin plugin = (ProbedMixinPlugin) Class.forName(config(root, mod).get("plugin").getAsString())
                    .getDeclaredConstructor().newInstance();
            List<String> listed = plugin.mixinsFor(probe -> true);
            for (Path sources : sourcesForThisVersion(root)) {
                for (Path file : SourceScan.javaFiles(sources.resolve("net/modcrafters/minecraft/barnyardromance/compat/" + mod + "/mixin"))) {
                    String name = file.getFileName().toString().replace(".java", "");
                    if (!listed.contains(name)) {
                        unlisted.add(mod + ": " + name);
                    }
                }
            }
        }
        assertTrue(unlisted.isEmpty(), () -> "these mixins are in no plugin's list:\n" + String.join("\n", unlisted));
    }

    private static List<String> listedMods(Path root) {
        Properties properties = new Properties();
        try (var in = Files.newBufferedReader(root.resolve("gradle.properties"))) {
            properties.load(in);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        String mods = properties.getProperty("compat_mixin_mods", "");
        return Arrays.stream(mods.split(",")).map(String::trim).filter(mod -> !mod.isEmpty()).toList();
    }

    private static JsonObject config(Path root, String mod) throws IOException {
        return JsonParser.parseString(Files.readString(root.resolve("src/main/resources/" + PREFIX + mod + SUFFIX))).getAsJsonObject();
    }

    // The shared sources and the running version's own, since a version-only mixin is listed only on its version.
    private static List<Path> sourcesForThisVersion(Path root) {
        List<Path> dirs = new ArrayList<>(List.of(root.resolve("src/main/java")));
        Path here = Path.of("").toAbsolutePath();
        if (here.getParent() != null && here.getParent().getFileName().toString().equals("versions")) {
            dirs.add(here.resolve("src/main/java"));
        }
        return dirs;
    }
}
