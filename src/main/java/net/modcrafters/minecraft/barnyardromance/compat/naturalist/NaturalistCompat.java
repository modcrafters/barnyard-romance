package net.modcrafters.minecraft.barnyardromance.compat.naturalist;

import net.modcrafters.minecraft.barnyardromance.compat.AnimalModCompat;
import net.modcrafters.minecraft.barnyardromance.core.config.EggSettings;
import net.modcrafters.minecraft.barnyardromance.core.config.SpeciesDefaults;
import net.modcrafters.minecraft.barnyardromance.core.config.SpeciesDefaults.Birth;

import java.util.List;
import java.util.Set;

// Naturalist's creatures are matched by id, so this does nothing without the mod. Only its livestock is tracked by
// default; the rest, and any it adds later, stay Naturalist's unless a config entry or the included tag switches them on.
// Its deer has birth defaults but isn't tracked unless a pack switches it on. Deer and boar carry pregnancies; the duck
// and turkey lay by the barnyard's rules (NaturalistDuckEggTimerMixin, NaturalistThrownEggMixin), the turkey laying
// vanilla's egg since she has none of her own; the ostrich keeps Naturalist's eggs (NaturalistOstrichHatchMixin).
public final class NaturalistCompat implements AnimalModCompat {
    public static final Set<String> LIVESTOCK = Set.of(
            "naturalist:boar",
            "naturalist:duck",
            "naturalist:turkey",
            "naturalist:ostrich"
    );

    @Override
    public String name() {
        return "naturalist";
    }

    @Override
    public String modId() {
        return "naturalist";
    }

    @Override
    public List<SpeciesDefaults> species() {
        return List.of(
                SpeciesDefaults.of("naturalist:deer").born(Birth.SMALL_HERD).fighter().onLadder("deer"),
                SpeciesDefaults.of("naturalist:boar").born(Birth.HOG).fighter().onLadder("boar"),
                SpeciesDefaults.of("naturalist:duck").lays(EggSettings.CHICKEN.withPlainEgg("naturalist:duck_egg")).fighter()
                        .tamed().onLadder("duck"),
                // Drawn far taller than her hitbox: her tail fan stands well above her back.
                SpeciesDefaults.of("naturalist:turkey").lays(EggSettings.CHICKEN).fighter().onLadder("turkey")
                        .sitsAs(24.5 / 16.0, 5.0 / 16.0),
                SpeciesDefaults.of("naturalist:ostrich").fighter().tamed().onLadder("ostrich")
        );
    }

    @Override
    public List<String> trackedByDefault() {
        return List.copyOf(LIVESTOCK);
    }
}
