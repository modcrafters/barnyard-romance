package net.modcrafters.minecraft.barnyardromance.advancement;

import net.modcrafters.minecraft.hearthlib.util.Jdk;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

// What every version's advancements share: their one criterion, how near a player must be to see a moment, and the
// breeding ladders, an advancement at 10 births of a kind of livestock and another at 100.
public final class AdvancementRules {
    public static final String CRITERION = "done";
    // How close a player must be to see a hatching, a feeder meal or a fight.
    public static final double NEARBY = 16.0;
    public static final List<Integer> STEPS = Jdk.copyOf(Arrays.asList(10, 100));

    private static final String MINECRAFT = "minecraft:";
    private static final Set<String> VANILLA = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
            "cow", "mooshroom", "sheep", "pig", "goat", "horse", "llama", "camel", "rabbit", "chicken")));
    // The horse family shares one ladder, and trader llamas count as llamas.
    private static final Map<String, String> SHARED = new HashMap<>();

    static {
        SHARED.put("donkey", "horse");
        SHARED.put("mule", "horse");
        SHARED.put("trader_llama", "llama");
    }

    private AdvancementRules() {
    }

    // The ladder of one of Minecraft's own animals; none for a pet, or for another mod's animal.
    public static Optional<String> vanillaLadder(String speciesId) {
        if (!speciesId.startsWith(MINECRAFT)) {
            return Optional.empty();
        }
        String path = speciesId.substring(MINECRAFT.length());
        String ladder = SHARED.getOrDefault(path, path);
        return VANILLA.contains(ladder) ? Optional.of(ladder) : Optional.empty();
    }

    // The steps a count passed on its way from before to after.
    public static List<Integer> crossed(int before, int after) {
        List<Integer> crossed = new ArrayList<>();
        for (int step : STEPS) {
            if (before < step && step <= after) {
                crossed.add(step);
            }
        }
        return crossed;
    }

    // An advancement's path, under the mod's id.
    public static String path(String name) {
        return "barnyard/" + name;
    }

    public static String ladderPath(String ladder, int step) {
        return path("ladder/" + ladder + "_" + step);
    }
}
