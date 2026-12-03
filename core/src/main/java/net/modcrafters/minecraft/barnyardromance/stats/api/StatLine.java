package net.modcrafters.minecraft.barnyardromance.stats.api;

import net.modcrafters.minecraft.hearthlib.text.Text;

import java.util.Objects;

// fill is how full the line's bar is, from 0 to 1, for familiarity, growth, weight, health, fertility, vigour and
// pregnancy; 0 for the other kinds.
public final class StatLine {
    private final StatKind kind;
    private final Text text;
    private final double fill;

    public StatLine(StatKind kind, Text text, double fill) {
        this.kind = kind;
        this.text = text;
        this.fill = fill;
    }

    public static StatLine of(StatKind kind, Text text) {
        return new StatLine(kind, text, 0.0);
    }

    public StatKind kind() {
        return kind;
    }

    public Text text() {
        return text;
    }

    public double fill() {
        return fill;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof StatLine)) {
            return false;
        }
        StatLine other = (StatLine) o;
        return Objects.equals(kind, other.kind)
                && Objects.equals(text, other.text)
                && Double.compare(fill, other.fill) == 0;
    }

    @Override
    public int hashCode() {
        return Objects.hash(kind, text, fill);
    }

    @Override
    public String toString() {
        return "StatLine[kind=" + kind + ", text=" + text + ", fill=" + fill + "]";
    }
}
