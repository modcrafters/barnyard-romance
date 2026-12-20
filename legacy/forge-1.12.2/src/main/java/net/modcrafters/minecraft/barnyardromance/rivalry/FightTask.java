package net.modcrafters.minecraft.barnyardromance.rivalry;

import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAITasks;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.init.SoundEvents;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.data.AnimalStore;

import java.util.Optional;

// A male in a fight walks up to his rival and butts heads with him every FightRules.CLASH_TICKS until one drops, as the
// newer versions' FightGoal. It runs first of all his tasks, so nothing pulls him away, and the rival damage has no
// attacker, so nothing panics or calls for help. 1.12.2 has no goat's ram sound, so a clash thuds like a door bash.
public class FightTask extends EntityAIBase {
    private static final int FIRST_CLASH_TICKS = 20;
    private static final double SPEED = 1.2;
    private static final double PUSH = 0.4;
    // How far past touching a clash reaches, and how close the rival is when the walk is steered by hand.
    private static final double REACH = 1.0;
    private static final double STEER_DISTANCE = 3.0;

    private final EntityAnimal animal;
    private int cooldown;

    public FightTask(EntityAnimal animal) {
        this.animal = animal;
        setMutexBits(3);
    }

    // Every animal joining a world gets one, at the top; it does nothing until he's in a fight.
    public static void add(EntityAnimal animal) {
        for (EntityAITasks.EntityAITaskEntry entry : animal.tasks.taskEntries) {
            if (entry.action instanceof FightTask) {
                return;
            }
        }
        animal.tasks.addTask(0, new FightTask(animal));
    }

    @Override
    public boolean shouldExecute() {
        return Fights.opponent(animal).isPresent();
    }

    @Override
    public boolean shouldContinueExecuting() {
        return shouldExecute();
    }

    @Override
    public void startExecuting() {
        cooldown = FIRST_CLASH_TICKS;
    }

    @Override
    public void resetTask() {
        animal.getNavigator().clearPath();
    }

    @Override
    public void updateTask() {
        Optional<EntityAnimal> found = Fights.opponent(animal);
        if (!found.isPresent()) {
            return;
        }
        EntityAnimal rival = found.get();
        animal.getLookHelper().setLookPositionWithEntity(rival, 30.0F, 30.0F);
        double reach = animal.width / 2.0 + rival.width / 2.0 + REACH;
        double distance = animal.getDistance(rival);
        if (distance > STEER_DISTANCE) {
            animal.getNavigator().tryMoveToEntityLiving(rival, SPEED);
        } else if (distance > reach) {
            // The navigator counts the block next to him as arrived and stops, so the last steps are steered by hand.
            animal.getNavigator().clearPath();
            animal.getMoveHelper().setMoveTo(rival.posX, rival.posY, rival.posZ, SPEED);
        } else {
            animal.getNavigator().clearPath();
        }
        if (--cooldown > 0 || distance > reach + 0.5) {
            return;
        }
        cooldown = FightRules.CLASH_TICKS;
        Optional<AnimalTraits> traits = AnimalStore.get(animal);
        double scale = traits.isPresent() ? traits.get().scale() : 1.0;
        rival.attackEntityFrom(Fights.RIVAL, FightRules.clashDamage(scale));
        double x = rival.posX - animal.posX;
        double z = rival.posZ - animal.posZ;
        double length = Math.sqrt(x * x + z * z);
        if (length > 1.0e-3) {
            rival.addVelocity(x / length * PUSH, 0.1, z / length * PUSH);
            rival.velocityChanged = true;
        }
        animal.playSound(SoundEvents.ENTITY_ZOMBIE_ATTACK_DOOR_WOOD, 0.5F, 0.8F + animal.getRNG().nextFloat() * 0.4F);
    }
}
