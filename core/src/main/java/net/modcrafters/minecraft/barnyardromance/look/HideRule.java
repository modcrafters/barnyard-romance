package net.modcrafters.minecraft.barnyardromance.look;

import net.modcrafters.minecraft.hearthlib.util.Jdk;

import java.util.List;
import java.util.Objects;

// A vanilla horn to hide: the whole part at path when size is null, else that part's cubes of this size (and from, if set).
public final class HideRule {
    private final List<String> path;
    private final Xyz size;
    private final Xyz from;

    public HideRule(List<String> path, Xyz size, Xyz from) {
        path = Jdk.copyOf(path);
        this.path = path;
        this.size = size;
        this.from = from;
    }

    public List<String> path() {
        return path;
    }

    public Xyz size() {
        return size;
    }

    public Xyz from() {
        return from;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof HideRule)) {
            return false;
        }
        HideRule other = (HideRule) o;
        return Objects.equals(path, other.path) && Objects.equals(size, other.size) && Objects.equals(from, other.from);
    }

    @Override
    public int hashCode() {
        return Objects.hash(path, size, from);
    }

    @Override
    public String toString() {
        return "HideRule[path=" + path + ", size=" + size + ", from=" + from + "]";
    }
}
