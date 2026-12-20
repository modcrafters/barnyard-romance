package net.modcrafters.minecraft.barnyardromance.pregnancy;

import net.modcrafters.minecraft.barnyardromance.food.api.FoodEffects;
import net.modcrafters.minecraft.barnyardromance.food.api.Feed;
import net.modcrafters.minecraft.barnyardromance.food.api.FoodApi;
import net.modcrafters.minecraft.hearthlib.text.TextComponents;
import net.modcrafters.minecraft.hearthlib.text.Text;
import net.modcrafters.minecraft.barnyardromance.core.compat.VersionCompat;
import net.modcrafters.minecraft.barnyardromance.core.FeaturesRepository;
import net.modcrafters.minecraft.barnyardromance.familiarity.api.FamiliarityApi;
import net.modcrafters.minecraft.barnyardromance.core.platform.Services;
import net.modcrafters.minecraft.barnyardromance.pregnancy.api.Pregnancy;
import net.modcrafters.minecraft.barnyardromance.pregnancy.api.PregnancyCare;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.Optional;

// What food does to a pregnancy, by the rules in core (PregnancyFeeding). Superfoods skip the daily feed, never touch
// familiarity, and only help a pregnant mother.
public final class PregnancyCareActions {
    public static final Text NEEDS_MOTHER = PregnancyFeeding.NEEDS_MOTHER;
    public static final Text ALREADY_ON_MASH = PregnancyFeeding.ALREADY_ON_MASH;
    public static final Text CANT_EAT_MORE = PregnancyFeeding.CANT_EAT_MORE;

    private PregnancyCareActions() {
    }

    public static InteractionResult feed(Animal animal, Player player, ItemStack stack, Feed.Eaten eaten) {
        if (animal.level().isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        long now = animal.level().getGameTime();
        Optional<Pregnancy> pregnancy = Services.DATA.get(animal, PregnancyFeature.PREGNANCY);
        Text refusal = refusal(pregnancy.orElse(null), eaten.effects(), now);
        if (refusal != null) {
            player.sendSystemMessage(TextComponents.of(refusal));
            return InteractionResult.CONSUME;
        }
        float heal = FeaturesRepository.get(FoodApi.class).heals(animal, stack, eaten);
        if (!player.hasInfiniteMaterials()) {
            stack.consume(1, player);
        }
        Services.DATA.set(animal, PregnancyFeature.PREGNANCY, pregnancy.get().withCare(apply(pregnancy.get(), eaten.effects(), eaten.factor(), now)));
        if (animal.getHealth() < animal.getMaxHealth() && heal > 0.0F) {
            animal.heal(heal);
        }
        VersionCompat.playEatingSound(animal, stack);
        FeaturesRepository.get(FamiliarityApi.class).recordMeal(animal);
        return VersionCompat.SUCCESS_SERVER;
    }

    // A normal food with pregnancy effects (say a bad food that slows it) works on a pregnant animal too.
    public static void applyIfPregnant(Animal animal, FoodEffects effects, double factor) {
        if (!effects.needsPregnancy()) {
            return;
        }
        long now = animal.level().getGameTime();
        Services.DATA.get(animal, PregnancyFeature.PREGNANCY).ifPresent(pregnancy ->
                Services.DATA.set(animal, PregnancyFeature.PREGNANCY, pregnancy.withCare(apply(pregnancy, effects, factor, now))));
    }

    static Text refusal(Pregnancy pregnancy, FoodEffects effects, long now) {
        return pregnancy == null
                ? PregnancyFeeding.NEEDS_MOTHER
                : PregnancyFeeding.refusal(true, pregnancy.care(), pregnancy.motherFamiliarity(), effects, now);
    }

    static PregnancyCare apply(Pregnancy pregnancy, FoodEffects effects, double factor, long now) {
        return PregnancyFeeding.apply(pregnancy.care(), pregnancy.durationTicks(), effects, factor, now);
    }
}
