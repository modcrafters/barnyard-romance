package net.modcrafters.minecraft.barnyardromance.rivalry;

import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.function.DoubleSupplier;
import java.util.function.Predicate;

// Who gets a female in love. The males who could have her are walked closest first, two at a time: in a species that
// fights, each pair rolls, and a pair that fights is out of it while the walk goes on to the next two. The first male
// left alone, or the closer of a pair that doesn't fight, mates with her. So with three, two fight and the third gets
// her; with four, two pairs may fight and nobody does, for now.
public final class CourtshipRules {
    private CourtshipRules() {
    }

    public static final class Pair<T> {
        private final T a;
        private final T b;

        public Pair(T a, T b) {
            this.a = a;
            this.b = b;
        }

        public T a() {
            return a;
        }

        public T b() {
            return b;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (!(o instanceof Pair)) {
                return false;
            }
            Pair<?> other = (Pair<?>) o;
            return Objects.equals(a, other.a) && Objects.equals(b, other.b);
        }

        @Override
        public int hashCode() {
            return Objects.hash(a, b);
        }

        @Override
        public String toString() {
            return "Pair[a=" + a + ", b=" + b + "]";
        }
    }

    // rolled is true when a pair rolled for a fight, which happens once per love.
    public static final class Outcome<T> {
        private final @Nullable T mate;
        private final List<Pair<T>> fights;
        private final boolean rolled;

        public Outcome(@Nullable T mate, List<Pair<T>> fights, boolean rolled) {
            this.mate = mate;
            this.fights = fights;
            this.rolled = rolled;
        }

        public @Nullable T mate() {
            return mate;
        }

        public List<Pair<T>> fights() {
            return fights;
        }

        public boolean rolled() {
            return rolled;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (!(o instanceof Outcome)) {
                return false;
            }
            Outcome<?> other = (Outcome<?>) o;
            return Objects.equals(mate, other.mate) && Objects.equals(fights, other.fights) && rolled == other.rolled;
        }

        @Override
        public int hashCode() {
            return Objects.hash(mate, fights, rolled);
        }

        @Override
        public String toString() {
            return "Outcome[mate=" + mate + ", fights=" + fights + ", rolled=" + rolled + "]";
        }
    }

    // reachable is a path search, so it's only asked about each male as the walk gets to him, and never past the mate.
    public static <T> Outcome<T> decide(List<T> closestFirst, Predicate<T> reachable, boolean speciesFights, DoubleSupplier roll, double fightChance) {
        Iterator<T> males = closestFirst.stream().filter(reachable).iterator();
        List<Pair<T>> fights = new ArrayList<>();
        boolean rolled = false;
        while (males.hasNext()) {
            T first = males.next();
            if (!speciesFights || !males.hasNext()) {
                return new Outcome<>(first, fights, rolled);
            }
            T second = males.next();
            rolled = true;
            if (roll.getAsDouble() >= fightChance) {
                return new Outcome<>(first, fights, true);
            }
            fights.add(new Pair<>(first, second));
        }
        return new Outcome<>(null, fights, rolled);
    }
}
