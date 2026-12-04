package net.modcrafters.minecraft.barnyardromance.eggs;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

// A hen's eggs for one overworld-clock day (GameDay), as the newer versions' Laying: when each is due, in ticks since
// midnight (EggSchedule), how many are behind her, laid or skipped, and how many of those she really laid. day is -1
// before her first day is planned.
public final class Laying {
    public static final Laying NONE = new Laying(-1L, Collections.emptyList(), 0, 0);

    private final long day;
    private final List<Integer> times;
    private final int next;
    private final int laid;

    public Laying(long day, List<Integer> times, int next, int laid) {
        this.day = day;
        this.times = Collections.unmodifiableList(new ArrayList<>(times));
        this.next = next;
        this.laid = laid < 0 ? next : Math.min(laid, next);
    }

    public long day() {
        return day;
    }

    public List<Integer> times() {
        return times;
    }

    public int next() {
        return next;
    }

    public int laid() {
        return laid;
    }

    public int planned() {
        return times.size();
    }

    // Skipped eggs (she wasn't loaded when they were due) are behind her but weren't laid.
    public Laying advance(int skipped, int laidNow) {
        int after = Math.min(times.size(), next + skipped + laidNow);
        return new Laying(day, times, after, Math.min(after, laid + laidNow));
    }

    public Laying withTimes(List<Integer> newTimes) {
        return new Laying(day, newTimes, next, laid);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Laying)) {
            return false;
        }
        Laying other = (Laying) o;
        return day == other.day && next == other.next && laid == other.laid && times.equals(other.times);
    }

    @Override
    public int hashCode() {
        return Objects.hash(day, times, next, laid);
    }

    @Override
    public String toString() {
        return "Laying[day=" + day + ", times=" + times + ", next=" + next + ", laid=" + laid + "]";
    }
}
