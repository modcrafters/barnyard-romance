package net.modcrafters.minecraft.barnyardromance.seasons;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.modcrafters.minecraft.barnyardromance.api.Sex;
import net.modcrafters.minecraft.hearthlib.util.GameDay;
import net.modcrafters.minecraft.hearthlib.warmth.Warmth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalSex;
import net.modcrafters.minecraft.barnyardromance.core.animal.Constitution;
import net.modcrafters.minecraft.barnyardromance.core.config.SeasonSettings;
import net.modcrafters.minecraft.barnyardromance.core.platform.Services;
import net.modcrafters.minecraft.hearthlib.season.Season;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.animal.Tracked;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.seasons.api.SeasonsApi;
import net.modcrafters.minecraft.hearthlib.season.Seasons;
import net.modcrafters.minecraft.hearthlib.season.SubSeason;

import net.modcrafters.minecraft.hearthlib.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

final class SeasonsApiImpl implements SeasonsApi {
    @Override
    public boolean appliesTo(Animal animal) {
        return Seasons.active() && animal.level() != null && BarnyardConfig.current().seasonsFor(AnimalSex.speciesId(animal));
    }

    @Override
    public Optional<SubSeason> seasonAt(Animal animal) {
        return appliesTo(animal) ? Seasons.at(animal.level(), animal.blockPosition()) : Optional.empty();
    }

    @Override
    public boolean chilled(AnimalTraits traits) {
        return traits.get(SeasonSlices.SEASONS).chilled();
    }

    @Override
    public double growthFactor(Animal animal) {
        if (!appliesTo(animal)) {
            return 1.0;
        }
        Optional<AnimalTraits> traits = Tracked.traits(animal);
        if (traits.isEmpty()) {
            return 1.0;
        }
        SeasonState state = traits.get().get(SeasonSlices.SEASONS);
        boolean summerBorn = state.bornIn().map(SeasonRules::earlySummer).orElse(false);
        return SeasonRules.growthFactor(state.chilled(), summerBorn, animal.isBaby(), BarnyardConfig.current().seasons());
    }

    @Override
    public double milkFactor(Animal animal) {
        if (!appliesTo(animal)) {
            return 1.0;
        }
        boolean chilled = Tracked.traits(animal).map(this::chilled).orElse(false);
        return SeasonRules.milkFactor(seasonAt(animal), chilled, BarnyardConfig.current().seasons());
    }

    @Override
    public double shearWool(Animal animal) {
        Optional<AnimalTraits> traits = Tracked.traits(animal);
        if (!appliesTo(animal) || traits.isEmpty()) {
            return 1.0;
        }
        Optional<SubSeason> season = seasonAt(animal);
        SeasonState state = traits.get().get(SeasonSlices.SEASONS);
        // A chill this very shearing gave (1.20.1 counts the shearing before it sizes the wool) doesn't thin its own wool.
        boolean chilledBefore = state.chilled() && state.chill().since() != animal.level().getGameTime();
        long now = animal.level().getGameTime();
        double factor = SeasonRules.woolFactor(season, state.shornThisSpring(now), chilledBefore, BarnyardConfig.current().seasons());
        boolean spring = season.map(s -> s.season() == Season.SPRING).orElse(false);
        long next = spring ? (state.shornThisSpring() ? state.springShearTick() : now) : -1L;
        if (next != state.springShearTick()) {
            Services.DATA.set(animal, traits.get().with(SeasonSlices.SEASONS, state.withSpringShearTick(next)));
        }
        return factor;
    }

    @Override
    public void afterShearing(Animal animal) {
        if (animal.level() instanceof ServerLevel level && appliesTo(animal)) {
            SeasonChill.afterShearing(animal, level, seasonAt(animal));
        }
    }

