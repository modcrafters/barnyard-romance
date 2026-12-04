package net.modcrafters.minecraft.barnyardromance.familiarity;

import net.minecraft.entity.ai.EntityAIBase;

import java.util.function.BooleanSupplier;

// A vanilla AI task that doesn't start, or stops, while blocked says so; otherwise it is the task itself. 1.12.2 has no
// mixins, so the tasks the newer versions change from inside are wrapped like this when an animal joins a world.
public class GatedTask extends EntityAIBase {
    protected final EntityAIBase task;
    private final BooleanSupplier blocked;

    public GatedTask(EntityAIBase task, BooleanSupplier blocked) {
        this.task = task;
        this.blocked = blocked;
        setMutexBits(task.getMutexBits());
    }

    public EntityAIBase task() {
        return task;
    }

    @Override
    public boolean shouldExecute() {
        return task.shouldExecute() && !blocked.getAsBoolean();
    }

    @Override
    public boolean shouldContinueExecuting() {
        return task.shouldContinueExecuting() && !blocked.getAsBoolean();
    }

    @Override
    public boolean isInterruptible() {
        return task.isInterruptible();
    }

    @Override
    public void startExecuting() {
        task.startExecuting();
    }

    @Override
    public void resetTask() {
        task.resetTask();
    }

    @Override
    public void updateTask() {
        task.updateTask();
    }
}
