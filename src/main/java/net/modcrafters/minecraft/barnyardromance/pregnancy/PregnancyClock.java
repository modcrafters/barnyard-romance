package net.modcrafters.minecraft.barnyardromance.pregnancy;

import net.modcrafters.minecraft.barnyardromance.pregnancy.api.Pregnancy;

// A pregnancy's clock (the rules are core's PregnancyTime).
public final class PregnancyClock {
    private PregnancyClock() {
    }

    public static double progress(long now, long conceivedAt, long durationTicks) {
        return PregnancyTime.progress(now, conceivedAt, durationTicks);
    }

    public static long remainingTicks(long now, long conceivedAt, long durationTicks) {
        return PregnancyTime.remainingTicks(now, conceivedAt, durationTicks);
    }

    public static boolean ready(long now, long conceivedAt, long durationTicks) {
        return PregnancyTime.ready(now, conceivedAt, durationTicks);
    }

    // The same clock, with food's gained, lost and boosted ticks counted.
    public static double progress(long now, Pregnancy pregnancy) {
        return PregnancyTime.progress(now, pregnancy.conceivedAt(), pregnancy.durationTicks(), pregnancy.care());
    }

    public static boolean ready(long now, Pregnancy pregnancy) {
        return PregnancyTime.ready(now, pregnancy.conceivedAt(), pregnancy.durationTicks(), pregnancy.care());
    }

    // Real ticks left: a running boost covers its share faster.
    public static long remainingTicks(long now, Pregnancy pregnancy) {
        return PregnancyTime.remainingTicks(now, pregnancy.conceivedAt(), pregnancy.durationTicks(), pregnancy.care());
    }
}
