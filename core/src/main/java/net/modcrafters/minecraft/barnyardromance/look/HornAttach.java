package net.modcrafters.minecraft.barnyardromance.look;

import net.modcrafters.minecraft.hearthlib.util.Jdk;

import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;

// One place a horn file can hang its horns: a part path from the model's root, and an offset from that part in
// pixels. A file lists several, and the first part the model has wins, so one file covers vanilla's model and a
// resource pack's replacement (Fresh Animations draws its head as body/EMF_body/EMF_head2).
public final class HornAttach {
    private final List<String> path;
    private final Xyz offset;

    public HornAttach(List<String> path, Xyz offset) {
        path = Jdk.copyOf(path);
        this.path = path;
        this.offset = offset;
    }

    // null when the model has none of the parts.
    public static HornAttach first(List<HornAttach> candidates, Predicate<List<String>> has) {
        for (HornAttach candidate : candidates) {
            if (has.test(candidate.path())) {
                return candidate;
            }
        }
        return null;
    }

    // For warnings: "body/EMF_body/EMF_head2, head".
    public static String paths(List<HornAttach> candidates) {
        return String.join(", ", Jdk.toList(candidates.stream().map(candidate -> String.join("/", candidate.path()))));
    }

    public List<String> path() {
        return path;
    }

    public Xyz offset() {
        return offset;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof HornAttach)) {
            return false;
        }
        HornAttach other = (HornAttach) o;
        return Objects.equals(path, other.path) && Objects.equals(offset, other.offset);
    }

    @Override
    public int hashCode() {
        return Objects.hash(path, offset);
    }

    @Override
    public String toString() {
        return "HornAttach[path=" + path + ", offset=" + offset + "]";
    }
}
