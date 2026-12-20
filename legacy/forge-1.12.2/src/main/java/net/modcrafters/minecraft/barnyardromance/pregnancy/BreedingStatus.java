package net.modcrafters.minecraft.barnyardromance.pregnancy;

import net.minecraft.entity.passive.EntityAnimal;
import net.modcrafters.minecraft.barnyardromance.core.Constants;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.data.AnimalStore;
import net.modcrafters.minecraft.barnyardromance.core.data.Tracked;

import java.util.Optional;

import static net.modcrafters.minecraft.barnyardromance.pregnancy.PregnancySlices.BREEDING;

// Mirrors love mode and the breeding rest into the synced traits so the stat card can show them. The newer versions
// catch every change as it happens; 1.12.2 has no hook in setInLove or resetInLove, so the animal is looked at every
// tick (love and rest count down a tick at a time, so each stays the same tick to tick until it changes).
public final class BreedingStatus {
    private static boolean warned;

    private BreedingStatus() {
    }

    public static void serverTick(EntityAnimal animal) {
        long now = animal.world.getTotalWorldTime();
        update(animal, traits -> {
            BreedingState breeding = traits.get(BREEDING);
            long love = animal.inLove > 0 ? now + animal.inLove : -1L;
            long cooldown = animal.getGrowingAge() > 0 ? now + animal.getGrowingAge() : breeding.cooldownUntil();
            if ((love < 0L ? breeding.loveUntil() < 0L : breeding.loveUntil() == love) && breeding.cooldownUntil() == cooldown) {
                return traits;
            }
            return traits.with(BREEDING, breeding.withLove(love).withCooldown(cooldown));
        });
    }

    // Called after a mating has set the parent's age to its breeding rest.
    public static void resting(EntityAnimal animal) {
        long now = animal.world.getTotalWorldTime();
        update(animal, traits -> traits.with(BREEDING,
                traits.get(BREEDING).withLove(-1L).withCooldown(now + Math.max(0, animal.getGrowingAge()))));
    }

    private static void update(EntityAnimal animal, java.util.function.UnaryOperator<AnimalTraits> change) {
        try {
            if (animal.world.isRemote) {
                return;
            }
            // An untracked animal's saved traits are left as they were.
            Optional<AnimalTraits> traits = Tracked.traits(animal);
            if (!traits.isPresent()) {
                return;
            }
            AnimalTraits next = change.apply(traits.get());
            if (!next.equals(traits.get())) {
                AnimalStore.set(animal, next);
            }
        } catch (RuntimeException exception) {
            if (!warned) {
                warned = true;
                Constants.LOG.error("Failed to record love or rest, the stat card may be out of date", exception);
            }
        }
    }
}
