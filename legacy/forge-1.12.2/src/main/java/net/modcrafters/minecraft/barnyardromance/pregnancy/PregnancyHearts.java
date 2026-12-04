package net.modcrafters.minecraft.barnyardromance.pregnancy;

import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.world.WorldServer;
import net.modcrafters.minecraft.barnyardromance.core.data.AnimalStore;
import net.modcrafters.minecraft.barnyardromance.core.data.Tracked;

// The server's half of the hearts over an animal: a pregnant animal isn't in love, and love shows hearts to everyone
// nearby (1.12.2's clients only see a burst when love starts, as they aren't told it lasts).
public final class PregnancyHearts {
    private static final int LOVE_INTERVAL = 10;

    private PregnancyHearts() {
    }

    // A pregnancy left on an animal whose species was switched off doesn't stop it falling in love the vanilla way.
    public static void serverTick(EntityAnimal animal) {
        if (AnimalStore.pregnancy(animal).isPresent() && Tracked.traits(animal).isPresent()) {
            if (animal.isInLove()) {
                animal.resetInLove();
            }
            return;
        }
        int inLove = animal.inLove;
        if (inLove <= 0 || inLove % LOVE_INTERVAL != 0 || !(animal.world instanceof WorldServer)) {
            return;
        }
        double xa = animal.getRNG().nextGaussian() * 0.02;
        double ya = animal.getRNG().nextGaussian() * 0.02;
        double za = animal.getRNG().nextGaussian() * 0.02;
        double x = animal.posX + (animal.getRNG().nextFloat() * animal.width * 2.0F) - animal.width;
        double y = animal.posY + 0.5 + animal.getRNG().nextFloat() * animal.height;
        double z = animal.posZ + (animal.getRNG().nextFloat() * animal.width * 2.0F) - animal.width;
        // A count of 0 sends one particle that moves by the given offsets times the speed.
        ((WorldServer) animal.world).spawnParticle(EnumParticleTypes.HEART, x, y, z, 0, xa, ya, za, 1.0);
    }
}
