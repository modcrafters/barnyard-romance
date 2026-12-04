package net.modcrafters.minecraft.barnyardromance.pregnancy;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.BabyEntitySpawnEvent;
import net.modcrafters.minecraft.barnyardromance.core.Constants;
import net.modcrafters.minecraft.barnyardromance.core.animal.Species;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

// The young a mother carries, made at conception and saved with her pregnancy until they're born.
public final class Litter {
    // Set while the breeding event for a litter the mod conceives is posted, so its own listener can tell it from
    // another mod's breeding.
    private static final ThreadLocal<Boolean> CONCEIVING = new ThreadLocal<>();

    private Litter() {
    }

    public static boolean conceiving() {
        return Boolean.TRUE.equals(CONCEIVING.get());
    }

    // Empty means a listener cancelled Forge's BabyEntitySpawnEvent for the first young, so there is no pregnancy.
    public static Optional<List<NBTTagCompound>> conceive(EntityAnimal mother, EntityAnimal father, int size) {
        List<NBTTagCompound> litter = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            EntityAgeable baby;
            try {
                baby = mother.createChild(father);
            } catch (RuntimeException exception) {
                Constants.LOG.warn("Failed to conceive a {} offspring, it will take after its mother", Species.id(mother), exception);
                baby = null;
            }
            if (i == 0) {
                EntityAgeable proposed = baby;
                BabyEntitySpawnEvent event = new BabyEntitySpawnEvent(mother, father, proposed);
                CONCEIVING.set(Boolean.TRUE);
                try {
                    if (MinecraftForge.EVENT_BUS.post(event)) {
                        return Optional.empty();
                    }
                } finally {
                    CONCEIVING.remove();
                }
                baby = event.getChild();
                // A listener that swaps a real baby for nothing stops the pregnancy too.
                if (baby == null && proposed != null) {
                    return Optional.empty();
                }
            }
            try {
                if (baby == null) {
                    continue;
                }
                baby.setGrowingAge(-24000);
                NBTTagCompound tag = new NBTTagCompound();
                if (baby.writeToNBTOptional(tag)) {
                    tag.removeTag("UUIDMost");
                    tag.removeTag("UUIDLeast");
                    litter.add(tag);
                }
            } catch (RuntimeException exception) {
                Constants.LOG.warn("Failed to conceive a {} offspring, it will take after its mother", Species.id(mother), exception);
            }
        }
        return Optional.of(litter);
    }

    // The young at index, or one like its mother when it wasn't saved or won't load.
    public static Optional<EntityAgeable> deliver(EntityAnimal mother, List<NBTTagCompound> litter, int index) {
        if (index < litter.size()) {
            try {
                Entity stored = EntityList.createEntityFromNBT(litter.get(index).copy(), mother.world);
                if (stored instanceof EntityAgeable) {
                    return Optional.of((EntityAgeable) stored);
                }
            } catch (RuntimeException exception) {
                Constants.LOG.warn("Failed to load a stored offspring", exception);
            }
            Constants.LOG.warn("Could not load a stored {} offspring, it will take after its mother", Species.id(mother));
        }
        return Optional.ofNullable(mother.createChild(mother));
    }
}
