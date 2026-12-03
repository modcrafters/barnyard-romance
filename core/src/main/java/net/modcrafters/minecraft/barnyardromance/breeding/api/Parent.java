package net.modcrafters.minecraft.barnyardromance.breeding.api;

import java.util.Objects;

// What a newborn inherits from one parent: its size, how fast it grew up and its weight.
public final class Parent {
    private final double scale;
    private final int growthTicks;
    private final double weight;

    public Parent(double scale, int growthTicks, double weight) {
        this.scale = scale;
        this.growthTicks = growthTicks;
        this.weight = weight;
    }

    public double scale() {
        return scale;
    }

    public int growthTicks() {
        return growthTicks;
    }

    public double weight() {
        return weight;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Parent)) {
            return false;
        }
        Parent other = (Parent) o;
        return Double.compare(scale, other.scale) == 0
                && growthTicks == other.growthTicks
                && Double.compare(weight, other.weight) == 0;
    }

    @Override
    public int hashCode() {
        return Objects.hash(scale, growthTicks, weight);
    }

    @Override
    public String toString() {
        return "Parent[scale=" + scale + ", growthTicks=" + growthTicks + ", weight=" + weight + "]";
    }
}
