package net.modcrafters.minecraft.barnyardromance.pregnancy;

import net.minecraft.entity.passive.EntityAnimal;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.BabyEntitySpawnEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.modcrafters.minecraft.barnyardromance.familiarity.FamiliarityActions;
import net.modcrafters.minecraft.barnyardromance.rivalry.Courtship;
import net.modcrafters.minecraft.barnyardromance.rivalry.FightTask;

// Where breeding meets the game: the mating task swap, an animal's breeding tick, and breeding by other mods' tasks.
public final class PregnancyEvents {
    private PregnancyEvents() {
    }

    @SubscribeEvent
    public static void joined(EntityJoinWorldEvent event) {
        if (!event.getWorld().isRemote && event.getEntity() instanceof EntityAnimal) {
            MateTask.swap((EntityAnimal) event.getEntity());
            FightTask.add((EntityAnimal) event.getEntity());
        }
    }

    // Each server tick of a tracked animal, from TraitEvents.
    public static void serverTick(EntityAnimal animal) {
        PregnancyController.catchUp(animal);
        // Love the mod's rules don't allow (an unfamiliar, young or pregnant animal, a male, a hen), from wherever it
        // came, ends at once; a male chosen by Courtship is in love for her.
        if (animal.isInLove() && !FamiliarityActions.allowsLove(animal) && !Courtship.isChosen(animal)) {
            animal.resetInLove();
        }
        PregnancyHearts.serverTick(animal);
        BreedingStatus.serverTick(animal);
        Courtship.tick(animal);
    }

    // Another mod's breeding task (or a vanilla one the swap missed) gets the mod's rules too: a tracked pair's mating
    // becomes a pregnancy, and the vanilla birth is cancelled. Vanilla then rests the pair.
    @SubscribeEvent
    public static void babySpawned(BabyEntitySpawnEvent event) {
        if (Litter.conceiving() || MateTask.breeding() || event.isCanceled()
                || !(event.getParentA() instanceof EntityAnimal) || !(event.getParentB() instanceof EntityAnimal)
                || event.getParentA().world.isRemote) {
            return;
        }
        EntityAnimal self = (EntityAnimal) event.getParentA();
        EntityAnimal partner = (EntityAnimal) event.getParentB();
        Courtship.mated(self, partner);
        if (PregnancyController.replaceBirth(self, partner, false)) {
            event.setCanceled(true);
            return;
        }
        VanillaBirth.born(self, partner, event.getChild());
    }
}
