package net.modcrafters.minecraft.barnyardromance.core.config;

import java.util.Objects;

public final class SizeSettings {
    private final double femaleScale;
    private final double maleScale;
    private final double variation;

    public SizeSettings(double femaleScale, double maleScale, double variation) {
        this.femaleScale = femaleScale;
        this.maleScale = maleScale;
        this.variation = variation;
    }

    public double smallest() {
        return femaleScale - variation;
    }

    public double largest() {
        return maleScale + variation;
    }

    public double femaleScale() {
        return femaleScale;
    }

    public double maleScale() {
        return maleScale;
    }

    public double variation() {
        return variation;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof SizeSettings)) {
            return false;
        }
        SizeSettings other = (SizeSettings) o;
        return Double.compare(femaleScale, other.femaleScale) == 0
                && Double.compare(maleScale, other.maleScale) == 0
                && Double.compare(variation, other.variation) == 0;
    }

    @Override
    public int hashCode() {
        return Objects.hash(femaleScale, maleScale, variation);
    }

    @Override
    public String toString() {
        return "SizeSettings[femaleScale=" + femaleScale + ", maleScale=" + maleScale + ", variation=" + variation + "]";
    }
}
