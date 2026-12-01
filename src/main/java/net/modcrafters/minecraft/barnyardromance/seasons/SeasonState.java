package net.modcrafters.minecraft.barnyardromance.seasons;

import net.modcrafters.minecraft.hearthlib.season.SubSeason;

import java.util.Optional;

// What the seasons did to an animal: the part of the year it was born in (only births the mod makes), whether it's
// Chilled and how far its tonic course has got, its lifelong mark, and whether it was shorn this spring already.
public record SeasonState(Optional<SubSeason> bornIn, Chill chill, Mark mark, boolean shornThisSpring) {
    public static final SeasonState NONE = new SeasonState(Optional.empty(), Chill.NONE, Mark.NONE, false);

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
    public record Chill(Cause cause, long since, int doses, long lastDoseDay) {
        public static final Chill NONE = new Chill(Cause.NONE, -1L, 0, -1L);

        public boolean chilled() {
            return cause != Cause.NONE;
        }

        public Chill withDose(long day) {
            return new Chill(cause, since, doses + 1, day);
        }
    }

    public boolean chilled() {
        return chill.chilled();
    }

    public SeasonState withBornIn(Optional<SubSeason> season) {
        return new SeasonState(season, chill, mark, shornThisSpring);
    }

    public SeasonState withChill(Chill next) {
        return new SeasonState(bornIn, next, mark, shornThisSpring);
    }

    public SeasonState withMark(Mark next) {
        return new SeasonState(bornIn, chill, next, shornThisSpring);
    }

    public SeasonState withShornThisSpring(boolean shorn) {
        return new SeasonState(bornIn, chill, mark, shorn);
    }
}
