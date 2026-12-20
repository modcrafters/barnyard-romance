package net.modcrafters.minecraft.barnyardromance.familiarity;

import net.modcrafters.minecraft.hearthlib.util.Jdk;

import java.util.Objects;
// Hungry days, saved with the traits. A hungry day is an overworld-clock day (GameDay, midnight to midnight) in which
// the animal ate nothing; each one costs familiarity. Days are settled lazily, like fertility: settledDay is the
// first day not yet accounted for, lastAteDay the day of the last meal and lastHungryDay the latest hungry day.
// -1 means never or unknown. Settling runs before every meal, so at most one unsettled day can have a meal in it.
public final class Hunger {
    public static final Hunger NONE = new Hunger(-1L, -1L, -1L);

    private final long settledDay;
    private final long lastAteDay;
    private final long lastHungryDay;

    public Hunger(long settledDay, long lastAteDay, long lastHungryDay) {
        this.settledDay = settledDay;
        this.lastAteDay = lastAteDay;
        this.lastHungryDay = lastHungryDay;
    }

    // first is true for an animal settled for the first time (a new one, or one from before hunger was kept).
    public static final class Settled {
        private final Hunger hunger;
        private final int hungryDays;
        private final boolean first;

        public Settled(Hunger hunger, int hungryDays, boolean first) {
            this.hunger = hunger;
            this.hungryDays = hungryDays;
            this.first = first;
        }

        public Hunger hunger() {
            return hunger;
        }

        public int hungryDays() {
            return hungryDays;
        }

        public boolean first() {
            return first;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (!(o instanceof Settled)) {
                return false;
            }
            Settled other = (Settled) o;
            return Objects.equals(hunger, other.hunger) && hungryDays == other.hungryDays && first == other.first;
        }

        @Override
        public int hashCode() {
            return Objects.hash(hunger, hungryDays, first);
        }

        @Override
        public String toString() {
            return "Settled[hunger=" + hunger + ", hungryDays=" + hungryDays + ", first=" + first + "]";
        }
    }

    public Hunger ate(long day) {
        return new Hunger(settledDay, day, lastHungryDay);
    }

    public boolean hungryYesterday(long today) {
        return lastHungryDay >= 0L && lastHungryDay == today - 1L;
    }

    // Counts the hungry days from settledDay up to yesterday. Nursing babies are fed by their mothers, so they
    // never go hungry. Nothing is counted the first time, so animals from older saves don't lose familiarity at once.
    public static Settled settle(Hunger hunger, long today, boolean nursing) {
        if (hunger.settledDay < 0L) {
            return new Settled(new Hunger(today, hunger.lastAteDay, hunger.lastHungryDay), 0, true);
        }
        if (today <= hunger.settledDay) {
            return new Settled(hunger, 0, false);
        }
        if (nursing) {
            return new Settled(new Hunger(today, hunger.lastAteDay, hunger.lastHungryDay), 0, false);
        }
        boolean ateInRange = hunger.lastAteDay >= hunger.settledDay && hunger.lastAteDay < today;
        long hungry = today - hunger.settledDay - (ateInRange ? 1L : 0L);
        long yesterday = today - 1L;
        long lastHungry = yesterday != hunger.lastAteDay ? yesterday
                : yesterday - 1L >= hunger.settledDay ? yesterday - 1L : hunger.lastHungryDay;
        return new Settled(new Hunger(today, hunger.lastAteDay, hungry > 0L ? lastHungry : hunger.lastHungryDay),
                (int) Math.min(hungry, Integer.MAX_VALUE), false);
    }

    public static double afterHunger(double familiarity, int hungryDays, double lossPerDay) {
        return Jdk.clamp(familiarity - hungryDays * lossPerDay, 0.0, 1.0);
    }

    public long settledDay() {
        return settledDay;
    }

    public long lastAteDay() {
        return lastAteDay;
    }

    public long lastHungryDay() {
        return lastHungryDay;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Hunger)) {
            return false;
        }
        Hunger other = (Hunger) o;
        return settledDay == other.settledDay && lastAteDay == other.lastAteDay && lastHungryDay == other.lastHungryDay;
    }

    @Override
    public int hashCode() {
        return Objects.hash(settledDay, lastAteDay, lastHungryDay);
    }

    @Override
    public String toString() {
        return "Hunger[settledDay=" + settledDay + ", lastAteDay=" + lastAteDay + ", lastHungryDay=" + lastHungryDay + "]";
    }
}
