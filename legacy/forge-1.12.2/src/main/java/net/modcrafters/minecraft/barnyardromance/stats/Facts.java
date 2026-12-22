package net.modcrafters.minecraft.barnyardromance.stats;

import net.minecraft.entity.EntityList;
import net.minecraft.util.ResourceLocation;
import net.modcrafters.minecraft.barnyardromance.api.AgeStage;
import net.modcrafters.minecraft.barnyardromance.api.Sex;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.animal.SizeClasses;
import net.modcrafters.minecraft.barnyardromance.core.animal.SizeRanges;
import net.modcrafters.minecraft.barnyardromance.core.config.AgeSettings;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.eggs.Laying;
import net.modcrafters.minecraft.barnyardromance.familiarity.Familiarity;
import net.modcrafters.minecraft.barnyardromance.familiarity.FamiliarityState;
import net.modcrafters.minecraft.barnyardromance.familiarity.api.Upkeep;
import net.modcrafters.minecraft.barnyardromance.pregnancy.BreedingState;
import net.modcrafters.minecraft.barnyardromance.pregnancy.FertilityRules;
import net.modcrafters.minecraft.barnyardromance.pregnancy.Pregnancy;
import net.modcrafters.minecraft.barnyardromance.pregnancy.PregnancyTime;
import net.modcrafters.minecraft.barnyardromance.seasons.SeasonFactors;
import net.modcrafters.minecraft.barnyardromance.seasons.SeasonRules;
import net.modcrafters.minecraft.barnyardromance.stats.api.AnimalFacts;
import net.modcrafters.minecraft.barnyardromance.vigour.VigourRules;
import net.modcrafters.minecraft.hearthlib.season.Seasons;
import net.modcrafters.minecraft.hearthlib.text.Text;
import net.modcrafters.minecraft.hearthlib.util.GameDay;

import static net.modcrafters.minecraft.barnyardromance.familiarity.FamiliaritySlices.CARE;
import static net.modcrafters.minecraft.barnyardromance.pregnancy.PregnancySlices.BREEDING;
import static net.modcrafters.minecraft.barnyardromance.seasons.SeasonSlices.CONSTITUTION;
import static net.modcrafters.minecraft.barnyardromance.seasons.SeasonSlices.SEASONS;
import static net.modcrafters.minecraft.barnyardromance.vigour.VigourSlices.VIGOUR;

// Works out every row of the stat sheet from a subject, as the newer versions' FactSheet does, so a loaded animal's
// card and its herd book page agree. now is the game time, clock the overworld clock.
public final class Facts {
    private Facts() {
    }

