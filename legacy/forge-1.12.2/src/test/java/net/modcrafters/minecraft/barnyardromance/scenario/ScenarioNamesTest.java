package net.modcrafters.minecraft.barnyardromance.scenario;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

// A scenario that checks the same thing as a shared game test takes its name. This lists the shared game tests that have
// no 1.12.2 scenario yet against unported-game-tests.txt, so none is left behind without being listed, and a test
// that gets its scenario, or leaves the newer versions, is taken off the list.
class ScenarioNamesTest {
    private static final Path GAME_TESTS = Paths.get("../../src/gametest/java/net/modcrafters/minecraft/barnyardromance/gametest");
    private static final Path SCENARIOS = Paths.get("src/scenario/java/net/modcrafters/minecraft/barnyardromance/scenario");
    private static final Path UNPORTED = Paths.get("unported-game-tests.txt");
    // A shared game test is registered as Case("snake_name", ticks, SomeGameTests::methodName).
    private static final Pattern CASE = Pattern.compile("Case\\(\"[a-z0-9_]+\",\\s*\\d+,\\s*(\\w+)::(\\w+)\\)");
    private static final Pattern SCENARIO = Pattern.compile("@Scenario(?:\\([^)]*\\))?\\s+public static void (\\w+)\\(");

    @Test
    void everySharedGameTestHasItsScenarioOrIsListedAsUnported() throws IOException {
        Map<String, String> shared = sharedGameTests();
        Set<String> scenarios = scenarioNames();
        Set<String> listed = unported();
        assertTrue(shared.size() > 100, "found only " + shared.size() + " shared game tests in " + GAME_TESTS.toAbsolutePath());

        List<String> missing = new ArrayList<>();
        shared.forEach((name, owner) -> {
            if (!scenarios.contains(name) && !listed.contains(owner + "." + name)) {
                missing.add(owner + "." + name);
            }
        });
        assertTrue(missing.isEmpty(), "shared game tests with no 1.12.2 scenario, not in " + UNPORTED + ": " + missing);

        List<String> stale = new ArrayList<>();
        for (String entry : listed) {
            String name = entry.substring(entry.indexOf('.') + 1);
            if (!entry.equals(shared.get(name) + "." + name) || scenarios.contains(name)) {
                stale.add(entry);
            }
        }
        assertTrue(stale.isEmpty(), "entries in " + UNPORTED + " that have a scenario now, or no shared game test: " + stale);
    }

    // Each test's name with its class. Lines commented out are tests switched off on every version.
    private static Map<String, String> sharedGameTests() throws IOException {
        Map<String, String> tests = new TreeMap<>();
        try (Stream<Path> files = Files.list(GAME_TESTS)) {
            for (Path file : files.filter(path -> path.toString().endsWith(".java")).collect(Collectors.toList())) {
                for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                    if (line.trim().startsWith("//")) {
                        continue;
                    }
                    Matcher matcher = CASE.matcher(line);
                    while (matcher.find()) {
                        tests.put(matcher.group(2), matcher.group(1));
                    }
                }
            }
        }
        return tests;
    }

    private static Set<String> scenarioNames() throws IOException {
        Set<String> names = new TreeSet<>();
        try (Stream<Path> files = Files.list(SCENARIOS)) {
            for (Path file : files.filter(path -> path.toString().endsWith(".java")).collect(Collectors.toList())) {
                Matcher matcher = SCENARIO.matcher(new String(Files.readAllBytes(file), StandardCharsets.UTF_8));
                while (matcher.find()) {
                    names.add(matcher.group(1));
                }
            }
        }
        return names;
    }

    // Scenarios.CLASSES is what the runner runs: a class of scenarios left off it would never run, though its names
    // count here.
    @Test
    void everyClassOfScenariosIsRun() throws IOException {
        String list = new String(Files.readAllBytes(SCENARIOS.resolve("Scenarios.java")), StandardCharsets.UTF_8);
        List<String> missing = new ArrayList<>();
        try (Stream<Path> files = Files.list(SCENARIOS)) {
            for (Path file : files.filter(path -> path.toString().endsWith(".java")).collect(Collectors.toList())) {
                String name = file.getFileName().toString().replace(".java", "");
                if (SCENARIO.matcher(new String(Files.readAllBytes(file), StandardCharsets.UTF_8)).find() && !list.contains(name + ".class")) {
                    missing.add(name);
                }
            }
        }
        assertTrue(missing.isEmpty(), "classes of scenarios not in Scenarios.CLASSES: " + missing);
    }

    private static Set<String> unported() throws IOException {
        Set<String> entries = new TreeSet<>();
        for (String line : Files.readAllLines(UNPORTED, StandardCharsets.UTF_8)) {
            String entry = line.trim();
            if (!entry.isEmpty() && !entry.startsWith("#")) {
                entries.add(entry);
            }
        }
        return entries;
    }
}
