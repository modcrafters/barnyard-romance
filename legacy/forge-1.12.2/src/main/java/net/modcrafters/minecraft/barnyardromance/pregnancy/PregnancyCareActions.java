package net.modcrafters.minecraft.barnyardromance.pregnancy;

import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.modcrafters.minecraft.barnyardromance.core.data.AnimalStore;
import net.modcrafters.minecraft.barnyardromance.familiarity.FamiliarityCare;
import net.modcrafters.minecraft.barnyardromance.food.FoodData;
import net.modcrafters.minecraft.barnyardromance.food.api.Feed;
import net.modcrafters.minecraft.barnyardromance.food.api.FoodEffects;
import net.modcrafters.minecraft.hearthlib.text.Text;
import net.modcrafters.minecraft.hearthlib.text.TextComponents;

import java.util.Optional;

// What food does to a pregnancy, by the rules in core (PregnancyFeeding), as on the newer versions. Superfoods skip the
// daily feed, never touch familiarity, and only help a pregnant mother.
public final class PregnancyCareActions {
    private PregnancyCareActions() {
    }

    // A superfood fed by hand. Turned down, it stays in the hand and the player is told why.
    public static boolean feed(EntityAnimal animal, EntityPlayer player, ItemStack stack, Feed.Eaten eaten) {
        if (animal.world.isRemote) {
            return true;
        }
        long now = animal.world.getTotalWorldTime();
        Optional<Pregnancy> pregnancy = AnimalStore.pregnancy(animal);
        Text refusal = pregnancy.isPresent()
                ? PregnancyFeeding.refusal(true, pregnancy.get().care(), pregnancy.get().motherFamiliarity(), eaten.effects(), now)
                : PregnancyFeeding.NEEDS_MOTHER;
        if (refusal != null) {
            player.sendStatusMessage(TextComponents.of(refusal), false);
            return true;
        }
        float heal = FoodData.heals(animal, stack, eaten);
        if (!player.capabilities.isCreativeMode) {
            stack.shrink(1);
        }
        AnimalStore.setPregnancy(animal, withCare(pregnancy.get(), eaten.effects(), eaten.factor(), now));
        if (animal.getHealth() < animal.getMaxHealth() && heal > 0.0F) {
            animal.heal(heal);
        }
        animal.playSound(SoundEvents.ENTITY_GENERIC_EAT, 1.0F, 1.0F);
        FamiliarityCare.markEaten(animal);
        return true;
    }

    // A normal food with pregnancy effects (say a bad food that slows it) works on a pregnant animal too.
    public static void applyIfPregnant(EntityAnimal animal, FoodEffects effects, double factor) {
        if (!effects.needsPregnancy()) {
            return;
        }
        long now = animal.world.getTotalWorldTime();
        AnimalStore.pregnancy(animal).ifPresent(pregnancy ->
                AnimalStore.setPregnancy(animal, withCare(pregnancy, effects, factor, now)));
    }

    private static Pregnancy withCare(Pregnancy pregnancy, FoodEffects effects, double factor, long now) {
        return pregnancy.withCare(PregnancyFeeding.apply(pregnancy.care(), pregnancy.durationTicks(), effects, factor, now));
    }
}
