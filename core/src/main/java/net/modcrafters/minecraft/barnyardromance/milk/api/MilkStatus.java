package net.modcrafters.minecraft.barnyardromance.milk.api;

import java.util.Objects;

// What the herd book and the card show about a female's milk: still nursing, ticks until it dries up, and milkings left today.
public final class MilkStatus {
    private final boolean nursing;
    private final long ticksLeft;
    private final int left;
    private final int perDay;

    public MilkStatus(boolean nursing, long ticksLeft, int left, int perDay) {
        this.nursing = nursing;
        this.ticksLeft = ticksLeft;
        this.left = left;
        this.perDay = perDay;
    }

    public boolean nursing() {
        return nursing;
    }

    public long ticksLeft() {
        return ticksLeft;
    }

    public int left() {
        return left;
    }

    public int perDay() {
        return perDay;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof MilkStatus)) {
            return false;
        }
        MilkStatus other = (MilkStatus) o;
        return nursing == other.nursing && ticksLeft == other.ticksLeft && left == other.left && perDay == other.perDay;
    }

    @Override
    public int hashCode() {
        return Objects.hash(nursing, ticksLeft, left, perDay);
    }

    @Override
    public String toString() {
        return "MilkStatus[nursing=" + nursing + ", ticksLeft=" + ticksLeft + ", left=" + left + ", perDay=" + perDay + "]";
    }
}
