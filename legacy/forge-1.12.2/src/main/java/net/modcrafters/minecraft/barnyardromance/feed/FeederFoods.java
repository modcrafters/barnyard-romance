package net.modcrafters.minecraft.barnyardromance.feed;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.modcrafters.minecraft.barnyardromance.core.animal.Species;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.food.FoodData;
import net.modcrafters.minecraft.barnyardromance.food.api.Feed;
import net.modcrafters.minecraft.hearthlib.util.ServerScoped;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

// What a feeding block takes, as the newer versions' FeederFoods: any plain food that one of its enabled species eats
// by the mod's diets. Superfoods are for feeding by hand. The food rules read an animal, so each species is asked
// through a sample animal that never joins the world.
public final class FeederFoods {
    // Hoppers offer the same items over and over, so each answer is worked out once, until the config changes.
    private static final Map<Key, Boolean> ANSWERS = ServerScoped.track(new ConcurrentHashMap<>());
    private static volatile Object config;
    private static final Map<World, Map<String, Optional<EntityAnimal>>> SAMPLES = ServerScoped.track(new ConcurrentHashMap<>());

    private FeederFoods() {
    }

    public static boolean accepts(World world, FeederKind kind, ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        BarnyardConfig current = BarnyardConfig.current();
        if (config != current) {
            ANSWERS.clear();
            config = current;
        }
        Key key = new Key(kind, stack.getItem(), stack.getMetadata());
        Boolean known = ANSWERS.get(key);
        if (known != null) {
            return known;
        }
        ItemStack one = stack.copy();
        one.setCount(1);
        boolean answer = work(world, kind, one, current);
        ANSWERS.put(key, answer);
        return answer;
    }

    private static boolean work(World world, FeederKind kind, ItemStack stack, BarnyardConfig config) {
        for (String id : FeederGroups.species(kind)) {
            Optional<EntityAnimal> sample = sample(world, id);
            if (!sample.isPresent() || !config.speciesEnabled(Species.id(sample.get()))) {
                continue;
            }
            Feed feed = FoodData.resolve(sample.get(), stack);
            if (feed instanceof Feed.Eaten && !((Feed.Eaten) feed).superfood()) {
                return true;
            }
        }
        return false;
    }

    // Only ids that are entities on 1.12.2: minecraft:cat isn't one (its ocelot is), and neither is the goat.
    private static Optional<EntityAnimal> sample(World world, String id) {
        return SAMPLES.computeIfAbsent(world, ignored -> new ConcurrentHashMap<>()).computeIfAbsent(id, ignored -> {
            ResourceLocation name = new ResourceLocation(id);
            if (EntityList.getClass(name) == null) {
                return Optional.empty();
            }
            Entity entity = EntityList.createEntityByIDFromName(name, world);
            return entity instanceof EntityAnimal ? Optional.of((EntityAnimal) entity) : Optional.empty();
        });
    }

    private static final class Key {
        final FeederKind kind;
        final Item item;
        final int meta;

        Key(FeederKind kind, Item item, int meta) {
            this.kind = kind;
            this.item = item;
            this.meta = meta;
        }

        @Override
        public boolean equals(Object o) {
            if (!(o instanceof Key)) {
                return false;
            }
            Key other = (Key) o;
            return kind == other.kind && item == other.item && meta == other.meta;
        }

        @Override
        public int hashCode() {
            return Objects.hash(kind, item, meta);
        }
    }
}
