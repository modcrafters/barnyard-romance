package net.modcrafters.minecraft.barnyardromance.familiarity;

import com.google.common.base.Predicate;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.EntityAIAvoidEntity;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIFollowOwner;
import net.minecraft.entity.ai.EntityAIOwnerHurtByTarget;
import net.minecraft.entity.ai.EntityAIOwnerHurtTarget;
import net.minecraft.entity.ai.EntityAITasks;
import net.minecraft.entity.ai.EntityAITempt;
import net.minecraft.entity.passive.AbstractHorse;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;

import java.util.ArrayList;
import java.util.List;

// What 1.12.2 swaps into an animal's AI when it joins a world, in place of the newer versions' mixins on the goals:
// tempting by diet (FoodTempt), a grumpy pet that won't join its owner's fights or defend them (it sulks instead), a
// sulking pet that stops following, and a shy animal that holds still for a player it doesn't fear. An animal that
// joins again (a chunk reloads) is already swapped, and nothing is swapped twice.
public final class PetTasks {
    // Tempt speed for the horse family, which 1.12.2 never tempts (the newer versions' horses do, at this speed).
    private static final double HORSE_TEMPT_SPEED = 1.25;

    private PetTasks() {
    }

    public static void swap(EntityAnimal animal) {
        boolean tempts = false;
        for (EntityAITasks.EntityAITaskEntry entry : entries(animal.tasks)) {
            EntityAIBase task = entry.action;
            if (task instanceof FoodTempt) {
                tempts = true;
            } else if (task instanceof EntityAITempt) {
                replace(animal.tasks, entry, new FoodTempt(animal, (EntityAITempt) task));
                tempts = true;
            } else if (task instanceof EntityAIFollowOwner && animal instanceof EntityTameable) {
                EntityTameable pet = (EntityTameable) animal;
                replace(animal.tasks, entry, new GatedTask(task, () -> Sulk.sulking(pet)));
            } else if (task instanceof EntityAIAvoidEntity && ((EntityAIAvoidEntity<?>) task).classToAvoid == EntityPlayer.class) {
                spareFamiliarPlayers(animal, (EntityAIAvoidEntity<?>) task);
            }
        }
        if (!tempts && animal instanceof AbstractHorse) {
            animal.tasks.addTask(4, new FoodTempt(animal, HORSE_TEMPT_SPEED));
        }
        if (animal instanceof EntityTameable) {
            EntityTameable pet = (EntityTameable) animal;
            for (EntityAITasks.EntityAITaskEntry entry : entries(animal.targetTasks)) {
                if (entry.action instanceof EntityAIOwnerHurtTarget) {
                    replace(animal.targetTasks, entry, new GatedTask(entry.action, () -> FamiliarityCare.grumpy(pet)));
                } else if (entry.action instanceof EntityAIOwnerHurtByTarget) {
                    replace(animal.targetTasks, entry, new Defence(pet, (EntityAIOwnerHurtByTarget) entry.action));
                }
            }
        }
    }

    private static List<EntityAITasks.EntityAITaskEntry> entries(EntityAITasks tasks) {
        return new ArrayList<>(tasks.taskEntries);
    }

    private static void replace(EntityAITasks tasks, EntityAITasks.EntityAITaskEntry entry, EntityAIBase task) {
        tasks.removeTask(entry.action);
        tasks.addTask(entry.priority, task);
    }

    // Each player is checked on its own, so one player a shy animal accepts doesn't hide another it would run from.
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void spareFamiliarPlayers(EntityAnimal animal, EntityAIAvoidEntity<?> task) {
        if (task.avoidTargetSelector instanceof SparesFamiliar) {
            return;
        }
        task.avoidTargetSelector = new SparesFamiliar(animal, (Predicate) task.avoidTargetSelector);
    }

    private static final class SparesFamiliar implements Predicate<Entity> {
        private final EntityAnimal animal;
        private final Predicate<Entity> original;

        SparesFamiliar(EntityAnimal animal, Predicate<Entity> original) {
            this.animal = animal;
            this.original = original;
        }

        @Override
        public boolean apply(Entity entity) {
            return original.apply(entity) && !(entity instanceof EntityPlayer && !FamiliarityActions.runsFrom(animal, (EntityPlayer) entity));
        }
    }

    // When its owner is attacked, a grumpy pet sits down and watches instead of defending them (see Sulk). The task
    // never starts, so the hit is marked as seen here the way its start would, or every check would count it again.
    static final class Defence extends GatedTask {
        private final EntityTameable pet;
        private final EntityAIOwnerHurtByTarget defence;

        Defence(EntityTameable pet, EntityAIOwnerHurtByTarget defence) {
            super(defence, () -> false);
            this.pet = pet;
            this.defence = defence;
        }

        @Override
        public boolean shouldExecute() {
            if (!defence.shouldExecute()) {
                return false;
            }
            if (!FamiliarityCare.grumpy(pet)) {
                return true;
            }
            EntityLivingBase owner = pet.getOwner();
            if (owner != null) {
                defence.timestamp = owner.getRevengeTimer();
                Sulk.ownerHurt(pet, owner, pet.world.getTotalWorldTime());
            }
            return false;
        }
    }
}
