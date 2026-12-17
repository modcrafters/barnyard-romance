package net.modcrafters.minecraft.barnyardromance.feed;

import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.WorldServer;
import net.modcrafters.minecraft.barnyardromance.api.AgeStage;
import net.modcrafters.minecraft.barnyardromance.core.age.AgeController;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.data.Tracked;
import net.modcrafters.minecraft.barnyardromance.familiarity.Familiarity;
import net.modcrafters.minecraft.barnyardromance.familiarity.FamiliarityCare;
import net.modcrafters.minecraft.barnyardromance.food.FoodData;
import net.modcrafters.minecraft.hearthlib.util.GameDay;

import java.util.Optional;

import static net.modcrafters.minecraft.barnyardromance.familiarity.FamiliaritySlices.CARE;

// A meal from a feeding block, as the newer versions' FeederMeal. It is the day's meal, as any food is, and it heals as
// the same food would by hand, but it is upkeep only: it never wins an animal over or puts it in love. The herd walking
// over (EatAtFeederTask), a sitting pet (MorningFeeding) and catch-up (FeederCatchUp) all heal here.
public final class FeederMeal {
    private FeederMeal() {
    }

    // Whether the animal still wants a meal from a block now: it's past sunrise, its days are settled (so catch-up is
    // done with them), it hasn't eaten today, and it's a familiar animal past nursing.
    static boolean due(EntityAnimal animal, long clock) {
        if (!GameDay.afterSunrise(clock) || AgeController.stage(animal) == AgeStage.BABY) {
            return false;
        }
        if (FamiliarityCare.unsettled(animal, clock)) {
            return false;
        }
        Optional<AnimalTraits> traits = Tracked.traits(animal);
        return traits.isPresent() && traits.get().get(CARE).hunger().lastAteDay() < GameDay.of(clock)
                && Familiarity.ready(traits.get().get(CARE).familiarity());
    }

    // Today's meal: one item from the block, if it has one. Returns what it ate, or an empty stack.
    static ItemStack eat(EntityAnimal animal, FeederTile feeder, long clock) {
        ItemStack food = feeder.takeOne();
        if (food.isEmpty()) {
            return ItemStack.EMPTY;
        }
        FamiliarityCare.markFedBy(animal, clock, feeder.kind().id());
        heal(animal, food);
        animal.playSound(SoundEvents.ENTITY_GENERIC_EAT, 1.0F, 1.0F);
        return food;
    }

    // Crumbs of the food at the animal's mouth: just in front of its eyes and a little below, the way its head points.
    static void crumbs(EntityAnimal animal, ItemStack food, int count) {
        if (!(animal.world instanceof WorldServer)) {
            return;
        }
        float yaw = animal.rotationYawHead * 0.017453292F;
        float pitch = animal.rotationPitch * 0.017453292F;
        double forward = animal.width * 0.5 + 0.15;
        double x = animal.posX - MathHelper.sin(yaw) * MathHelper.cos(pitch) * forward;
        double y = animal.posY + animal.getEyeHeight() - MathHelper.sin(pitch) * forward - 0.15;
        double z = animal.posZ + MathHelper.cos(yaw) * MathHelper.cos(pitch) * forward;
        ((WorldServer) animal.world).spawnParticle(EnumParticleTypes.ITEM_CRACK, x, y, z, count, 0.08, 0.04, 0.08, 0.04,
                Item.getIdFromItem(food.getItem()), food.getMetadata());
    }

    // As the food heals when fed by hand (see FamiliarityActions). A block serving several species may hand an animal
    // something its kind doesn't eat by hand; that heals the default.
    static void heal(EntityAnimal animal, ItemStack food) {
        if (animal.getHealth() >= animal.getMaxHealth()) {
            return;
        }
        float heal = FoodData.heals(animal, food, FoodData.resolve(animal, food));
        if (heal > 0.0F) {
            animal.heal(heal);
        }
    }
}
