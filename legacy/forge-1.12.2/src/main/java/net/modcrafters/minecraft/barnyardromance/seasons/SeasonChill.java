package net.modcrafters.minecraft.barnyardromance.seasons;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.core.data.AnimalStore;
import net.modcrafters.minecraft.barnyardromance.core.data.Tracked;
import net.modcrafters.minecraft.barnyardromance.shear.ShearActions;
import net.modcrafters.minecraft.hearthlib.season.SubSeason;
import net.modcrafters.minecraft.hearthlib.warmth.Warmth;

import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.UUID;

import static net.modcrafters.minecraft.barnyardromance.seasons.SeasonSlices.SEASONS;

// The chill, as on the newer versions: what a birth or a shearing in the cold in winter does, and, each tick, the
// slowness and slower growth of a Chilled animal, the faster growth of a Summer-born baby, and the end of a shearing
// chill once the wool is back. The slowness isn't saved: it's put on while seasons apply to the animal and taken off
// when they don't, so the animal keeps its chill for when they come back.
public final class SeasonChill {
    private static final UUID SLOWNESS = UUID.nameUUIDFromBytes("barnyard_romance:chilled_speed".getBytes(StandardCharsets.UTF_8));

    private SeasonChill() {
    }

    // A young one the mod bore or hatched, at the place it was born; baby is false for a chick that hatched grown. Babies
    // that spawn in the wild never come here.
    public static void born(EntityAnimal young, BlockPos at, boolean baby) {
        Optional<SubSeason> season = SeasonFactors.seasonAt(young, at);
        Optional<AnimalTraits> traits = Tracked.traits(young);
        if (season.isPresent() && traits.isPresent()) {
            AnimalStore.set(young, traits.get().with(SEASONS, SeasonRules.born(traits.get().get(SEASONS), season.get(), baby,
                    () -> Warmth.isWarm(young.world, at), young.world.getTotalWorldTime(), BarnyardConfig.current().seasons())));
        }
    }

    // After any shearing the mod counts.
    public static void afterShearing(EntityAnimal animal) {
        Optional<SubSeason> season = SeasonFactors.seasonAt(animal);
        Optional<AnimalTraits> traits = Tracked.traits(animal);
        if (season.isPresent() && traits.isPresent() && ShearActions.tracksShearing(animal)) {
            AnimalStore.set(animal, traits.get().with(SEASONS, SeasonRules.sheared(traits.get().get(SEASONS), season.get(),
                    () -> Warmth.isWarm(animal.world, new BlockPos(animal)), animal.world.getTotalWorldTime(), BarnyardConfig.current().seasons())));
        }
    }

    public static void serverTick(EntityAnimal animal) {
        Optional<AnimalTraits> traits = SeasonFactors.appliesTo(animal) ? Tracked.traits(animal) : Optional.<AnimalTraits>empty();
        if (!traits.isPresent()) {
            slow(animal, 1.0);
            return;
        }
        SeasonState before = traits.get().get(SEASONS);
        SeasonState state = before;
        if (state.shornThisSpring()) {
            state = SeasonRules.springOver(state, SeasonFactors.seasonAt(animal));
        }
        boolean chills = BarnyardConfig.current().seasons().chill();
        if (chills && state.chill().cause() == SeasonState.Cause.SHEARING && ShearActions.readyForShearing(animal, new ItemStack(Items.SHEARS))) {
            state = state.withChill(SeasonState.Chill.NONE);
        }
        if (state != before) {
            AnimalStore.set(animal, traits.get().with(SEASONS, state));
        }
        slow(animal, chills && state.chilled() ? BarnyardConfig.current().seasons().chilledSpeed() : 1.0);
        grow(animal);
    }

    // Vanilla ages the baby later in this tick, and is left to take the last step to grown itself.
    private static void grow(EntityAnimal animal) {
        double factor = animal.isChild() ? SeasonFactors.growthFactor(animal) : 1.0;
        if (factor == 1.0) {
            return;
        }
        int step = SeasonRules.ageStep(animal.world.getTotalWorldTime(), factor);
        if (step != 0) {
            animal.setGrowingAge(Math.min(-1, animal.getGrowingAge() + step));
        }
    }

    private static void slow(EntityAnimal animal, double factor) {
        IAttributeInstance speed = animal.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED);
        if (speed == null) {
            return;
        }
        AttributeModifier current = speed.getModifier(SLOWNESS);
        if (current == null ? factor == 1.0 : current.getAmount() == factor - 1.0) {
            return;
        }
        speed.removeModifier(SLOWNESS);
        if (factor != 1.0) {
            speed.applyModifier(new AttributeModifier(SLOWNESS, "barnyard_romance:chilled_speed", factor - 1.0, 2).setSaved(false));
        }
    }
}
