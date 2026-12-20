package net.modcrafters.minecraft.barnyardromance.familiarity;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.EntityTameable;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;

import java.util.Map;
import java.util.WeakHashMap;

// A grumpy pet whose owner is attacked nearby doesn't help: it sits down and watches for a while. Only the pose is
// set, not the sit command, and it is never saved. A pet in a fight of its own keeps fighting, and being hurt ends the
// sulk at once.
public final class Sulk {
    public static final int SULK_TICKS = 100;
    // Server thread only. Weak keys, so a pet that is unloaded mid-sulk is simply forgotten.
    private static final Map<EntityTameable, Long> UNTIL = new WeakHashMap<>();

    private Sulk() {
    }

    // Called once for each time the owner is hurt.
    public static void ownerHurt(EntityTameable pet, EntityLivingBase owner, long now) {
        double range = BarnyardConfig.current().tuning().sulkRange();
        if (pet.getRevengeTarget() != null || pet.getDistanceSq(owner) > range * range) {
            return;
        }
        start(pet, now);
    }

    public static boolean sulking(EntityTameable pet) {
        return UNTIL.containsKey(pet);
    }

    public static void start(EntityTameable pet, long now) {
        if (!UNTIL.containsKey(pet)) {
            pet.getNavigator().clearPath();
            pet.setAttackTarget(null);
        }
        pet.setSitting(true);
        UNTIL.put(pet, now + SULK_TICKS);
    }

    public static void tick(EntityTameable pet, long now) {
        Long until = UNTIL.get(pet);
        if (until == null) {
            return;
        }
        if (now >= until || pet.hurtTime > 0) {
            UNTIL.remove(pet);
            if (!pet.getAISit().isSitting) {
                pet.setSitting(false);
            }
        }
    }
}
