package net.modcrafters.minecraft.barnyardromance.advancement;

import net.modcrafters.minecraft.barnyardromance.core.Constants;
import net.modcrafters.minecraft.barnyardromance.core.FeaturesRepository;
import net.modcrafters.minecraft.barnyardromance.core.config.SpeciesDefaults;
import net.minecraft.resources.Identifier;

import java.util.List;
import java.util.Optional;

// The breeding ladders: an advancement at 10 births of a kind of livestock, and another at 100. The horse family
// shares one ladder, and trader llamas count as llamas. A ladder loads only while one of its species is registered and
// tracked (SpeciesTracked), so a mod's ladders never show without the mod. Duck and turkey ladders are shared by the mods'.
public final class Ladders {
    public static final List<Integer> STEPS = AdvancementRules.STEPS;

    private Ladders() {
    }

    public static Optional<String> ladderFor(String speciesId) {
        if (speciesId.startsWith("minecraft:")) {
            return AdvancementRules.vanillaLadder(speciesId);
        }
        // Other mods' species are on the ladder their compat provider gives them; a duck shares ducks' ladder whichever
        // mod it comes from.
        return FeaturesRepository.speciesDefaults(speciesId).flatMap(SpeciesDefaults::ladder);
    }

    // The steps a count passed on its way from before to after.
    public static List<Integer> crossed(int before, int after) {
        return AdvancementRules.crossed(before, after);
    }

    public static Identifier advancement(String ladder, int step) {
        return Identifier.fromNamespaceAndPath(Constants.MOD_ID, AdvancementRules.ladderPath(ladder, step));
    }
}
