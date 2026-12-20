package net.modcrafters.minecraft.barnyardromance.feed;

import net.minecraft.entity.ai.EntityAITasks;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

// Every animal gets the walk to its feeding block when it joins a world, so a species added to a block's group later
// walks over without a respawn; the task does nothing until MorningFeeding sends the animal.
public final class FeedEvents {
    private FeedEvents() {
    }

    @SubscribeEvent
    public static void joined(EntityJoinWorldEvent event) {
        if (event.getWorld().isRemote || !(event.getEntity() instanceof EntityAnimal)) {
            return;
        }
        EntityAnimal animal = (EntityAnimal) event.getEntity();
        for (EntityAITasks.EntityAITaskEntry entry : animal.tasks.taskEntries) {
            if (entry.action instanceof EatAtFeederTask) {
                return;
            }
        }
        animal.tasks.addTask(EatAtFeederTask.PRIORITY, new EatAtFeederTask(animal));
    }
}
