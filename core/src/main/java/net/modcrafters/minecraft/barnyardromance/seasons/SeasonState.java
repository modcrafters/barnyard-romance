package net.modcrafters.minecraft.barnyardromance.seasons;

import net.modcrafters.minecraft.hearthlib.season.SubSeason;

import java.util.Objects;
import java.util.Optional;

// What the seasons did to an animal: the part of the year it was born in (only births the mod makes), whether it's
// Chilled and how far its tonic course has got, its lifelong mark, and the game time of its first shearing this spring
// (-1 when it hasn't been shorn this spring), and the GameDay a female last refused love in winter (-1 for never).
public final class SeasonState {
    public static final SeasonState NONE = new SeasonState(Optional.empty(), Chill.NONE, Mark.NONE, -1L, -1L);

    private final Optional<SubSeason> bornIn;
    private final Chill chill;
    private final Mark mark;
    private final long springShearTick;
    private final long loveRefusedDay;

    public SeasonState(Optional<SubSeason> bornIn, Chill chill, Mark mark, long springShearTick, long loveRefusedDay) {
        this.bornIn = bornIn;
        this.chill = chill;
        this.mark = mark;
        this.springShearTick = springShearTick;
        this.loveRefusedDay = loveRefusedDay;
    }

    public enum Cause {
        NONE,
        // Born in the cold in winter: lasts until cured or grown up (then Frail).
        BIRTH,
        // Sheared in the cold in winter: lasts until cured or its wool is back.
        SHEARING
    }

    public enum Mark {
        NONE,
        FRAIL,
        HARDY
    }

    // since is the game time it began; doses is how many tonic days it has had, the last on lastDoseDay (a GameDay).
    public static final class Chill {
        public static final Chill NONE = new Chill(Cause.NONE, -1L, 0, -1L);

        private final Cause cause;
        private final long since;
        private final int doses;
        private final long lastDoseDay;

        public Chill(Cause cause, long since, int doses, long lastDoseDay) {
            this.cause = cause;
            this.since = since;
            this.doses = doses;
            this.lastDoseDay = lastDoseDay;
        }

        public boolean chilled() {
            return cause != Cause.NONE;
        }

        public Chill withDose(long day) {
            return new Chill(cause, since, doses + 1, day);
        }

        public Cause cause() {
            return cause;
        }

        public long since() {
            return since;
        }

        public int doses() {
            return doses;
        }

        public long lastDoseDay() {
            return lastDoseDay;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (!(o instanceof Chill)) {
                return false;
            }
            Chill other = (Chill) o;
            return Objects.equals(cause, other.cause)
                    && since == other.since
                    && doses == other.doses
                    && lastDoseDay == other.lastDoseDay;
        }

        @Override
        public int hashCode() {
            return Objects.hash(cause, since, doses, lastDoseDay);
        }

        @Override
        public String toString() {
            return "Chill[cause=" + cause + ", since=" + since + ", doses=" + doses + ", lastDoseDay=" + lastDoseDay + "]";
        }
    }

    public boolean chilled() {
        return chill.chilled();
    }

    public SeasonState withBornIn(Optional<SubSeason> season) {
        return new SeasonState(season, chill, mark, springShearTick, loveRefusedDay);
    }

    public SeasonState withChill(Chill next) {
        return new SeasonState(bornIn, next, mark, springShearTick, loveRefusedDay);
    }

    public SeasonState withMark(Mark next) {
        return new SeasonState(bornIn, chill, next, springShearTick, loveRefusedDay);
    }

    public SeasonState withSpringShearTick(long tick) {
        return new SeasonState(bornIn, chill, mark, tick, loveRefusedDay);
    }

    public SeasonState withLoveRefusedDay(long day) {
        return new SeasonState(bornIn, chill, mark, springShearTick, day);
    }

    // Whether it was shorn earlier this spring: a shearing at now itself (its other stacks of wool) still counts as the first.
    public boolean shornThisSpring(long now) {
        return springShearTick >= 0L && springShearTick != now;
    }

    public boolean shornThisSpring() {
        return springShearTick >= 0L;
    }

    public Optional<SubSeason> bornIn() {
        return bornIn;
    }

    public Chill chill() {
        return chill;
    }

    public Mark mark() {
        return mark;
    }

    public long springShearTick() {
        return springShearTick;
    }

    public long loveRefusedDay() {
        return loveRefusedDay;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof SeasonState)) {
            return false;
        }
        SeasonState other = (SeasonState) o;
        return Objects.equals(bornIn, other.bornIn)
                && Objects.equals(chill, other.chill)
                && Objects.equals(mark, other.mark)
                && springShearTick == other.springShearTick
                && loveRefusedDay == other.loveRefusedDay;
    }

    @Override
    public int hashCode() {
        return Objects.hash(bornIn, chill, mark, springShearTick, loveRefusedDay);
    }

    @Override
    public String toString() {
        return "SeasonState[bornIn=" + bornIn + ", chill=" + chill + ", mark=" + mark + ", springShearTick=" + springShearTick + ", loveRefusedDay=" + loveRefusedDay + "]";
    }
}
