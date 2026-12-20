package net.modcrafters.minecraft.barnyardromance.vigour;

import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.modcrafters.minecraft.barnyardromance.api.Sex;
import net.modcrafters.minecraft.barnyardromance.core.age.AgeController;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.data.AnimalStore;
import net.modcrafters.minecraft.barnyardromance.familiarity.Familiarity;
import net.modcrafters.minecraft.barnyardromance.familiarity.FamiliarityCare;
import net.modcrafters.minecraft.barnyardromance.food.api.Feed;
import net.modcrafters.minecraft.hearthlib.text.Text;
import net.modcrafters.minecraft.hearthlib.text.TextComponents;
import net.modcrafters.minecraft.hearthlib.util.GameDay;
import net.modcrafters.minecraft.hearthlib.world.WorldClock;

import java.util.Optional;

import static net.modcrafters.minecraft.barnyardromance.familiarity.FamiliaritySlices.CARE;
import static net.modcrafters.minecraft.barnyardromance.seasons.SeasonSlices.CONSTITUTION;
import static net.modcrafters.minecraft.barnyardromance.vigour.VigourSlices.VIGOUR;

// A male's Vigour in the world, as the newer versions' VigourActions: read it settled, check what he can afford, and
// take the payment. clock is an overworld clock time; the overloads without one use the animal's world.
public final class VigourActions {
    public static final Text NEEDS_MALE = Text.of("message.barnyard_romance.superfood.needs_male");
    // The same words pregnancy has for a mother who can't eat any more.
    public static final Text CANT_EAT_MORE = Text.of("message.barnyard_romance.superfood.cant_eat_more");
    private static final double EPSILON = 1.0e-9;

    private VigourActions() {
    }

    // Stud Mash: a grown, familiar male gets Vigour back. It skips the once-a-day rule like the other superfoods and is
    // no meal: his feeding day, hunger, health and familiarity are left alone. Turned down, it stays in the hand.
    public static boolean feedMash(EntityAnimal animal, EntityPlayer player, ItemStack stack, Feed.Eaten eaten) {
        if (animal.world.isRemote) {
            return true;
        }
        Optional<AnimalTraits> traits = current(animal);
        if (!traits.isPresent() || traits.get().sex() != Sex.MALE || !AgeController.grown(animal)
                || !Familiarity.ready(traits.get().get(CARE).familiarity())) {
            player.sendStatusMessage(TextComponents.of(NEEDS_MALE), false);
            return true;
        }
        if (traits.get().get(VIGOUR).value() >= 1.0 - EPSILON) {
            player.sendStatusMessage(TextComponents.of(CANT_EAT_MORE), false);
            return true;
        }
        if (!player.capabilities.isCreativeMode) {
            stack.shrink(1);
        }
        AnimalStore.set(animal, traits.get().with(VIGOUR, VigourRules.add(traits.get().get(VIGOUR), eaten.effects().vigour() * eaten.factor())));
        animal.playSound(SoundEvents.ENTITY_GENERIC_EAT, 1.0F, 1.0F);
        return true;
    }

    public static Optional<AnimalTraits> current(EntityAnimal male) {
        return current(male, WorldClock.overworld(male.world));
    }

    public static Optional<AnimalTraits> current(EntityAnimal male, long clock) {
        return FamiliarityCare.settle(male, clock);
    }

    public static boolean hungry(EntityAnimal male) {
        return hungry(male, WorldClock.overworld(male.world));
    }

    public static boolean hungry(EntityAnimal male, long clock) {
        Optional<AnimalTraits> traits = current(male, clock);
        return traits.isPresent() && VigourRules.hungry(traits.get().get(CARE).hunger().lastAteDay(), GameDay.of(clock));
    }

    public static boolean canPay(EntityAnimal male, double cost, double healthCost) {
        return canPay(male, cost, healthCost, WorldClock.overworld(male.world));
    }

    public static boolean canPay(EntityAnimal male, double cost, double healthCost, long clock) {
        Optional<AnimalTraits> traits = current(male, clock);
        // Until his days are settled (one in a feeding block's herd may wait a few ticks for it), neither his Vigour
        // nor whether he's hungry is known, so he waits too.
        if (!traits.isPresent() || traits.get().get(CARE).hunger().settledDay() < GameDay.of(clock)) {
            return false;
        }
        boolean hungry = VigourRules.hungry(traits.get().get(CARE).hunger().lastAteDay(), GameDay.of(clock));
        return VigourRules.canPay(traits.get().get(VIGOUR).value(), VigourRules.cost(cost, traits.get().get(CONSTITUTION)), hungry, male.getHealth(), healthCost);
    }

    public static void pay(EntityAnimal male, double cost, double healthCost) {
        pay(male, cost, healthCost, WorldClock.overworld(male.world));
    }

    // A hungry male pays with health as well; it's set directly, so nothing hurts him and nothing panics. canPay keeps
    // him from mating if it would leave him under 1; the floor here only covers a male hurt since he was checked.
    public static void pay(EntityAnimal male, double cost, double healthCost, long clock) {
        Optional<AnimalTraits> traits = current(male, clock);
        if (!traits.isPresent()) {
            return;
        }
        AnimalStore.set(male, traits.get().with(VIGOUR, VigourRules.pay(traits.get().get(VIGOUR), cost, traits.get().get(CONSTITUTION))));
        if (VigourRules.hungry(traits.get().get(CARE).hunger().lastAteDay(), GameDay.of(clock)) && healthCost > 0.0) {
            male.setHealth(Math.max(1.0F, male.getHealth() - (float) healthCost));
        }
    }
}
