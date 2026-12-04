package net.modcrafters.minecraft.barnyardromance.core.age;

import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;
import net.modcrafters.minecraft.barnyardromance.api.AgeStage;
import net.modcrafters.minecraft.barnyardromance.core.Constants;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.animal.Species;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.core.data.AnimalStore;

import java.util.Optional;

// An animal's age stage and its death of old age, by core's Aging, as on the newer versions (AgeController there).
public final class AgeController {
    // Its death message is death.attack.barnyard_romance.old_age, the newer versions' message id.
    public static final DamageSource OLD_AGE = new DamageSource("barnyard_romance.old_age").setDamageBypassesArmor().setDamageIsAbsolute();
    private static final int DEATH_CHECK_INTERVAL = 20;

    private AgeController() {
    }

    // Untracked animals and disabled species only know vanilla's baby and adult.
    public static AgeStage stage(EntityAnimal animal) {
        String speciesId = Species.id(animal);
        Optional<AnimalTraits> traits = BarnyardConfig.current().speciesEnabled(speciesId) ? AnimalStore.get(animal) : Optional.<AnimalTraits>empty();
        if (!traits.isPresent()) {
            return animal.isChild() ? AgeStage.BABY : AgeStage.ADULT;
        }
        return stage(animal, traits.get());
    }

    public static AgeStage stage(EntityAnimal animal, AnimalTraits traits) {
        return Aging.stage(animal.isChild(), traits.bornTick(), traits.growthTicks(), animal.world.getTotalWorldTime(),
                BarnyardConfig.current().ageFor(Species.id(animal)));
    }

    // Adult or old.
    public static boolean grown(EntityAnimal animal) {
        AgeStage stage = stage(animal);
        return stage == AgeStage.ADULT || stage == AgeStage.OLD;
    }

    public static boolean allowsLove(EntityAnimal animal) {
        try {
            return stage(animal) != AgeStage.YOUNG;
        } catch (RuntimeException exception) {
            Constants.LOG.error("Failed to check the age of {}, leaving vanilla love in place", Species.id(animal), exception);
            return true;
        }
    }

    public static void serverTick(EntityAnimal animal, World world) {
        if ((world.getTotalWorldTime() + animal.getEntityId()) % DEATH_CHECK_INTERVAL != 0L) {
            return;
        }
        checkDeath(animal, world.getTotalWorldTime());
    }

    // True when the animal died of old age. now is a parameter so scenarios can look far ahead.
    public static boolean checkDeath(EntityAnimal animal, long now) {
        try {
            if (!animal.isEntityAlive() || now < deathAt(animal)) {
                return false;
            }
            animal.attackEntityFrom(OLD_AGE, Float.MAX_VALUE);
            if (animal.isEntityAlive()) {
                animal.setDead();
            }
            return true;
        } catch (RuntimeException exception) {
            Constants.LOG.error("Failed to age {}", Species.id(animal), exception);
            return false;
        }
    }

    public static long deathAt(EntityAnimal animal) {
        BarnyardConfig config = BarnyardConfig.current();
        String speciesId = Species.id(animal);
        if (!config.speciesEnabled(speciesId)) {
            return Long.MAX_VALUE;
        }
        Optional<AnimalTraits> traits = AnimalStore.get(animal);
        if (!traits.isPresent()) {
            return Long.MAX_VALUE;
        }
        long bits = animal.getUniqueID().getMostSignificantBits() ^ animal.getUniqueID().getLeastSignificantBits();
        return Aging.deathAt(traits.get().bornTick(), config.ageFor(speciesId), config.tuning().deathSpread(), Aging.spreadRandom(bits));
    }
}
