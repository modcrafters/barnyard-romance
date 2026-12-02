package net.modcrafters.minecraft.barnyardromance.seasons;

//? if >=26.1
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.modcrafters.minecraft.barnyardromance.core.FeaturesRepository;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.animal.Tracked;
import net.modcrafters.minecraft.barnyardromance.core.compat.VersionCompat;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.core.platform.Services;
import net.modcrafters.minecraft.barnyardromance.familiarity.api.FamiliarityApi;
import net.modcrafters.minecraft.hearthlib.text.Text;
import net.modcrafters.minecraft.hearthlib.text.TextComponents;
import net.modcrafters.minecraft.hearthlib.util.GameDay;

import java.util.Optional;

// The Warming Tonic: one dose a day for a Chilled animal, and enough days of it (tonicDoses) cure the chill. A dose is the
// day's meal. An animal that isn't Chilled, or has had today's dose, won't drink it, and the bottle stays full.
final class SeasonTonic {
    static final Text NOT_CHILLED = Text.of("message.barnyard_romance.tonic.not_chilled");
    static final Text TOMORROW = Text.of("message.barnyard_romance.tonic.tomorrow");

    private SeasonTonic() {
    }

    static InteractionResult feed(Animal animal, Player player, ItemStack stack) {
        if (animal.level().isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        Optional<AnimalTraits> traits = Tracked.traits(animal);
        SeasonState state = traits.map(t -> t.get(SeasonSlices.SEASONS)).orElse(SeasonState.NONE);
        if (!state.chilled()) {
            player.sendSystemMessage(TextComponents.of(NOT_CHILLED));
            return InteractionResult.CONSUME;
        }
        long today = GameDay.of(animal.level().getOverworldClockTime());
        if (state.chill().lastDoseDay() == today) {
            player.sendSystemMessage(TextComponents.of(TOMORROW));
            return InteractionResult.CONSUME;
        }
        if (!player.hasInfiniteMaterials()) {
            stack.consume(1, player);
            ItemStack bottle = new ItemStack(Items.GLASS_BOTTLE);
            if (!player.getInventory().add(bottle)) {
                //? if >=26.1 {
                player.drop(bottle, false, Prediction.SERVER_ONLY);
                //?} else
                //player.drop(bottle, false);
            }
        }
        SeasonState.Chill dosed = state.chill().withDose(today);
        SeasonState next = state.withChill(dosed.doses() >= BarnyardConfig.current().seasons().tonicDoses() ? SeasonState.Chill.NONE : dosed);
        Services.DATA.set(animal, traits.get().with(SeasonSlices.SEASONS, next));
        FeaturesRepository.get(FamiliarityApi.class).recordMeal(animal);
        VersionCompat.playEatingSound(animal, stack);
        return VersionCompat.SUCCESS_SERVER;
    }
}
