package net.modcrafters.minecraft.barnyardromance.pregnancy;

import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIMate;
import net.minecraft.entity.ai.EntityAITasks;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.stats.StatList;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.BabyEntitySpawnEvent;
import net.modcrafters.minecraft.barnyardromance.rivalry.Courtship;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;

// Vanilla's EntityAIMate, which every 1.12.2 animal breeds by, with the mod's rules: a partner must pass MatingGate
// too, and the mating goes to PregnancyController, or breeds the vanilla way when it leaves it be. Swapped in for
// vanilla's when an animal joins a world.
public final class MateTask extends EntityAIBase {
    private static final int MATE_TICKS = 60;
    private static final double LOOK_RANGE = 8.0;
    // Set while the mod's own vanilla breeding posts its BabyEntitySpawnEvent (see PregnancyEvents.babySpawned).
    private static final ThreadLocal<Boolean> BREEDING = new ThreadLocal<>();

    private final EntityAnimal animal;
    private final Class<? extends EntityAnimal> mateClass;
    private final double speed;
    private @Nullable EntityAnimal target;
    private int delay;

    public MateTask(EntityAnimal animal, double speed, Class<? extends EntityAnimal> mateClass) {
        this.animal = animal;
        this.speed = speed;
        this.mateClass = mateClass;
        setMutexBits(3);
    }

    // Vanilla's own mating task only; a mod's subclass is left alone.
    public static void swap(EntityAnimal animal) {
        for (EntityAITasks.EntityAITaskEntry entry : new ArrayList<>(animal.tasks.taskEntries)) {
            if (entry.action.getClass() == EntityAIMate.class) {
                EntityAIMate vanilla = (EntityAIMate) entry.action;
                animal.tasks.removeTask(vanilla);
                animal.tasks.addTask(entry.priority, new MateTask(animal, vanilla.moveSpeed, vanilla.mateClass));
            }
        }
    }

    public static boolean breeding() {
        return Boolean.TRUE.equals(BREEDING.get());
    }

    @Override
    public boolean shouldExecute() {
        if (!animal.isInLove()) {
            return false;
        }
        target = nearbyMate();
        return target != null;
    }

    @Override
    public boolean shouldContinueExecuting() {
        return target != null && target.isEntityAlive() && target.isInLove() && delay < MATE_TICKS;
    }

    @Override
    public void resetTask() {
        target = null;
        delay = 0;
    }

    @Override
    public void updateTask() {
        if (target == null) {
            return;
        }
        animal.getLookHelper().setLookPositionWithEntity(target, 10.0F, (float) animal.getVerticalFaceSpeed());
        animal.getNavigator().tryMoveToEntityLiving(target, speed);
        ++delay;
        if (delay >= MATE_TICKS && animal.getDistanceSq(target) < 9.0) {
            breed(animal, target);
        }
    }

    private @Nullable EntityAnimal nearbyMate() {
        EntityAnimal closest = null;
        double best = Double.MAX_VALUE;
        for (EntityAnimal other : animal.world.getEntitiesWithinAABB(mateClass, animal.getEntityBoundingBox().grow(LOOK_RANGE))) {
            double distance = animal.getDistanceSq(other);
            if (distance < best && animal.canMateWith(other) && MatingGate.allows(animal, other)) {
                closest = other;
                best = distance;
            }
        }
        return closest;
    }

    // A pair mates: by the mod's rules when PregnancyController takes it, else as vanilla's task does, with the young
    // one's parents remembered.
    public static void breed(EntityAnimal self, EntityAnimal partner) {
        Courtship.mated(self, partner);
        if (PregnancyController.replaceBirth(self, partner, true)) {
            return;
        }
        EntityAgeable proposed = self.createChild(partner);
        BabyEntitySpawnEvent event = new BabyEntitySpawnEvent(self, partner, proposed);
        boolean cancelled;
        BREEDING.set(Boolean.TRUE);
        try {
            cancelled = MinecraftForge.EVENT_BUS.post(event);
        } finally {
            BREEDING.remove();
        }
        EntityAgeable child = event.getChild();
        if (cancelled) {
            self.setGrowingAge(Courtship.restAfterMating(self, PregnancyController.REST_TICKS));
            partner.setGrowingAge(Courtship.restAfterMating(partner, PregnancyController.REST_TICKS));
            self.resetInLove();
            partner.resetInLove();
            return;
        }
        if (child == null) {
            return;
        }
        EntityPlayerMP player = self.getLoveCause() != null ? self.getLoveCause() : partner.getLoveCause();
        if (player != null) {
            player.addStat(StatList.ANIMALS_BRED);
            CriteriaTriggers.BRED_ANIMALS.trigger(player, self, partner, child);
        }
        self.setGrowingAge(Courtship.restAfterMating(self, PregnancyController.REST_TICKS));
        partner.setGrowingAge(Courtship.restAfterMating(partner, PregnancyController.REST_TICKS));
        self.resetInLove();
        partner.resetInLove();
        child.setGrowingAge(-24000);
        child.setLocationAndAngles(self.posX, self.posY, self.posZ, 0.0F, 0.0F);
        VanillaBirth.born(self, partner, child);
        self.world.spawnEntity(child);
        self.world.setEntityState(self, (byte) 18);
        if (self.world.getGameRules().getBoolean("doMobLoot")) {
            self.world.spawnEntity(new EntityXPOrb(self.world, self.posX, self.posY, self.posZ, self.getRNG().nextInt(7) + 1));
        }
    }
}
