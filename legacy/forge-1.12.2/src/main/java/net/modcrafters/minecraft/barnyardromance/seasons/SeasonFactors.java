package net.modcrafters.minecraft.barnyardromance.seasons;

import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.modcrafters.minecraft.barnyardromance.api.Sex;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.animal.Species;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.core.config.SeasonSettings;
import net.modcrafters.minecraft.barnyardromance.core.data.AnimalStore;
import net.modcrafters.minecraft.barnyardromance.core.data.Tracked;
import net.modcrafters.minecraft.hearthlib.season.Seasons;
import net.modcrafters.minecraft.hearthlib.season.SubSeason;
import net.modcrafters.minecraft.hearthlib.util.GameDay;
import net.modcrafters.minecraft.hearthlib.warmth.Warmth;
import net.modcrafters.minecraft.hearthlib.world.WorldClock;

import java.util.List;
import java.util.Optional;

import static net.modcrafters.minecraft.barnyardromance.seasons.SeasonSlices.CONSTITUTION;
import static net.modcrafters.minecraft.barnyardromance.seasons.SeasonSlices.SEASONS;

// What the rest of the mod asks of the seasons, as the newer versions' SeasonsApi, by core's SeasonRules. With no seasons
// mod every answer is the plain one: no season, factors of 1.
public final class SeasonFactors {
    private SeasonFactors() {
    }

    // Whether seasons touch this animal at all: a seasons mod is installed and the config leaves them on for its species.
    // It may still stand where there's no season (a tropical biome).
    public static boolean appliesTo(EntityAnimal animal) {
        return Seasons.active() && BarnyardConfig.current().seasonsFor(Species.id(animal));
    }

    public static Optional<SubSeason> seasonAt(EntityAnimal animal) {
        return seasonAt(animal, new BlockPos(animal));
    }

    // For a young one that hasn't been put in its place yet.
    static Optional<SubSeason> seasonAt(EntityAnimal animal, BlockPos pos) {
        return appliesTo(animal) ? Seasons.at(animal.world, pos) : Optional.<SubSeason>empty();
    }

    // How many times as long the animal takes to grow up now: over 1 while Chilled, under 1 for a Summer-born baby.
    public static double growthFactor(EntityAnimal animal) {
        Optional<AnimalTraits> traits = appliesTo(animal) ? Tracked.traits(animal) : Optional.<AnimalTraits>empty();
        if (!traits.isPresent()) {
            return 1.0;
        }
        SeasonState state = traits.get().get(SEASONS);
        boolean summerBorn = state.bornIn().map(SeasonRules::earlySummer).orElse(false);
        return SeasonRules.growthFactor(state.chilled(), summerBorn, animal.isChild(), settings());
    }

    // The share of her usual daily milkings a female gives now (spring grass, winter, a chill).
    public static double milkFactor(EntityAnimal animal) {
        if (!appliesTo(animal)) {
            return 1.0;
        }
        boolean chilled = Tracked.traits(animal).map(traits -> traits.get(SEASONS).chilled()).orElse(false);
        return SeasonRules.milkFactor(seasonAt(animal), chilled, settings());
    }

    // A roll from 0 to 1 that stays the same for this animal all day, for counts decided once a day.
    public static double dailyRoll(EntityAnimal animal, long day) {
        return SeasonRules.dailyRoll(animal.getUniqueID(), day);
    }

    // The share of its usual wool a sheep gives to this shearing. Call it once per shearing, before the shearing is
    // counted: it remembers a spring shearing, and a chill this shearing gives doesn't thin its own wool.
    public static double shearWool(EntityAnimal animal) {
        Optional<AnimalTraits> traits = appliesTo(animal) ? Tracked.traits(animal) : Optional.<AnimalTraits>empty();
        if (!traits.isPresent()) {
            return 1.0;
        }
        Optional<SubSeason> season = seasonAt(animal);
        long now = animal.world.getTotalWorldTime();
        SeasonState state = traits.get().get(SEASONS);
        double factor = SeasonRules.woolFactor(season, state.shornThisSpring(now), state.chilled(), settings());
        AnimalStore.set(animal, traits.get().with(SEASONS, SeasonRules.woolTaken(state, season, now)));
        return factor;
    }

    // How fast a female's fertility recovers, as a share of the usual: less while Chilled, and by her constitution.
    public static double fertilityRecoveryFactor(AnimalTraits traits) {
        SeasonSettings settings = settings();
        boolean chilled = Seasons.active() && settings.enabled() && settings.chill() && traits.get(SEASONS).chilled();
        return chilled ? traits.get(CONSTITUTION) * settings.chilledYield() : traits.get(CONSTITUTION);
    }

    // Whether a female fed into love today refuses it: in winter, a chance each day (winterRefusalChance). A refusal is
    // kept until midnight, so feeding her again today changes nothing.
    public static boolean refusesLove(EntityAnimal female) {
        Optional<AnimalTraits> traits = Tracked.traits(female);
        SeasonSettings settings = settings();
        if (!traits.isPresent() || traits.get().sex() != Sex.FEMALE || !settings.refusal() || !winterAt(female)) {
            return false;
        }
        long today = GameDay.of(WorldClock.overworld(female.world));
        SeasonState state = traits.get().get(SEASONS);
        if (state.loveRefusedDay() == today) {
            return true;
        }
        if (!SeasonRules.rolls(settings.winterRefusalChance(), female.getRNG().nextDouble())) {
            return false;
        }
        AnimalStore.set(female, traits.get().with(SEASONS, state.withLoveRefusedDay(today)));
        return true;
    }

    // Whether a hen lays nothing on this day: in winter, when neither she nor a nesting box in reach (boxes) is warm, a
    // chance each day (winterNoEggChance), the same all day.
    public static boolean skipsLayingDay(EntityAnimal hen, long day, List<BlockPos> boxes) {
        SeasonSettings settings = settings();
        if (!settings.eggs() || !winterAt(hen) || Warmth.isWarm(hen.world, new BlockPos(hen))
                || boxes.stream().anyMatch(box -> Warmth.isWarm(hen.world, box))) {
            return false;
        }
        return SeasonRules.rolls(settings.winterNoEggChance(), dailyRoll(hen, day));
    }

    // The autumn rut: how many times as often males fight where this animal stands, and the share of the usual
    // Vigour a mating costs a male.
    public static double fightFactor(EntityAnimal animal) {
        return SeasonRules.fightFactor(seasonAt(animal), settings());
    }

    public static double matingCostFactor(EntityAnimal male) {
        return SeasonRules.matingCostFactor(seasonAt(male), settings());
    }

    // Spring hatching: the share of its usual time a fertilized egg the hen lays now takes, and how many times as likely
    // an egg of this species thrown here is to hatch.
    public static double hatchFactor(EntityAnimal hen) {
        return SeasonRules.hatchFactor(seasonAt(hen), settings());
    }

    public static double thrownHatchFactor(World world, BlockPos pos, String speciesId) {
        if (!Seasons.active() || !BarnyardConfig.current().seasonsFor(speciesId)) {
            return 1.0;
        }
        return SeasonRules.thrownHatchFactor(Seasons.at(world, pos), settings());
    }

    private static boolean winterAt(EntityAnimal animal) {
        return seasonAt(animal).map(SeasonRules::winter).orElse(false);
    }

    private static SeasonSettings settings() {
        return BarnyardConfig.current().seasons();
    }
}
