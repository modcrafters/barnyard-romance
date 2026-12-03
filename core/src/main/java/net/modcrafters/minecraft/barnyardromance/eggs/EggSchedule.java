package net.modcrafters.minecraft.barnyardromance.eggs;

import net.modcrafters.minecraft.hearthlib.util.GameDay;
import net.modcrafters.minecraft.hearthlib.util.Jdk;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

// When a hen lays today's eggs, in ticks since midnight on the overworld clock (GameDay): sunrise is 6,000 and
// sunset 18,000. She lays them all in one sitting, at a random time in the daylight; a hen first seen after sunset
// uses what's left of the day.
public final class EggSchedule {
    public static final int SUNRISE = 6_000;
    public static final int SUNSET = 18_000;
    // An egg this late means the hen wasn't loaded when it was due; it's skipped rather than made up.
    public static final int LATE_TICKS = 200;
    private static final int DAY = (int) GameDay.TICKS;

    private EggSchedule() {
    }

    public static List<Integer> plan(int sinceMidnight, int count, double roll) {
        int start = sinceMidnight < SUNSET ? Math.max(sinceMidnight, SUNRISE) : sinceMidnight;
        int end = sinceMidnight < SUNSET ? SUNSET : DAY;
        int time = Math.min(end - 1, start + (int) Math.floor(Jdk.clamp(roll, 0.0, 1.0) * (end - start)));
        return Jdk.copyOf(Collections.nCopies(count, time));
    }

    // For a hen back from being busy in a nesting box: eggs that came due meanwhile are due now instead of missed.
    public static List<Integer> resume(List<Integer> times, int next, int sinceMidnight) {
        List<Integer> resumed = new ArrayList<>(times);
        for (int i = next; i < resumed.size(); i++) {
            if (resumed.get(i) < sinceMidnight) {
                resumed.set(i, sinceMidnight);
            }
        }
        return Jdk.copyOf(resumed);
    }

    // skip is how many eggs from next on were missed; layNow is whether the egg after them is due now.
    public static final class Due {
        private final int skip;
        private final boolean layNow;

        public Due(int skip, boolean layNow) {
            this.skip = skip;
            this.layNow = layNow;
        }

        public int skip() {
            return skip;
        }

        public boolean layNow() {
            return layNow;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (!(o instanceof Due)) {
                return false;
            }
            Due other = (Due) o;
            return skip == other.skip && layNow == other.layNow;
        }

        @Override
        public int hashCode() {
            return Objects.hash(skip, layNow);
        }

        @Override
        public String toString() {
            return "Due[skip=" + skip + ", layNow=" + layNow + "]";
        }
    }

    public static Due due(List<Integer> times, int next, int sinceMidnight) {
        int skip = 0;
        for (int i = next; i < times.size(); i++) {
            int time = times.get(i);
            if (time > sinceMidnight) {
                break;
            }
            if (sinceMidnight - time > LATE_TICKS) {
                skip++;
                continue;
            }
            return new Due(skip, true);
        }
        return new Due(skip, false);
    }
}
