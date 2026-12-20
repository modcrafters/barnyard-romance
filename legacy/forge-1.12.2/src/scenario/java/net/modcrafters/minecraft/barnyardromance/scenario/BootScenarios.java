package net.modcrafters.minecraft.barnyardromance.scenario;

import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

// The mod started: its config was loaded from, and written to, the server's config folder, with 1.12.2's visibleSize
// switch offered and on by default.
public final class BootScenarios {
    private BootScenarios() {
    }

    @Scenario
    public static void theConfigIsLoadedAndWritten(ScenarioHelper helper) throws IOException {
        Path file = Paths.get("config", "barnyard_romance.json");
        helper.check(Files.isRegularFile(file), "config/barnyard_romance.json exists");
        helper.check(new String(Files.readAllBytes(file), StandardCharsets.UTF_8).contains("\"visibleSize\": true"),
                "the file has the visibleSize switch");
        helper.check(BarnyardConfig.current().visibleSize(), "visible size is on");
        helper.succeed();
    }
}
