package net.modcrafters.minecraft.barnyardromance.familiarity.api;

import java.util.Objects;

// What the herd's upkeep has done to one animal. cared: it was looked after, so it is not neglected. ranAway: it
// ran off for want of care and wants a note in the herd book until it is cared for again. feederDay is the GameDay
// a feeder last fed it (-1 never) and feeder that feeder's kind id. inHerd: it counted as part of a herd the last
// time it was checked.
public final class Upkeep {
    public static final Upkeep NONE = new Upkeep(false, false, -1L, "", false);
    // From a save before upkeep was kept. The first settle turns it into NONE or cared for (see FamiliarityCare).
    public static final Upkeep UNKNOWN = new Upkeep(false, false, -2L, "", false);

    private final boolean cared;
    private final boolean ranAway;
    private final long feederDay;
    private final String feeder;
    private final boolean inHerd;

    public Upkeep(boolean cared, boolean ranAway, long feederDay, String feeder, boolean inHerd) {
        this.cared = cared;
        this.ranAway = ranAway;
        this.feederDay = feederDay;
        this.feeder = feeder;
        this.inHerd = inHerd;
    }

    public Upkeep caredFor() {
        return new Upkeep(true, false, feederDay, feeder, inHerd);
    }

    // Named runAway because ranAway() is the record's own accessor.
    public Upkeep runAway() {
        return new Upkeep(false, true, feederDay, feeder, inHerd);
    }

    public Upkeep fedBy(String feederKindId, long day) {
        return new Upkeep(cared, ranAway, day, feederKindId, inHerd);
    }

    public Upkeep withInHerd(boolean inHerd) {
        return new Upkeep(cared, ranAway, feederDay, feeder, inHerd);
    }

    public boolean fedByFeederOn(long day) {
        return feederDay == day;
    }

    public boolean cared() {
        return cared;
    }

    public boolean ranAway() {
        return ranAway;
    }

    public long feederDay() {
        return feederDay;
    }

    public String feeder() {
        return feeder;
    }

    public boolean inHerd() {
        return inHerd;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Upkeep)) {
            return false;
        }
        Upkeep other = (Upkeep) o;
        return cared == other.cared
                && ranAway == other.ranAway
                && feederDay == other.feederDay
                && Objects.equals(feeder, other.feeder)
                && inHerd == other.inHerd;
    }

    @Override
    public int hashCode() {
        return Objects.hash(cared, ranAway, feederDay, feeder, inHerd);
    }

    @Override
    public String toString() {
        return "Upkeep[cared=" + cared + ", ranAway=" + ranAway + ", feederDay=" + feederDay + ", feeder=" + feeder + ", inHerd=" + inHerd + "]";
    }
}
