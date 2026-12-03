package net.modcrafters.minecraft.barnyardromance.food;

import net.modcrafters.minecraft.hearthlib.util.Jdk;

import java.util.List;
import java.util.Objects;

// Foods a diet eats, and how much of the default effects they give.
public final class DietEntry {
    private final List<ItemMatch> items;
    private final double factor;

    public DietEntry(List<ItemMatch> items, double factor) {
        items = Jdk.copyOf(items);
        this.items = items;
        this.factor = factor;
    }

    public List<ItemMatch> items() {
        return items;
    }

    public double factor() {
        return factor;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof DietEntry)) {
            return false;
        }
        DietEntry other = (DietEntry) o;
        return Objects.equals(items, other.items) && Double.compare(factor, other.factor) == 0;
    }

    @Override
    public int hashCode() {
        return Objects.hash(items, factor);
    }

    @Override
    public String toString() {
        return "DietEntry[items=" + items + ", factor=" + factor + "]";
    }
}
