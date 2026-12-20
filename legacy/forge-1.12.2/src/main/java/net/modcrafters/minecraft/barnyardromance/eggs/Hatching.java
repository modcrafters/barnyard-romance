package net.modcrafters.minecraft.barnyardromance.eggs;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.modcrafters.minecraft.barnyardromance.advancement.BarnyardAdvancements;
import net.modcrafters.minecraft.barnyardromance.api.Sex;
import net.modcrafters.minecraft.barnyardromance.breeding.OffspringRules;
import net.modcrafters.minecraft.barnyardromance.breeding.ScaleRoll;
import net.modcrafters.minecraft.barnyardromance.breeding.SexRoll;
import net.modcrafters.minecraft.barnyardromance.breeding.api.Parent;
import net.modcrafters.minecraft.barnyardromance.core.Constants;
import net.modcrafters.minecraft.barnyardromance.herd.HerdBooks;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.animal.Lineage;
import net.modcrafters.minecraft.barnyardromance.core.animal.SizeRanges;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.core.config.SizeSettings;
import net.modcrafters.minecraft.barnyardromance.core.data.AnimalStore;
import net.modcrafters.minecraft.barnyardromance.familiarity.Familiarity;
import net.modcrafters.minecraft.barnyardromance.seasons.SeasonChill;
import net.modcrafters.minecraft.hearthlib.util.Jdk;

import java.util.Collections;
import java.util.Optional;

import static net.modcrafters.minecraft.barnyardromance.familiarity.FamiliaritySlices.CARE;

// Chicks from eggs, as on the newer versions. One hatched in a nesting box inherits from both parents like a calf; one
// from a wild egg is rolled like an animal met in the wild; a thrown one is made by ThrownEggs. Either way it gets a
// baby's age and a place to stand. A box chick that hatched while nobody was near is born at hatchedAt and has grown
// since.
public final class Hatching {
    private Hatching() {
    }

    public static Optional<EntityAnimal> hatch(World world, EggData data, double x, double y, double z, long hatchedAt) {
        try {
            Optional<EntityAnimal> created = create(world, data.species());
            if (!created.isPresent()) {
                Constants.LOG.warn("Couldn't hatch a {} egg: there is no such animal", data.species());
                return Optional.empty();
            }
            EntityAnimal chick = created.get();
            long bornTick = Math.min(hatchedAt, world.getTotalWorldTime());
            BarnyardConfig config = BarnyardConfig.current();
            // The parents' scales are moved from the range the egg was laid in to the one the chick is sized in.
            SizeSettings current = config.sizeFor(data.species());
            SizeSettings laidIn = SizeRanges.orCurrent(data.sizeRange(), data.species());
            double nutrition = Jdk.clamp(data.motherFamiliarity(), 0.0, 1.0);
            AnimalTraits traits = OffspringRules.traits(
                    SexRoll.roll(chick.getRNG().nextDouble(), config.femaleRatio()),
                    current,
                    new Parent(SizeRanges.rescale(Sex.FEMALE, data.motherScale(), laidIn, current), data.motherGrowth(), data.motherWeight()),
                    new Parent(SizeRanges.rescale(Sex.MALE, data.fatherScale(), laidIn, current), data.fatherGrowth(), data.fatherWeight()),
                    nutrition,
                    chick.getRNG()::nextDouble,
                    bornTick,
                    new Lineage(data.mother(), data.father())
            ).with(CARE, Familiarity.newborn(nutrition));
            traits = SizeRanges.settled(traits, current);
            AnimalStore.set(chick, traits);
            place(chick, (int) Math.max(0L, traits.growthTicks() - (world.getTotalWorldTime() - bornTick)), x, y, z);
            if (!world.spawnEntity(chick)) {
                Constants.LOG.warn("Couldn't hatch a {} egg: the world refused the chick", data.species());
                return Optional.empty();
            }
            SeasonChill.born(chick, new BlockPos(chick), chick.isChild());
            HerdBooks.born(world, data.mother(), Collections.singletonList(chick));
            BarnyardAdvancements.hatched(world, chick, new Lineage(data.mother(), data.father()));
            return Optional.of(chick);
        } catch (RuntimeException exception) {
            Constants.LOG.error("Failed to hatch a {} egg", data.species(), exception);
            return Optional.empty();
        }
    }

    // A wild egg's chick is like one met in the wild: a wild size and no parents.
    public static Optional<EntityAnimal> hatchWild(World world, WildEgg egg, double x, double y, double z, long hatchedAt) {
        try {
            Optional<EntityAnimal> created = create(world, egg.species());
            if (!created.isPresent()) {
                Constants.LOG.warn("Couldn't hatch a wild {} egg: there is no such animal", egg.species());
                return Optional.empty();
            }
            EntityAnimal chick = created.get();
            long bornTick = Math.min(hatchedAt, world.getTotalWorldTime());
            BarnyardConfig config = BarnyardConfig.current();
            Sex sex = SexRoll.roll(chick.getRNG().nextDouble(), config.femaleRatio());
            SizeSettings size = config.sizeFor(egg.species());
            AnimalTraits traits = AnimalTraits.of(sex, ScaleRoll.rollWild(sex, size, chick.getRNG().nextDouble()))
                    .withBornTick(bornTick).withSizeRange(size);
            AnimalStore.set(chick, traits);
            place(chick, (int) Math.max(0L, traits.growthTicks() - (world.getTotalWorldTime() - bornTick)), x, y, z);
            if (!world.spawnEntity(chick)) {
                Constants.LOG.warn("Couldn't hatch a wild {} egg: the world refused the chick", egg.species());
                return Optional.empty();
            }
            SeasonChill.born(chick, new BlockPos(chick), chick.isChild());
            BarnyardAdvancements.hatched(world, chick, null);
            return Optional.of(chick);
        } catch (RuntimeException exception) {
            Constants.LOG.error("Failed to hatch a wild {} egg", egg.species(), exception);
            return Optional.empty();
        }
    }

    static Optional<EntityAnimal> create(World world, String species) {
        Entity entity = EntityList.createEntityByIDFromName(new ResourceLocation(species), world);
        return entity instanceof EntityAnimal ? Optional.of((EntityAnimal) entity) : Optional.empty();
    }

    // growthTicks is how long the chick has left to grow; 0 hatches it grown.
    static void place(EntityAnimal chick, int growthTicks, double x, double y, double z) {
        chick.setGrowingAge(-growthTicks);
        chick.setLocationAndAngles(x, y, z, chick.getRNG().nextFloat() * 360.0F, 0.0F);
    }
}