    public static AnimalFacts of(Subject subject, long now, long clock) {
        AnimalTraits traits = subject.traits();
        String species = subject.species();
        AgeSettings age = BarnyardConfig.current().ageFor(species);
        AgeStage stage = subject.stage();
        boolean female = traits.sex() == Sex.FEMALE;
        boolean male = traits.sex() == Sex.MALE;
        boolean grown = stage == AgeStage.ADULT || stage == AgeStage.OLD;
        long at = subject.shownAt();
        long today = GameDay.of(clock);
        FamiliarityState care = traits.get(CARE);
        BreedingState breeding = traits.get(BREEDING);
        double familiarity = care.familiarity();
        Upkeep upkeep = care.upkeep();
        long lastHandFed = care.lastFedTick();
        long lastAteDay = care.hunger().lastAteDay();
        // The traits are as last synced or saved, so Vigour is settled here the way the server would.
        double vigour = VigourRules.settle(traits.get(VIGOUR), lastAteDay, today, traits.get(CONSTITUTION)).value();
        boolean hungryMale = male && VigourRules.hungry(lastAteDay, today);
        double fertility = FertilityRules.current(breeding, traits.bornTick(), age, at, SeasonFactors.fertilityRecoveryFactor(traits),
                BarnyardConfig.current().tuning());
        Pregnancy pregnancy = subject.pregnancy();
        Text breedingText = StatText.breeding(
                subject.needsTaming(),
                subject.tamed(),
                familiarity,
                stage == AgeStage.YOUNG,
                female && !FertilityRules.canConceive(fertility, BarnyardConfig.current().tuning()),
                breeding.loveUntil(),
                breeding.cooldownUntil(),
                now
        );
        return AnimalFacts.builder(SizeClasses.of(traits.sex(), traits.scale(), SizeRanges.rangeOf(traits, species)).name(), stage)
                .ageTicks(traits.bornTick() < 0L ? -1L : Math.max(0L, at - traits.bornTick()))
                .fedToday(upkeep.fedByFeederOn(today) || Familiarity.fedToday(lastHandFed, clock))
                .fedBy(StatText.feeder(upkeep, today))
                .ticksSinceFed(lastHandFed < 0L ? -1L : Math.max(0L, clock - lastHandFed))
                .pregnant(pregnancy != null)
                .pregnancy(pregnancy == null ? 0.0 : progress(pregnancy, now))
                .dueTicks(pregnancy == null ? 0L : PregnancyTime.remainingTicks(now, pregnancy.conceivedAt(), pregnancy.durationTicks(), pregnancy.care()))
                .milk(subject.milk(now, clock).map(StatText::milkText).orElse(Text.EMPTY))
                .shear(subject.shear(clock))
                .familiarity(familiarity)
                .fertility(female ? fertility : -1.0)
                .seenTicksAgo(subject.seenTicksAgo())
                .familiar(subject.familiar())
                .diedDay(subject.diedDay())
                .killedByRival(subject.killedByRival())
                .grumpy(subject.alive() && subject.tamed() && !Familiarity.ready(familiarity))
                .eggs(subject.eggsTomorrow())
                .cap(subject.cap())
                .ranAway(upkeep.ranAway())
                .growthTicks(traits.growthTicks())
                .weight(traits.weight())
                .health(subject.health())
                .maxHealth(subject.maxHealth())
                .vigour(male && grown ? vigour : -1.0)
                .vigourHungry(hungryMale)
                .eggsToday(subject.alive() ? eggsToday(subject, stage, vigour, hungryMale, today) : Text.EMPTY)
                .breeding(breedingText)
                .father(pregnancy == null ? Text.EMPTY : StatText.father(
                        SizeClasses.of(Sex.MALE, pregnancy.fatherScale(), SizeRanges.orCurrent(pregnancy.fatherSizeRange(), pregnancy.fatherSpecies())).name(),
                        pregnancy.fatherSpecies()))
                .lastBirth(StatText.lastBirth(offspring(breeding.lastBirthSpecies()), breeding.lastBirthTick(), now))
                .seasonNotes(SeasonRules.notes(traits.get(SEASONS), Seasons.active() && BarnyardConfig.current().seasonsFor(subject.species()),
                        BarnyardConfig.current().seasons()))
                .build();
    }

    public static double progress(Pregnancy pregnancy, long now) {
        return PregnancyTime.progress(now, pregnancy.conceivedAt(), pregnancy.durationTicks(), pregnancy.care());
    }

    // The name of what the animal last bore, or empty. 1.12.2's cat is its ocelot.
    static String offspring(String species) {
        if (species == null || species.trim().isEmpty()) {
            return "";
        }
        String id = "minecraft:cat".equals(species) ? "minecraft:ocelot" : species;
        String name = EntityList.getTranslationName(new ResourceLocation(id));
        return name == null ? "" : net.minecraft.util.text.translation.I18n.translateToLocal("entity." + name + ".name");
    }

    // A hen counts the eggs she laid today; a rooster says whether he makes them fertile today.
    private static Text eggsToday(Subject subject, AgeStage stage, double vigour, boolean hungryMale, long today) {
        if (subject.baby() || !subject.laysEggs()) {
            return Text.EMPTY;
        }
        AnimalTraits traits = subject.traits();
        Text value;
        if (traits.sex() == Sex.MALE) {
            value = StatText.roosterText(stage == AgeStage.YOUNG, vigour, hungryMale, BarnyardConfig.current().tuning().vigourPerEgg());
        } else if (subject.layingHen()) {
            Laying laying = subject.laying().day() == today ? subject.laying() : Laying.NONE;
            value = StatText.eggsText(laying.laid(), laying.planned(), traits.get(CARE).hunger().hungryYesterday(today));
        } else {
            return Text.EMPTY;
        }
        return value.isEmpty() ? Text.EMPTY : StatText.labelled(StatText.eggRowLabel(traits.sex() == Sex.FEMALE, subject.species()), value);
    }
}
