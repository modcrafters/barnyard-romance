package net.modcrafters.minecraft.barnyardromance.familiarity.api;

import java.util.Objects;

// One day of an animal's upkeep (see DailyUpkeep): its familiarity after the day, the hunger damage the day dealt,
// whether it ran away, and whether it still counts as cared for.
public final class UpkeepOutcome {
    private final double familiarity;
    private final float damage;
    private final boolean escapes;
    private final boolean cared;

    public UpkeepOutcome(double familiarity, float damage, boolean escapes, boolean cared) {
        this.familiarity = familiarity;
        this.damage = damage;
        this.escapes = escapes;
        this.cared = cared;
    }

    public double familiarity() {
        return familiarity;
    }

    public float damage() {
        return damage;
    }

    public boolean escapes() {
        return escapes;
    }

    public boolean cared() {
        return cared;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof UpkeepOutcome)) {
            return false;
        }
        UpkeepOutcome other = (UpkeepOutcome) o;
        return Double.compare(familiarity, other.familiarity) == 0
                && Float.compare(damage, other.damage) == 0
                && escapes == other.escapes
                && cared == other.cared;
    }

    @Override
    public int hashCode() {
        return Objects.hash(familiarity, damage, escapes, cared);
    }

    @Override
    public String toString() {
        return "UpkeepOutcome[familiarity=" + familiarity + ", damage=" + damage + ", escapes=" + escapes + ", cared=" + cared + "]";
    }
}
