package net.modcrafters.minecraft.barnyardromance.compat.autumnity;

import net.modcrafters.minecraft.barnyardromance.compat.AnimalModCompat;
import net.modcrafters.minecraft.barnyardromance.core.config.EggSettings;
import net.modcrafters.minecraft.barnyardromance.core.config.SpeciesDefaults;

import java.util.List;

// Autumnity's turkey is matched by id, so this does nothing without the mod. It lays by the barnyard's rules, and the
// mod's own egg timer and thrown-egg hatching are turned off by AutumnityTurkeyEggTimerMixin and AutumnityThrownEggMixin.
// It shares turkeys' breeding ladder with Naturalist's. Its snail and other animals stay out.
public final class AutumnityCompat implements AnimalModCompat {
    public static final String TURKEY = "autumnity:turkey";

    @Override
    public String name() {
        return "autumnity";
    }

    @Override
    public String modId() {
        return "autumnity";
    }

    @Override
    public List<SpeciesDefaults> species() {
        return List.of(SpeciesDefaults.of(TURKEY).lays(EggSettings.CHICKEN.withPlainEgg("autumnity:turkey_egg")).fighter()
                .onLadder("turkey"));
    }
}
