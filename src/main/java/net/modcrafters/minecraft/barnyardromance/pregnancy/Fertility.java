package net.modcrafters.minecraft.barnyardromance.pregnancy;

import net.modcrafters.minecraft.barnyardromance.core.FeaturesRepository;
import net.modcrafters.minecraft.barnyardromance.seasons.api.SeasonsApi;
import net.modcrafters.minecraft.barnyardromance.core.config.AgeSettings;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;

// A mother's fertility by the config's numbers and her season (the rules are core's FertilityRules).
public final class Fertility {
    public static final long DAY_TICKS = FertilityRules.DAY_TICKS;

    private Fertility() {
    }

    public static double current(double fertility, long since, long now) {
        return current(fertility, since, now, Long.MAX_VALUE);
    }

    // Ticks from oldFrom on recover at oldFertilityFactor of the usual rate.
    public static double current(double fertility, long since, long now, long oldFrom) {
        return current(fertility, since, now, oldFrom, 1.0);
    }

    // factor scales the whole recovery (a chill, her constitution: see SeasonsApi.fertilityRecoveryFactor).
    public static double current(double fertility, long since, long now, long oldFrom, double factor) {
        return FertilityRules.current(fertility, since, now, oldFrom, factor, BarnyardConfig.current().tuning());
    }

    public static double current(AnimalTraits traits, AgeSettings age, long now) {
        return FertilityRules.current(traits.get(PregnancySlices.BREEDING), traits.bornTick(), age, now,
                FeaturesRepository.get(SeasonsApi.class).fertilityRecoveryFactor(traits), BarnyardConfig.current().tuning());
    }

    public static double afterBirth(double current) {
        return FertilityRules.afterBirth(current, BarnyardConfig.current().tuning());
    }

    public static boolean canConceive(double current) {
        return FertilityRules.canConceive(current, BarnyardConfig.current().tuning());
    }

    public static boolean wornOut(AnimalTraits traits, AgeSettings age, long now) {
        return !canConceive(current(traits, age, now));
    }
}
