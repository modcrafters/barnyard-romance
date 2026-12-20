package net.modcrafters.minecraft.barnyardromance.familiarity;

import net.minecraft.entity.ai.EntityAITempt;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import java.util.Collections;

// Vanilla's tempting, plus any food the animal's diet names, and nothing at all while it ignores food (fed today and
// healthy), as the newer versions' TemptGoalMixin. It takes the place of each EntityAITempt (see PetTasks).
public final class FoodTempt extends EntityAITempt {
    private final EntityAnimal animal;
    private final EntityAITempt vanilla;

    FoodTempt(EntityAnimal animal, EntityAITempt vanilla) {
        super(animal, vanilla.speed, vanilla.scaredByPlayerMovement, Collections.<Item>emptySet());
        this.animal = animal;
        this.vanilla = vanilla;
    }

    // For an animal without a tempt task of its own: its diet only.
    FoodTempt(EntityAnimal animal, double speed) {
        super(animal, speed, false, Collections.<Item>emptySet());
        this.animal = animal;
        this.vanilla = null;
    }

    public EntityAITempt vanilla() {
        return vanilla;
    }

    @Override
    public boolean shouldExecute() {
        return !FamiliarityActions.ignoresFood(animal) && super.shouldExecute();
    }

    @Override
    public boolean isTempting(ItemStack stack) {
        return vanilla != null && vanilla.isTempting(stack) || FamiliarityActions.tempts(animal, stack);
    }
}
