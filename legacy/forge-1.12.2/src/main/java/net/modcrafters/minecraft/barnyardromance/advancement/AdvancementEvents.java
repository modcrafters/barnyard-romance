package net.modcrafters.minecraft.barnyardromance.advancement;

import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;

// The advancements' own hooks into 1.12.2: a death, and a player logging in. Everything else is called from where the
// mod already handles it.
public final class AdvancementEvents {
    private AdvancementEvents() {
    }

    // Runs after other mods had their say: a cancelled death never happened.
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void died(LivingDeathEvent event) {
        if (!event.isCanceled() && event.getEntityLiving() instanceof EntityAnimal && !event.getEntityLiving().world.isRemote) {
            BarnyardAdvancements.died((EntityAnimal) event.getEntityLiving(), event.getSource());
        }
    }

    @SubscribeEvent
    public static void loggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.player instanceof EntityPlayerMP) {
            BarnyardAdvancements.loggedIn((EntityPlayerMP) event.player);
        }
    }
}
