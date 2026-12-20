package net.modcrafters.minecraft.barnyardromance.herd;

import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.EnumActionResult;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.modcrafters.minecraft.barnyardromance.core.Constants;
import net.modcrafters.minecraft.barnyardromance.rivalry.Fights;

// The herd slice's hooks into 1.12.2: a right click on an animal with a herd book or stick (before vanilla and the
// mod's feeding look at it), deaths, the once-a-minute refresh, and a refresh before the world saves.
public final class HerdEvents {
    private HerdEvents() {
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void interact(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof EntityAnimal)) {
            return;
        }
        ItemStack stack = event.getEntityPlayer().getHeldItem(event.getHand());
        if (stack.getItem() instanceof HerdBookItem) {
            HerdBookItem.use(event.getEntityPlayer(), event.getHand(), (EntityAnimal) event.getTarget());
        } else if (stack.getItem() instanceof HerdStick && HerdStick.tool(stack) != null) {
            HerdStick.use(event.getEntityPlayer(), event.getHand(), (EntityAnimal) event.getTarget());
        } else {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(EnumActionResult.SUCCESS);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void died(LivingDeathEvent event) {
        if (!event.isCanceled() && event.getEntityLiving() instanceof EntityAnimal && !event.getEntityLiving().world.isRemote) {
            try {
                HerdBooks.died((EntityAnimal) event.getEntityLiving(), Fights.isRival(event.getSource()) ? DeathCause.RIVAL : DeathCause.NONE);
            } catch (RuntimeException exception) {
                Constants.LOG.error("Failed to record a death in the herd book", exception);
            }
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
        if (server == null) {
            return;
        }
        try {
            HerdBooks.tick(server, server.getTickCounter());
        } catch (RuntimeException exception) {
            Constants.LOG.error("Failed to refresh the herd books", exception);
        }
    }

    @SubscribeEvent
    public static void saving(WorldEvent.Save event) {
        if (event.getWorld().isRemote || event.getWorld().provider.getDimension() != 0 || event.getWorld().getMinecraftServer() == null) {
            return;
        }
        try {
            HerdBooks.refreshLoaded(event.getWorld().getMinecraftServer());
        } catch (RuntimeException exception) {
            Constants.LOG.error("Failed to refresh the herd books before saving", exception);
        }
    }
}
