package net.modcrafters.minecraft.barnyardromance.herd;

import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import net.modcrafters.minecraft.barnyardromance.api.AgeStage;
import net.modcrafters.minecraft.barnyardromance.api.Sex;
import net.modcrafters.minecraft.barnyardromance.core.age.Aging;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.animal.SizeClasses;
import net.modcrafters.minecraft.barnyardromance.core.animal.SizeRanges;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.core.config.EggSettings;
import net.modcrafters.minecraft.barnyardromance.eggs.EggRules;
import net.modcrafters.minecraft.barnyardromance.eggs.api.EggOutlook;
import net.modcrafters.minecraft.barnyardromance.familiarity.Familiarity;
import net.modcrafters.minecraft.barnyardromance.familiarity.FamiliarityState;
import net.modcrafters.minecraft.barnyardromance.familiarity.Hunger;
import net.modcrafters.minecraft.barnyardromance.familiarity.WildCaught;
import net.modcrafters.minecraft.barnyardromance.herd.api.Familiar;
import net.modcrafters.minecraft.barnyardromance.pregnancy.Pregnancy;
import net.modcrafters.minecraft.barnyardromance.pregnancy.api.PregnancyLines;
import net.modcrafters.minecraft.barnyardromance.shear.api.ShearState;
import net.modcrafters.minecraft.barnyardromance.stats.Facts;
import net.modcrafters.minecraft.barnyardromance.stats.StatSheet;
import net.modcrafters.minecraft.barnyardromance.stats.api.AnimalFacts;
import net.modcrafters.minecraft.barnyardromance.stats.api.StatKind;
import net.modcrafters.minecraft.barnyardromance.stats.api.StatLine;
import net.modcrafters.minecraft.hearthlib.text.TextComponents;
import net.modcrafters.minecraft.hearthlib.util.GameDay;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

import static net.modcrafters.minecraft.barnyardromance.familiarity.FamiliaritySlices.CARE;

// Works out what the herd book shows for one animal at a given time, from its record, as the newer versions'
// HerdStatus. Everything stored as a time keeps counting while the animal is unloaded.
public final class HerdStatus {
    private HerdStatus() {
    }

    public static HerdEntry entry(HerdRecord record, HerdLedger.Node node, long now, long clock, boolean loaded) {
        BarnyardConfig config = BarnyardConfig.current();
        // An animal far from home goes on missing meals; the book shows the familiarity it has lost since it was seen.
        AnimalTraits traits = loaded || !record.alive() ? record.traits() : afterMissedDays(record.traits(), GameDay.of(clock), record.baby());
        FamiliarityState care = traits.get(CARE);
        long at = record.alive() ? now : record.diedAt();
        AgeStage stage = Aging.stage(record.baby(), traits.bornTick(), traits.growthTicks(), at, config.ageFor(record.species()));
        boolean female = traits.sex() == Sex.FEMALE;
        boolean kid = stage == AgeStage.BABY || stage == AgeStage.YOUNG;
        Familiar familiar = Familiarity.ready(care.familiarity())
                ? Familiar.FAMILIAR
                : node.everFamiliar() ? Familiar.NO_LONGER : Familiar.NOT_YET;
        EggOutlook eggs = eggs(record, traits, stage, clock, config);
        RecordSubject subject = new RecordSubject(record, traits, stage, at, familiar,
                WildCaught.cap(care.origin(), record.needsTaming() || record.tamed(), config.tuning()),
                config.eggsFor(record.species()).enabled(), eggs,
                loaded || !record.alive() ? -1L : Math.max(0L, now - record.refreshedAt()),
                record.alive() ? -1L : diedDay(record));
        AnimalFacts facts = Facts.of(subject, now, clock);
        List<StatLine> sheet = StatSheet.lines(facts);
        // A member whose species isn't tracked any more shows only its size and a note: its record isn't refreshed.
        if (record.alive() && !config.speciesEnabled(record.species())) {
            List<HerdEntry.Line> lines = new ArrayList<>();
            for (StatLine line : sheet) {
                if (line.kind() == StatKind.SIZE) {
                    lines.add(line(line));
                }
            }
            lines.add(new HerdEntry.Line(StatKind.NOTE, new net.minecraft.util.text.TextComponentTranslation("gui.barnyard_romance.herd_book.not_tracked"), 0.0F));
            return new HerdEntry(node.id(), record.species(), record.name(), female, kid, true, false, Familiar.FAMILIAR,
                    HerdEntry.Fed.NOT_FED, -1, false, ShearState.NONE, null, new TextComponentString(""), node.mother(), node.father(), lines);
        }
        long today = GameDay.of(clock);
        HerdEntry.Fed fed = Familiarity.fedToday(care.lastFedTick(), clock)
                ? HerdEntry.Fed.HAND
                : care.upkeep().fedByFeederOn(today) ? HerdEntry.Fed.FEEDER : HerdEntry.Fed.NOT_FED;
        Pregnancy pregnancy = subject.pregnancy();
        ITextComponent eggTip = new TextComponentString("");
        if (eggs != null) {
            eggTip = TextComponents.of(eggs.tooltip());
            if (!facts.eggsToday().isEmpty()) {
                eggTip.appendText("\n").appendSibling(TextComponents.of(facts.eggsToday()));
            }
        }
        List<HerdEntry.Line> lines = new ArrayList<>();
        for (StatLine line : sheet) {
            lines.add(line(line));
        }
        return new HerdEntry(node.id(), record.species(), record.name(), female, kid, record.alive(), true, familiar, fed,
                pregnancy == null ? -1 : PregnancyLines.percent(Facts.progress(pregnancy, now)),
                subject.milk(now, clock).map(status -> status.left() > 0).orElse(false), subject.shear(clock),
                eggs == null ? null : eggs.kind(), eggTip, node.mother(), node.father(), lines);
    }

    private static HerdEntry.Line line(StatLine line) {
        return new HerdEntry.Line(line.kind(), TextComponents.of(line.text()), (float) line.fill());
    }

    // The meals missed since the book last saw the animal, settled as its own tick would settle them.
    static AnimalTraits afterMissedDays(AnimalTraits traits, long today, boolean nursing) {
        FamiliarityState care = traits.get(CARE);
        Hunger.Settled settled = Hunger.settle(care.hunger(), today, nursing);
        double familiarity = Hunger.afterHunger(care.familiarity(), settled.hungryDays(), BarnyardConfig.current().tuning().familiarityHungerLoss());
        return traits.with(CARE, care.withFamiliarity(familiarity).withHunger(settled.hunger()));
    }

    // What a living adult hen lays tomorrow, from what was around her when the book last saw her; null for others.
    private static @Nullable EggOutlook eggs(HerdRecord record, AnimalTraits traits, AgeStage stage, long clock, BarnyardConfig config) {
        EggSettings settings = config.eggsFor(record.species());
        if (!record.alive() || !settings.enabled() || traits.sex() != Sex.FEMALE || (stage != AgeStage.ADULT && stage != AgeStage.OLD)) {
            return null;
        }
        FamiliarityState care = traits.get(CARE);
        return EggRules.tomorrow(
                SizeClasses.of(traits.sex(), traits.scale(), SizeRanges.rangeOf(traits, record.species())),
                care.hunger().lastAteDay() == GameDay.of(clock),
                Familiarity.ready(care.familiarity()),
                record.rooster(),
                record.boxWithRoom(),
                settings,
                record.species());
    }

    private static long diedDay(HerdRecord record) {
        return record.diedClock() >= 0L ? GameDay.of(record.diedClock()) : record.diedAt() / GameDay.TICKS;
    }
}
