package net.modcrafters.minecraft.barnyardromance.seasons;

import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.core.data.AnimalStore;
import net.modcrafters.minecraft.barnyardromance.core.data.Tracked;
import net.modcrafters.minecraft.barnyardromance.familiarity.FamiliarityCare;
import net.modcrafters.minecraft.hearthlib.text.Text;
import net.modcrafters.minecraft.hearthlib.text.TextComponents;
import net.modcrafters.minecraft.hearthlib.util.GameDay;
import net.modcrafters.minecraft.hearthlib.world.WorldClock;

import java.util.Optional;

import static net.modcrafters.minecraft.barnyardromance.seasons.SeasonSlices.SEASONS;

// The Warming Tonic held out to an animal, by core's TonicRules. A dose is the day's meal, and the bottle comes back. An
// animal that isn't Chilled, or has had today's dose, won't drink it, and the bottle stays full.
public final class SeasonTonic {
    private SeasonTonic() {
    }

    public static boolean feed(EntityAnimal animal, EntityPlayer player, ItemStack stack) {
        if (animal.world.isRemote) {
            return true;
        }
        Optional<AnimalTraits> traits = Tracked.traits(animal);
        if (!traits.isPresent()) {
            return false;
        }
        SeasonState state = traits.get().get(SEASONS);
        long today = GameDay.of(WorldClock.overworld(animal.world));
        Optional<Text> refusal = TonicRules.refusal(state, today);
        if (refusal.isPresent()) {
            player.sendStatusMessage(TextComponents.of(refusal.get()), false);
            return true;
        }
        if (!player.capabilities.isCreativeMode) {
            stack.shrink(1);
            ItemStack bottle = new ItemStack(Items.GLASS_BOTTLE);
            if (!player.inventory.addItemStackToInventory(bottle)) {
                player.dropItem(bottle, false);
            }
        }
        AnimalStore.set(animal, traits.get().with(SEASONS, TonicRules.dosed(state, today, BarnyardConfig.current().seasons())));
        FamiliarityCare.markEaten(animal);
        animal.playSound(SoundEvents.ENTITY_GENERIC_EAT, 1.0F, 1.0F);
        return true;
    }
}
