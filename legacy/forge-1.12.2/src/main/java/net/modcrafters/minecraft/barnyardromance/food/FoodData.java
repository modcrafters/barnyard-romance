package net.modcrafters.minecraft.barnyardromance.food;

import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.modcrafters.minecraft.barnyardromance.core.Constants;
import net.modcrafters.minecraft.barnyardromance.core.animal.Species;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.food.api.Feed;

import java.nio.file.Path;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

// What each species makes of an item on 1.12.2, by core's FoodRules over the diets, food files and tag table
// (FoodSources), as FoodData does on the newer versions.
public final class FoodData {
    private static volatile FoodSources sources;
    private static final FeedCache<FeedKey> FEEDS = new FeedCache<>();
    private static final Set<String> WARNED = ConcurrentHashMap.newKeySet();

    private FoodData() {
    }

    public static void load(Path configFolder) {
        sources = FoodSources.load(configFolder);
        FEEDS.clear();
        WARNED.clear();
        Constants.LOG.info("Loaded {} diets and {} food files", sources.diets().size(), sources.foods().size());
    }

    public static FoodSources sources() {
        FoodSources loaded = sources;
        if (loaded == null) {
            throw new IllegalStateException("The diets haven't been loaded");
        }
        return loaded;
    }

    public static Optional<Map.Entry<String, Diet>> dietFor(String speciesId) {
        Map<String, Diet> diets = sources().diets();
        String override = BarnyardConfig.current().dietOverride(speciesId);
        if (override != null && !diets.containsKey(override) && WARNED.add(speciesId)) {
            Constants.LOG.warn("{} asks for diet {}, which isn't loaded; using the diet that lists it", speciesId, override);
        }
        return FoodRules.dietFor(speciesId, override, diets);
    }

    public static Feed resolve(EntityAnimal animal, ItemStack stack) {
        if (stack.isEmpty()) {
            return Feed.NOT_FOOD;
        }
        String speciesId = Species.id(animal);
        return FEEDS.get(new FeedKey(speciesId, stack.getItem(), stack.getMetadata()), BarnyardConfig.current(), key -> work(animal, stack, speciesId));
    }

    public static boolean eats(EntityAnimal animal, ItemStack stack) {
        return !stack.isEmpty() && resolve(animal, stack) instanceof Feed.Eaten;
    }

    // Whether a stack is in one of the tag table's tags (tags.json), named without the #.
    public static boolean inTag(String tag, ItemStack stack) {
        return !stack.isEmpty() && new StackFacts(null, stack, sources().tags()).matches(ItemMatch.parse("#" + tag));
    }

    // Something the animal's kind doesn't eat heals the default, at a factor of 1.
    public static float heals(EntityAnimal animal, ItemStack stack, Feed feed) {
        StackFacts facts = new StackFacts(animal, stack, sources().tags());
        if (feed instanceof Feed.Eaten) {
            Feed.Eaten eaten = (Feed.Eaten) feed;
            return FoodHeal.amount(eaten.effects().heal(), facts.nutrition(), eaten.factor(), BarnyardConfig.current().tuning());
        }
        return FoodHeal.amount(Optional.<Double>empty(), facts.nutrition(), 1.0, BarnyardConfig.current().tuning());
    }

    private static Feed work(EntityAnimal animal, ItemStack stack, String speciesId) {
        if (!BarnyardConfig.current().speciesEnabled(speciesId)) {
            return Feed.NOT_FOOD;
        }
        Optional<Map.Entry<String, Diet>> diet = dietFor(speciesId);
        return FoodRules.resolve(speciesId, diet.map(Map.Entry::getKey).orElse(null), diet.map(Map.Entry::getValue).orElse(null),
                sources().foods(), new StackFacts(animal, stack, sources().tags()));
    }

    private static final class FeedKey {
        final String species;
        final Item item;
        final int meta;

        FeedKey(String species, Item item, int meta) {
            this.species = species;
            this.item = item;
            this.meta = meta;
        }

        @Override
        public boolean equals(Object o) {
            if (!(o instanceof FeedKey)) {
                return false;
            }
            FeedKey other = (FeedKey) o;
            return species.equals(other.species) && item == other.item && meta == other.meta;
        }

        @Override
        public int hashCode() {
            return Objects.hash(species, item, meta);
        }
    }
}
