package net.modcrafters.minecraft.barnyardromance.drops;

import net.modcrafters.minecraft.barnyardromance.core.FeaturesRepository;
import net.modcrafters.minecraft.barnyardromance.seasons.api.SeasonsApi;
import net.modcrafters.minecraft.barnyardromance.core.Constants;
import net.modcrafters.minecraft.barnyardromance.core.age.AgeController;
import net.modcrafters.minecraft.barnyardromance.api.AgeStage;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalSex;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.animal.Tracked;
import net.modcrafters.minecraft.barnyardromance.api.Sex;
import net.modcrafters.minecraft.barnyardromance.core.config.SizeSettings;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.modcrafters.minecraft.barnyardromance.api.BarnyardEvents;
import net.modcrafters.minecraft.barnyardromance.api.event.DeathDrop;

import java.util.Optional;
import java.util.function.Consumer;

// Sizes one dropped stack, on death or from shearing: meat by its own curve, sized_drops by vanilla × size; both × sex × age.
public final class ProductDrops {
    public static final TagKey<Item> SIZED_DROPS = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(Constants.MOD_ID, "sized_drops"));

    private ProductDrops() {
    }

    public static ItemStack resize(Animal animal, ItemStack stack, RandomSource random) {
        BarnyardConfig config = BarnyardConfig.current();
        String speciesId = AnimalSex.speciesId(animal);
        Optional<AnimalTraits> tracked = Tracked.traits(animal);
        if (tracked.isEmpty() || stack.isEmpty()) {
            return stack;
        }
        AnimalTraits traits = tracked.get();
        double sexAge = Yield.sexAge(traits.sex(), AgeController.stage(animal, traits) == AgeStage.OLD, config.tuning());
        String itemId = String.valueOf(BuiltInRegistries.ITEM.getKey(stack.getItem()));
        if (MeatDrop.isMeat(itemId)) {
            SizeSettings range = config.defaultSize();
            stack.setCount(MeatDrop.resizedCount(
                    itemId,
                    stack.getCount(),
                    traits.scale(),
                    range.smallest(),
                    range.largest(),
                    sexAge,
                    random.nextDouble(),
                    random.nextDouble()
            ));
        } else if (stack.is(SIZED_DROPS)) {
            SizeSettings size = config.sizeFor(speciesId);
            double base = traits.sex() == Sex.FEMALE ? size.femaleScale() : size.maleScale();
            double amount = stack.getCount() * Yield.size(traits.scale(), base, config.tuning().yieldScaleExponent()) * sexAge;
            stack.setCount(Yield.round(amount, random.nextDouble()));
        }
        return stack;
    }

    // Shorn wool after its size: the season's share (the winter coat in spring, summer, a chill), rounded at random so
    // the average is exact. Call once per shearing's wool: it also remembers a spring shearing.
    public static ItemStack seasonalWool(Animal animal, ItemStack sized, RandomSource random) {
        double factor = FeaturesRepository.get(SeasonsApi.class).shearWool(animal);
        if (factor == 1.0 || sized.isEmpty()) {
            return sized;
        }
        sized.setCount(Yield.round(sized.getCount() * factor, random.nextDouble()));
        return sized;
    }

    // One loot stack from a tracked animal's death: resized, offered to other mods, then spawned in stacks that fit.
    public static void dropSized(Animal animal, ItemStack stack, Consumer<ItemStack> spawn) {
        ItemStack sized = stack;
        try {
            sized = resize(animal, stack, animal.getRandom());
        } catch (RuntimeException exception) {
            Constants.LOG.error("Failed to size a {} drop, leaving it to vanilla", AnimalSex.speciesId(animal), exception);
        }
        if (sized.isEmpty()) {
            return;
        }
        DeathDrop drop = BarnyardEvents.DEATH_DROP.post(new DeathDrop(animal, sized));
        if (drop.isCancelled()) {
            return;
        }
        sized = drop.stack();
        for (int count : DropStacks.sizes(sized.getCount(), sized.getMaxStackSize())) {
            spawn.accept(sized.copyWithCount(count));
        }
    }
}
