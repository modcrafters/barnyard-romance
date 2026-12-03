package net.modcrafters.minecraft.barnyardromance.food;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Predicate;

// Carries group tags (like contains_meat) through the recipe graph: if sugar is anywhere in a food's recipe tree, it is sweet.
public final class FoodScan {
    private static final String GROUP_PREFIX = "barnyard_romance:contains_";

    private FoodScan() {
    }

    // One recipe: each ingredient is the set of items it accepts.
    public static final class ScanRecipe {
        private final String id;
        private final String type;
        private final String result;
        private final List<Set<String>> ingredients;

        public ScanRecipe(String id, String type, String result, List<Set<String>> ingredients) {
            this.id = id;
            this.type = type;
            this.result = result;
            this.ingredients = ingredients;
        }

        public String id() {
            return id;
        }

        public String type() {
            return type;
        }

        public String result() {
            return result;
        }

        public List<Set<String>> ingredients() {
            return ingredients;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (!(o instanceof ScanRecipe)) {
                return false;
            }
            ScanRecipe other = (ScanRecipe) o;
            return Objects.equals(id, other.id)
                    && Objects.equals(type, other.type)
                    && Objects.equals(result, other.result)
                    && Objects.equals(ingredients, other.ingredients);
        }

        @Override
        public int hashCode() {
            return Objects.hash(id, type, result, ingredients);
        }

        @Override
        public String toString() {
            return "ScanRecipe[id=" + id + ", type=" + type + ", result=" + result
                    + ", ingredients=" + ingredients + "]";
        }
    }

    // The food items each group gained, and the recipe that first put each item in a group.
    public static final class ScanResult {
        private final Map<String, SortedSet<String>> added;
        private final Map<String, String> because;

        public ScanResult(Map<String, SortedSet<String>> added, Map<String, String> because) {
            this.added = added;
            this.because = because;
        }

        public Map<String, SortedSet<String>> added() {
            return added;
        }

        public Map<String, String> because() {
            return because;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (!(o instanceof ScanResult)) {
                return false;
            }
            ScanResult other = (ScanResult) o;
            return Objects.equals(added, other.added) && Objects.equals(because, other.because);
        }

        @Override
        public int hashCode() {
            return Objects.hash(added, because);
        }

        @Override
        public String toString() {
            return "ScanResult[added=" + added + ", because=" + because + "]";
        }
    }

    // The groups to scan: every tag a diet refuses, plus our own contains_* tags a diet eats (like contains_fish).
    public static SortedSet<String> groupTags(Collection<Diet> diets) {
        SortedSet<String> groups = new TreeSet<>();
        for (Diet diet : diets) {
            for (ItemMatch refused : diet.refuses()) {
                if (refused.tag()) {
                    groups.add(refused.id());
                }
            }
            for (DietEntry entry : diet.eats()) {
                for (ItemMatch eaten : entry.items()) {
                    if (eaten.tag() && eaten.id().startsWith(GROUP_PREFIX)) {
                        groups.add(eaten.id());
                    }
                }
            }
        }
        return groups;
    }

    // An ingredient carries a group only when every item it accepts is in it; any one recipe is enough.
    public static ScanResult run(List<ScanRecipe> recipes, Map<String, Set<String>> groups, Predicate<String> food) {
        Map<String, Set<String>> members = new HashMap<>();
        groups.forEach((group, items) -> members.put(group, new HashSet<>(items)));
        Map<String, String> because = new LinkedHashMap<>();
        boolean changed = true;
        while (changed) {
            changed = false;
            for (ScanRecipe recipe : recipes) {
                for (Set<String> group : members.values()) {
                    if (!group.contains(recipe.result()) && carries(recipe, group)) {
                        group.add(recipe.result());
                        because.putIfAbsent(recipe.result(), recipe.id());
                        changed = true;
                    }
                }
            }
        }
        Map<String, SortedSet<String>> added = new TreeMap<>();
        Map<String, String> reasons = new TreeMap<>();
        members.forEach((group, items) -> {
            SortedSet<String> found = new TreeSet<>();
            for (String item : items) {
                if (!groups.get(group).contains(item) && food.test(item)) {
                    found.add(item);
                    reasons.put(item, because.get(item));
                }
            }
            added.put(group, found);
        });
        return new ScanResult(added, reasons);
    }

    private static boolean carries(ScanRecipe recipe, Set<String> group) {
        for (Set<String> ingredient : recipe.ingredients()) {
            if (!ingredient.isEmpty() && group.containsAll(ingredient)) {
                return true;
            }
        }
        return false;
    }
}
