package net.modcrafters.minecraft.barnyardromance.advancement;

import net.modcrafters.minecraft.barnyardromance.core.FeaturesRepository;
import net.modcrafters.minecraft.barnyardromance.core.config.SpeciesDefaults;
import net.minecraft.resources.Identifier;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

// The breeding ladders: an advancement at 10 births of a kind of livestock, and another at 100. The horse family
// shares one ladder, and trader llamas count as llamas. A ladder loads only while one of its species is registered and
// tracked (SpeciesTracked), so a mod's ladders never show without the mod. Duck and turkey ladders are shared by the mods'.
public final class Ladders {
    public static final List<Integer> STEPS = List.of(10, 100);

    private static final Set<String> VANILLA = Set.of("cow", "mooshroom", "sheep", "pig", "goat", "horse", "llama", "camel", "rabbit", "chicken");
    private static final Map<String, String> SHARED = Map.of(
            "minecraft:donkey", "horse",
            "minecraft:mule", "horse",
            "minecraft:trader_llama", "llama"
    );

    private Ladders() {
    }

    public static Optional<String> ladderFor(String speciesId) {
        String shared = SHARED.get(speciesId);
        if (shared != null) {
            return Optional.of(shared);
        }
        int colon = speciesId.indexOf(':');
        String namespace = colon < 0 ? "minecraft" : speciesId.substring(0, colon);
        if (namespace.equals("minecraft")) {
            String path = speciesId.substring(colon + 1);
            return VANILLA.contains(path) ? Optional.of(path) : Optional.empty();
        }
        // Other mods' species are on the ladder their compat provider gives them; a duck shares ducks' ladder whichever
        // mod it comes from.
        return FeaturesRepository.speciesDefaults(speciesId).flatMap(SpeciesDefaults::ladder);
    }

    // The steps a count passed on its way from before to after.
    public static List<Integer> crossed(int before, int after) {
        return STEPS.stream().filter(step -> before < step && step <= after).toList();
    }

    public static Identifier advancement(String ladder, int step) {
        return BarnyardAdvancements.id("ladder/" + ladder + "_" + step);
    }
}
