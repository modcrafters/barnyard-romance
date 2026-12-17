package net.modcrafters.minecraft.barnyardromance.pregnancy;

import net.modcrafters.minecraft.barnyardromance.food.api.FoodEffects;
import net.modcrafters.minecraft.barnyardromance.pregnancy.api.PregnancyCare;
import net.modcrafters.minecraft.hearthlib.text.Text;
import org.jspecify.annotations.Nullable;

// What food does to a pregnancy. Superfoods skip the daily feed, never touch familiarity, and only help a pregnant
// mother: these say which one she turns down, and what one she eats does to her pregnancy's care.
public final class PregnancyFeeding {
    public static final Text NEEDS_MOTHER = Text.of("message.barnyard_romance.superfood.needs_mother");
    public static final Text ALREADY_ON_MASH = Text.of("message.barnyard_romance.superfood.already_on_mash");
    public static final Text CANT_EAT_MORE = Text.of("message.barnyard_romance.superfood.cant_eat_more");

    private PregnancyFeeding() {
    }

    // Why she turns the food down, or null when she eats it. Not pregnant, care is ignored.
    public static @Nullable Text refusal(boolean pregnant, PregnancyCare care, double motherFamiliarity, FoodEffects effects, long now) {
        if (!pregnant) {
            return NEEDS_MOTHER;
        }
        if (effects.pregnancySpeed().isPresent() && care.boosting(now)) {
            return ALREADY_ON_MASH;
        }
        if (effects.babyImprove() > 0.0 && motherFamiliarity + care.nutritionBonus() >= 1.0) {
            return CANT_EAT_MORE;
        }
        return null;
    }

    // Her care after eating it. Only one speed boost runs at a time; a second one is skipped.
    public static PregnancyCare apply(PregnancyCare care, long durationTicks, FoodEffects effects, double factor, long now) {
        PregnancyCare result = care;
        if (effects.pregnancySpeed().isPresent() && !result.boosting(now)) {
            FoodEffects.PregnancySpeed speed = effects.pregnancySpeed().get();
            result = result.boost(now, 1.0 + (speed.factor() - 1.0) * factor, speed.ticks());
        }
        if (effects.pregnancyProgress() != 0.0) {
            result = result.progress(durationTicks, effects.pregnancyProgress() * factor);
        }
        if (effects.babyImprove() > 0.0) {
            result = result.improve(effects.babyImprove() * factor);
        }
        return result;
    }
}
