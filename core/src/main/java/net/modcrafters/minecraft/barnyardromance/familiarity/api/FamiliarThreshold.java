package net.modcrafters.minecraft.barnyardromance.familiarity.api;

import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;

// The familiarity an animal needs to count as familiar, from the config, for any feature to ask.
public final class FamiliarThreshold {
    // Familiarity moves in 5% steps, which doubles can't hold exactly: fourteen hungry days from 100% leave a hair
    // under 30%, which must still count as 30%.
    private static final double EPSILON = 1e-9;

    private FamiliarThreshold() {
    }

    public static double threshold() {
        return BarnyardConfig.current().tuning().familiarityThreshold();
    }

    public static boolean reached(double familiarity) {
        return familiarity >= threshold() - EPSILON;
    }
}
