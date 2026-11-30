package net.modcrafters.minecraft.barnyardromance.compat.untitledduckmod;

import net.modcrafters.minecraft.barnyardromance.compat.AnimalModCompat;
import net.modcrafters.minecraft.barnyardromance.core.config.EggSettings;
import net.modcrafters.minecraft.barnyardromance.core.config.SpeciesDefaults;

import java.util.List;

// Untitled Duck Mod's ducks and geese are matched by id, so this does nothing without the mod. They lay by the barnyard's
// rules, tame through familiarity, and the mod's own egg timer, breeding food and thrown eggs are turned off by
// UntitledDuckEggTimerMixin and UntitledDuckThrownEggMixin. Ducks share ducks' breeding ladder with the other mods'.
public final class UntitledDuckModCompat implements AnimalModCompat {
    public static final String DUCK = "untitledduckmod:duck";
    public static final String GOOSE = "untitledduckmod:goose";

    @Override
    public String name() {
        return "untitled_duck_mod";
    }

    @Override
    public String modId() {
        return "untitledduckmod";
    }

    @Override
    public List<SpeciesDefaults> species() {
        return List.of(
                SpeciesDefaults.of(DUCK).lays(EggSettings.CHICKEN.withPlainEgg("untitledduckmod:duck_egg")).fighter().tamed()
                        .tamingFood("untitledduckmod:duck_taming_food").onLadder("duck"),
                SpeciesDefaults.of(GOOSE).lays(EggSettings.CHICKEN.withPlainEgg("untitledduckmod:goose_egg")).fighter().tamed()
                        .tamingFood("untitledduckmod:goose_taming_food").onLadder("goose")
        );
    }
}
