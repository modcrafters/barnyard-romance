package net.modcrafters.minecraft.barnyardromance.familiarity;

import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.util.EnumActionResult;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.AnimalTameEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

// Familiarity's hooks into 1.12.2: a right click on an animal (FamiliarityActions; vanilla's handling is skipped when
// it takes the click), any taming (the taming grace), and the AI swaps when an animal joins a world (PetTasks). The
// daily settle runs from TraitEvents' tick, after the animal's traits are in place.
public final class FamiliarityEvents {
    private FamiliarityEvents() {
    }

    @SubscribeEvent
    public static void interact(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof EntityAnimal)) {
            return;
        }
        if (FamiliarityActions.interact((EntityAnimal) event.getTarget(), event.getEntityPlayer(), event.getHand())) {
            event.setCanceled(true);
            event.setCancellationResult(EnumActionResult.SUCCESS);
        }
    }

    // Runs after other mods had their say: a cancelled taming never happened.
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void tamed(AnimalTameEvent event) {
        if (!event.isCanceled() && !event.getAnimal().world.isRemote) {
            FamiliarityCare.raiseToTamingGrace(event.getAnimal());
        }
    }

    @SubscribeEvent
    public static void joined(EntityJoinWorldEvent event) {
        if (!event.getWorld().isRemote && event.getEntity() instanceof EntityAnimal) {
            PetTasks.swap((EntityAnimal) event.getEntity());
        }
    }
}
