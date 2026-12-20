package net.modcrafters.minecraft.barnyardromance.core.animal;

import net.minecraft.entity.passive.EntityAnimal;

// An animal's hitbox at its applied scale (AnimalData.appliedScale), on both sides. Vanilla sizes a baby at half its
// width through the same scale, and puts it back to 1 when it grows up, so this is checked every tick and put right.
public final class BodySize {
    private BodySize() {
    }

    public static void keep(EntityAnimal animal, double appliedScale) {
        float factor = animal.isChild() ? 0.5F : (float) appliedScale;
        // ageWidth is the species' adult width, set when the entity is made.
        if (animal.ageWidth > 0.0F && Math.abs(animal.width - animal.ageWidth * factor) > 1.0e-4F) {
            animal.setScale(factor);
        }
    }
}
