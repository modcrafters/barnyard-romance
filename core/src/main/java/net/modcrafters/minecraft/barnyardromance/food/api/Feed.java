package net.modcrafters.minecraft.barnyardromance.food.api;

import java.util.Objects;

// What happens when an animal is offered an item.
public interface Feed {
    Feed REFUSED = new Refused();
    Feed NOT_FOOD = new NotFood();

    // The animal turns away and the item is kept.
    static final class Refused implements Feed {
        public Refused() {
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof Refused;
        }

        @Override
        public int hashCode() {
            return 0;
        }

        @Override
        public String toString() {
            return "Refused[]";
        }
    }

    static final class NotFood implements Feed {
        public NotFood() {
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof NotFood;
        }

        @Override
        public int hashCode() {
            return 0;
        }

        @Override
        public String toString() {
            return "NotFood[]";
        }
    }

    // `factor` scales the default effects; a food file's own effects use 1.
    static final class Eaten implements Feed {
        private final FoodEffects effects;
        private final double factor;
        private final boolean superfood;

        public Eaten(FoodEffects effects, double factor, boolean superfood) {
            this.effects = effects;
            this.factor = factor;
            this.superfood = superfood;
        }

        public FoodEffects effects() {
            return effects;
        }

        public double factor() {
            return factor;
        }

        public boolean superfood() {
            return superfood;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (!(o instanceof Eaten)) {
                return false;
            }
            Eaten other = (Eaten) o;
            return Objects.equals(effects, other.effects)
                    && Double.compare(factor, other.factor) == 0
                    && superfood == other.superfood;
        }

        @Override
        public int hashCode() {
            return Objects.hash(effects, factor, superfood);
        }

        @Override
        public String toString() {
            return "Eaten[effects=" + effects + ", factor=" + factor + ", superfood=" + superfood + "]";
        }
    }
}
