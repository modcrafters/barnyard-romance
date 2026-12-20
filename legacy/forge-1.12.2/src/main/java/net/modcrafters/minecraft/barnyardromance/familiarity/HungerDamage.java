package net.modcrafters.minecraft.barnyardromance.familiarity;

import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.util.DamageSource;

// What a familiar animal's hungry days cost it in health, as the newer versions' HungerDamage. The damage has no
// attacker, so nothing panics or turns on anyone, and it gets through armor and the hurt cooldown like old age does.
// Its death message is death.attack.barnyard_romance.hunger, "… starved".
public final class HungerDamage {
    public static final DamageSource HUNGER = new DamageSource("barnyard_romance.hunger").setDamageBypassesArmor().setDamageIsAbsolute();

    private HungerDamage() {
    }

    public static void hurt(EntityAnimal animal, float amount) {
        if (amount <= 0f) {
            return;
        }
        // Any damage stands a sitting wolf up; being hungry shouldn't undo an order to stay.
        boolean sitting = animal instanceof EntityTameable && ((EntityTameable) animal).isSitting();
        // A blow just before (another day's hunger, or a fall) would otherwise take only what this one adds to it.
        animal.hurtResistantTime = 0;
        animal.attackEntityFrom(HUNGER, amount);
        if (sitting && animal.isEntityAlive()) {
            EntityTameable pet = (EntityTameable) animal;
            pet.getAISit().setSitting(true);
            pet.setSitting(true);
        }
    }
}
