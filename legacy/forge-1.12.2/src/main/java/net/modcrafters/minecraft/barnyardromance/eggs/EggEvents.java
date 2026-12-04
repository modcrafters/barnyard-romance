package net.modcrafters.minecraft.barnyardromance.eggs;

import net.minecraft.entity.ai.EntityAITasks;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

// Where eggs meet Forge: every animal gets the nesting task when it joins a world, and thrown eggs land by the mod's
// rules. The daily laying runs from TraitEvents' tick, after hunger is settled.
public final class EggEvents {
    private EggEvents() {
    }

    @SubscribeEvent
    public static void joined(EntityJoinWorldEvent event) {
        if (event.getWorld().isRemote || !(event.getEntity() instanceof EntityAnimal)) {
            return;
        }
        EntityAnimal animal = (EntityAnimal) event.getEntity();
        for (EntityAITasks.EntityAITaskEntry entry : animal.tasks.taskEntries) {
            if (entry.action instanceof LayInNestTask) {
                return;
            }
        }
        animal.tasks.addTask(LayInNestTask.PRIORITY, new LayInNestTask(animal));
    }

    @SubscribeEvent
    public static void thrown(ProjectileImpactEvent.Throwable event) {
        ThrownEggs.impact(event);
    }
}
