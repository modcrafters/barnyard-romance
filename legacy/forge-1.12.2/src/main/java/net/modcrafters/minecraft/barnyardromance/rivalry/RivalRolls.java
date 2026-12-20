package net.modcrafters.minecraft.barnyardromance.rivalry;

import net.minecraft.entity.passive.EntityAnimal;
import net.modcrafters.minecraft.barnyardromance.api.Sex;
import net.modcrafters.minecraft.barnyardromance.core.Constants;
import net.modcrafters.minecraft.barnyardromance.core.age.AgeController;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.animal.Species;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.core.config.Tuning;
import net.modcrafters.minecraft.barnyardromance.core.data.AnimalStore;
import net.modcrafters.minecraft.barnyardromance.familiarity.Familiarity;
import net.modcrafters.minecraft.barnyardromance.familiarity.FamiliarityCare;
import net.modcrafters.minecraft.barnyardromance.seasons.SeasonFactors;
import net.modcrafters.minecraft.hearthlib.path.Reach;
import net.modcrafters.minecraft.hearthlib.util.GameDay;
import net.modcrafters.minecraft.hearthlib.world.WorldClock;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import static net.modcrafters.minecraft.barnyardromance.familiarity.FamiliaritySlices.CARE;
import static net.modcrafters.minecraft.barnyardromance.vigour.VigourSlices.VIGOUR;

// Fights with no female in sight, as the newer versions' RivalRolls: roosters that can reach each other now and then,
// and wild males of other livestock rarely. Each grown male rolls once a day at his own time of day
// (FightRules.rollTime), for every rival with a larger UUID, so each pair rolls once. Only loaded animals roll, and
// missed days are never made up: nobody comes back to dead roosters from fights they couldn't have seen.
public final class RivalRolls {
    private static final int CHECK_TICKS = 20;

    private RivalRolls() {
    }

    public static void tick(EntityAnimal male) {
        if ((male.ticksExisted + male.getEntityId()) % CHECK_TICKS != 0) {
            return;
        }
        try {
            if (due(male, WorldClock.overworld(male.world))) {
                roll(male, male.getRNG().nextDouble());
            }
        } catch (RuntimeException exception) {
            Constants.LOG.error("Failed to roll for a fight between two {}", Species.id(male), exception);
        }
    }

    public static boolean due(EntityAnimal male, long clock) {
        if (!rolling(male).isPresent()) {
            return false;
        }
        // The roll reads his familiarity, so his missed days are settled first. A male in a feeding block's herd may
        // be waiting for the block to settle them; he rolls once it has.
        if (FamiliarityCare.unsettled(male, clock)) {
            return false;
        }
        Optional<AnimalTraits> traits = rolling(male);
        return traits.isPresent()
                && FightRules.due(traits.get().get(VIGOUR).rollDay(), GameDay.of(clock), GameDay.ticksSinceMidnight(clock), FightRules.rollTime(male.getUniqueID()));
    }

    // Rolls today's fights for this male: roll below a pair's chance starts that fight, and at most one starts. The
    // day is used up either way.
    public static void roll(EntityAnimal male, double roll) {
        Optional<AnimalTraits> traits = rolling(male);
        if (!traits.isPresent()) {
            return;
        }
        long today = GameDay.of(WorldClock.overworld(male.world));
        AnimalStore.set(male, traits.get().with(VIGOUR, traits.get().get(VIGOUR).withRollDay(today)));
        if (Fights.fighting(male)) {
            return;
        }
        Tuning tuning = BarnyardConfig.current().tuning();
        boolean rooster = BarnyardConfig.current().eggsFor(Species.id(male)).enabled();
        boolean wild = !Familiarity.ready(traits.get().get(CARE).familiarity());
        long now = male.world.getTotalWorldTime();
        for (EntityAnimal rival : rivals(male, tuning.matingRange())) {
            Optional<AnimalTraits> theirs = AnimalStore.get(rival);
            if (!theirs.isPresent() || Fights.fighting(rival) || Fights.inTruce(male, rival, now)) {
                continue;
            }
            double chance = Math.min(1.0, SeasonFactors.fightFactor(male)
                    * FightRules.randomChance(rooster, wild, !Familiarity.ready(theirs.get().get(CARE).familiarity()), tuning));
            if (roll < chance && Reach.canWalk(male, rival, tuning.matingRange())) {
                Fights.start(male, rival, null);
                return;
            }
        }
    }

    // A tracked, grown male of a species that fights.
    private static Optional<AnimalTraits> rolling(EntityAnimal male) {
        if (male.isChild() || !BarnyardConfig.current().fightsFor(Species.id(male)) || !AgeController.grown(male)) {
            return Optional.empty();
        }
        Optional<AnimalTraits> traits = AnimalStore.get(male);
        return traits.isPresent() && traits.get().sex() == Sex.MALE ? traits : Optional.<AnimalTraits>empty();
    }

    // Grown males of his kind with a larger UUID, closest first.
    private static List<EntityAnimal> rivals(EntityAnimal male, int range) {
        List<EntityAnimal> rivals = new ArrayList<>();
        for (EntityAnimal other : male.world.getEntitiesWithinAABB(male.getClass(), male.getEntityBoundingBox().grow(range))) {
            if (other != male && other.getClass() == male.getClass() && other.isEntityAlive() && !other.isChild()
                    && male.getUniqueID().compareTo(other.getUniqueID()) < 0 && other.getDistanceSq(male) <= (double) range * range
                    && rolling(other).isPresent()) {
                rivals.add(other);
            }
        }
        rivals.sort(Comparator.comparingDouble(other -> other.getDistanceSq(male)));
        return rivals;
    }
}
