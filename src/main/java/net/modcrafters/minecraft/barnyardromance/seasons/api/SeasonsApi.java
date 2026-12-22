package net.modcrafters.minecraft.barnyardromance.seasons.api;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.hearthlib.season.SubSeason;

import net.modcrafters.minecraft.hearthlib.text.Text;

import java.util.List;
import java.util.Optional;

// What other features ask of the seasons. With no seasons mod every answer is the plain one: no season, factors of 1.
public interface SeasonsApi {
    // Whether seasons touch this animal at all: a seasons mod is installed and the config leaves them on for its species.
    // It may still stand where there's no season (a tropical biome).
    boolean appliesTo(Animal animal);

    // The part of the year where the animal stands; empty when seasons don't apply to it or there's no season there.
    Optional<SubSeason> seasonAt(Animal animal);

    boolean chilled(AnimalTraits traits);

    // How many times as long the animal takes to grow up now: over 1 while Chilled, under 1 for a Summer-born baby.
    double growthFactor(Animal animal);

    // The share of her usual daily milkings a female gives now (spring grass, winter, a chill).
    double milkFactor(Animal animal);

    // The share of its usual wool a sheep gives to this shearing (the winter coat on spring's first, summer, a chill
    // from before this shearing). Called once per shearing's wool: it remembers a spring shearing, so the next one in the
    // same spring gives the usual amount.
    double shearWool(Animal animal);

    // After any shearing the mod counts: in winter, somewhere cold, it chills the animal.
    void afterShearing(Animal animal);

    // How fast a female's fertility recovers, as a share of the usual: less while Chilled, and by her constitution.
    double fertilityRecoveryFactor(AnimalTraits traits);

    // A roll from 0 to 1 that stays the same for this animal all day (a GameDay), for counts decided once a day.
    double dailyRoll(Animal animal, long day);

    // Whether a female fed into love today refuses it: in winter, a chance each day (winterRefusalChance). A refusal is
    // kept until midnight, so feeding her again today changes nothing.
    boolean refusesLove(Animal female);

    // Whether a hen lays nothing on this day: in winter, when neither she nor a nesting box in reach (boxes) is warm, a
    // chance each day (winterNoEggChance), the same all day.
    boolean skipsLayingDay(Animal hen, long day, List<BlockPos> boxes);

    // The autumn rut: how many times as often this male fights, and the share of the usual Vigour a mating costs him.
    double fightFactor(Animal male);

    double matingCostFactor(Animal male);

    // Spring hatching: the share of its usual time a fertilized egg the hen lays now takes, and how many times as likely
    // an egg of this species thrown here is to hatch.
    double hatchFactor(Animal hen);

    double thrownHatchFactor(Level level, BlockPos pos, String speciesId);

    // What the seasons did to the animal, for its stat sheet: one note each for its birth season (early summer or winter
    // only), its chill with the tonic days given, and its lifelong mark. Empty for an animal the seasons never touched.
    // The chill is left out while seasons are off for the species.
    List<Text> notes(AnimalTraits traits, String speciesId);

    // A Warming Tonic held out to the animal: a day's dose against its chill (SeasonTonic).
    InteractionResult feedTonic(Animal animal, Player player, ItemStack stack);
}
