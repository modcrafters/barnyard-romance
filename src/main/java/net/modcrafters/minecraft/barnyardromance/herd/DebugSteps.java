package net.modcrafters.minecraft.barnyardromance.herd;

import net.modcrafters.minecraft.barnyardromance.pregnancy.api.Pregnancy;

// The herd sticks' steps on the newer versions' pregnancy; the steps themselves are core's StickSteps.
public final class DebugSteps {
    private DebugSteps() {
    }

    public static double familiarity(double current, int direction) {
        return StickSteps.familiarity(current, direction);
    }

    public static double familiarityAt(int percent) {
        return StickSteps.familiarityAt(percent);
    }

    public static Pregnancy pregnancy(Pregnancy pregnancy, long now, int direction) {
        // From the progress shown, which counts what food gained or lost.
        long elapsed = now - pregnancy.conceivedAt() + pregnancy.care().extraTicks(now);
        return pregnancy.withConceivedAt(now - StickSteps.pregnancyElapsed(pregnancy.durationTicks(), elapsed, direction));
    }

    public static Pregnancy pregnancyAt(Pregnancy pregnancy, long now, int percent) {
        return pregnancy.withConceivedAt(now - StickSteps.pregnancyElapsedAt(pregnancy.durationTicks(), percent));
    }
}
