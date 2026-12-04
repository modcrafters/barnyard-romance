package net.modcrafters.minecraft.barnyardromance.herd;

import net.modcrafters.minecraft.hearthlib.util.Jdk;

// How far the herd sticks move familiarity and a pregnancy: ten points or a tenth of the pregnancy per use, or straight
// to a percent, stopping at the ends.
public final class StickSteps {
    private StickSteps() {
    }

    public static double familiarity(double current, int direction) {
        long points = Math.round(Jdk.clamp(current, 0.0, 1.0) * 100.0);
        long next = Jdk.clamp(points + direction * 10L, 0L, 100L);
        return next / 100.0;
    }

    public static double familiarityAt(int percent) {
        return Jdk.clamp(percent, 0, 100) / 100.0;
    }

    // elapsed is the progress shown, in ticks: what has passed since conception and what food gained or lost. The
    // answer is the new elapsed time, so conceivedAt becomes now less it.
    public static long pregnancyElapsed(long durationTicks, long elapsed, int direction) {
        long duration = Math.max(1L, durationTicks);
        long step = Math.max(1L, Math.round(duration * 0.1));
        long from = Jdk.clamp(elapsed, 0L, duration);
        return Jdk.clamp(from + direction * step, 0L, duration);
    }

    public static long pregnancyElapsedAt(long durationTicks, int percent) {
        long duration = Math.max(1L, durationTicks);
        long elapsed = Math.round(duration * (Jdk.clamp(percent, 0, 100) / 100.0));
        return Jdk.clamp(elapsed, 0L, duration);
    }
}