    @Override
    public double fertilityRecoveryFactor(AnimalTraits traits) {
        double constitution = traits.get(Constitution.SLICE).factor();
        SeasonSettings settings = BarnyardConfig.current().seasons();
        boolean chilled = Seasons.active() && settings.enabled() && settings.chill() && chilled(traits);
        return chilled ? constitution * settings.chilledYield() : constitution;
    }

    @Override
    public double dailyRoll(Animal animal, long day) {
        return SeasonRules.dailyRoll(animal.getUUID(), day);
    }

    @Override
    public boolean refusesLove(Animal female) {
        Optional<AnimalTraits> traits = Tracked.traits(female);
        SeasonSettings settings = BarnyardConfig.current().seasons();
        Optional<SubSeason> season = seasonAt(female);
        if (traits.isEmpty() || traits.get().sex() != Sex.FEMALE || !settings.refusal() || season.isEmpty() || !SeasonRules.winter(season.get())) {
            return false;
        }
        long today = GameDay.of(female.level().getOverworldClockTime());
        SeasonState state = traits.get().get(SeasonSlices.SEASONS);
        if (state.loveRefusedDay() == today) {
            return true;
        }
        if (!SeasonRules.rolls(settings.winterRefusalChance(), female.getRandom().nextDouble())) {
            return false;
        }
        Services.DATA.set(female, traits.get().with(SeasonSlices.SEASONS, state.withLoveRefusedDay(today)));
        return true;
    }

    @Override
    public boolean skipsLayingDay(Animal hen, long day, List<BlockPos> boxes) {
        SeasonSettings settings = BarnyardConfig.current().seasons();
        Optional<SubSeason> season = seasonAt(hen);
        if (!settings.eggs() || season.isEmpty() || !SeasonRules.winter(season.get())) {
            return false;
        }
        if (Warmth.isWarm(hen.level(), hen.blockPosition()) || boxes.stream().anyMatch(box -> Warmth.isWarm(hen.level(), box))) {
            return false;
        }
        return SeasonRules.rolls(settings.winterNoEggChance(), dailyRoll(hen, day));
    }

    @Override
    public double fightFactor(Animal male) {
        return SeasonRules.fightFactor(seasonAt(male), BarnyardConfig.current().seasons());
    }

    @Override
    public double matingCostFactor(Animal male) {
        return SeasonRules.matingCostFactor(seasonAt(male), BarnyardConfig.current().seasons());
    }

    @Override
    public double hatchFactor(Animal hen) {
        return SeasonRules.hatchFactor(seasonAt(hen), BarnyardConfig.current().seasons());
    }

    @Override
    public double thrownHatchFactor(Level level, BlockPos pos, String speciesId) {
        if (!Seasons.active() || !BarnyardConfig.current().seasonsFor(speciesId)) {
            return 1.0;
        }
        return SeasonRules.thrownHatchFactor(Seasons.at(level, pos), BarnyardConfig.current().seasons());
    }

    @Override
    public List<Text> notes(AnimalTraits traits) {
        SeasonState state = traits.get(SeasonSlices.SEASONS);
        List<Text> notes = new ArrayList<>();
        state.bornIn().ifPresent(season -> {
            if (SeasonRules.earlySummer(season)) {
                notes.add(Text.of("gui.barnyard_romance.season.born_early_summer"));
            } else if (SeasonRules.winter(season)) {
                notes.add(Text.of("gui.barnyard_romance.season.born_winter"));
            }
        });
        if (state.chilled()) {
            notes.add(Text.of("gui.barnyard_romance.season.chilled", state.chill().doses(), BarnyardConfig.current().seasons().tonicDoses()));
        }
        switch (state.mark()) {
            case FRAIL -> notes.add(Text.of("gui.barnyard_romance.season.frail"));
            case HARDY -> notes.add(Text.of("gui.barnyard_romance.season.hardy"));
            case NONE -> {
            }
        }
        return notes;
    }

    @Override
    public InteractionResult feedTonic(Animal animal, Player player, ItemStack stack) {
        return SeasonTonic.feed(animal, player, stack);
    }
}
