package net.modcrafters.minecraft.barnyardromance.pregnancy;

import net.modcrafters.minecraft.barnyardromance.pregnancy.api.PregnancyCare;

// How far along a pregnancy is: conceived at a tick, due after its duration, with food's gained, lost and boosted
// ticks (PregnancyCare) counted.
public final class PregnancyTime {
    private PregnancyTime() {
    }

    public static double progress(long now, long conceivedAt, long durationTicks) {
        if (durationTicks <= 0) {
            return 1.0;
        }
        long elapsed = now - conceivedAt;
        if (elapsed <= 0) {
            return 0.0;
        }
        if (elapsed >= durationTicks) {
            return 1.0;
        }
        return elapsed / (double) durationTicks;
    }

    public static long remainingTicks(long now, long conceivedAt, long durationTicks) {
        if (durationTicks <= 0) {
            return 0;
        }
        long remaining = conceivedAt + durationTicks - now;
        if (remaining < 0) {
            return 0;
        }
        return Math.min(remaining, durationTicks);
    }

    public static boolean ready(long now, long conceivedAt, long durationTicks) {
        return durationTicks <= 0 || now - conceivedAt >= durationTicks;
    }

    public static double progress(long now, long conceivedAt, long durationTicks, PregnancyCare care) {
        return progress(effectiveNow(now, conceivedAt, care), conceivedAt, durationTicks);
    }

    public static boolean ready(long now, long conceivedAt, long durationTicks, PregnancyCare care) {
        return ready(effectiveNow(now, conceivedAt, care), conceivedAt, durationTicks);
    }

    // Real ticks left: a running boost covers its share faster.
    public static long remainingTicks(long now, long conceivedAt, long durationTicks, PregnancyCare care) {
        long remaining = remainingTicks(effectiveNow(now, conceivedAt, care), conceivedAt, durationTicks);
        if (remaining <= 0L || !care.boosting(now) || care.boostFactor() <= 0.0) {
            return remaining;
        }
        long boostLeft = care.boostUntil() - now;
        double boostCovers = care.boostFactor() * boostLeft;
        if (remaining <= boostCovers) {
            return (long) Math.ceil(remaining / care.boostFactor());
        }
        return boostLeft + Math.round(remaining - boostCovers);
    }

    // Elapsed time never goes below conception, however much food slowed it.
    private static long effectiveNow(long now, long conceivedAt, PregnancyCare care) {
        long elapsed = Math.max(0L, now - conceivedAt + care.extraTicks(now));
        return conceivedAt + elapsed;
    }
}
