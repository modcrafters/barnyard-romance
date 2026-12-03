package net.modcrafters.minecraft.barnyardromance.herd;

import net.modcrafters.minecraft.hearthlib.text.Text;

import java.util.Objects;

public final class HerdTool {
    private final Kind kind;
    private final Change change;
    private final int percent;

    public HerdTool(Kind kind, Change change, int percent) {
        this.kind = kind;
        this.change = change;
        this.percent = percent;
    }

    public enum Kind {
        INFO,
        FAMILIARITY,
        PREGNANCY
    }

    public enum Change {
        INSPECT,
        UP,
        DOWN,
        SET
    }

    public static HerdTool info() {
        return new HerdTool(Kind.INFO, Change.INSPECT, 0);
    }

    public static HerdTool familiarity(int direction) {
        return new HerdTool(Kind.FAMILIARITY, direction < 0 ? Change.DOWN : Change.UP, 0);
    }

    public static HerdTool familiaritySet(int percent) {
        return new HerdTool(Kind.FAMILIARITY, Change.SET, percent);
    }

    public static HerdTool pregnancy(int direction) {
        return new HerdTool(Kind.PREGNANCY, direction < 0 ? Change.DOWN : Change.UP, 0);
    }

    public static HerdTool pregnancySet(int percent) {
        return new HerdTool(Kind.PREGNANCY, Change.SET, percent);
    }

    public boolean sets() {
        return change == Change.SET;
    }

    public boolean inspects() {
        return change == Change.INSPECT;
    }

    public int direction() {
        return change == Change.DOWN ? -1 : 1;
    }

    public Text label() {
        if (kind == Kind.INFO) {
            return Text.of("item.barnyard_romance.herd_stick.inspect");
        }
        if (kind == Kind.FAMILIARITY) {
            switch (change) {
                case SET:
                    return Text.of("item.barnyard_romance.herd_stick.familiarity_set", percent);
                case DOWN:
                    return Text.of("item.barnyard_romance.herd_stick.familiarity_down");
                default:
                    return Text.of("item.barnyard_romance.herd_stick.familiarity_up");
            }
        }
        switch (change) {
            case SET:
                return Text.of("item.barnyard_romance.herd_stick.pregnancy_set", percent);
            case DOWN:
                return Text.of("item.barnyard_romance.herd_stick.pregnancy_down");
            default:
                return Text.of("item.barnyard_romance.herd_stick.pregnancy_up");
        }
    }

    public Kind kind() {
        return kind;
    }

    public Change change() {
        return change;
    }

    public int percent() {
        return percent;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof HerdTool)) {
            return false;
        }
        HerdTool other = (HerdTool) o;
        return Objects.equals(kind, other.kind) && Objects.equals(change, other.change) && percent == other.percent;
    }

    @Override
    public int hashCode() {
        return Objects.hash(kind, change, percent);
    }

    @Override
    public String toString() {
        return "HerdTool[kind=" + kind + ", change=" + change + ", percent=" + percent + "]";
    }
}
