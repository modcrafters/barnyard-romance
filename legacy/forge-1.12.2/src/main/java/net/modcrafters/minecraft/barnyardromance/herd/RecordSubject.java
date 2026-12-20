package net.modcrafters.minecraft.barnyardromance.herd;

import net.modcrafters.minecraft.barnyardromance.api.AgeStage;
import net.modcrafters.minecraft.barnyardromance.api.Sex;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.animal.SizeClasses;
import net.modcrafters.minecraft.barnyardromance.core.animal.SizeRanges;
import net.modcrafters.minecraft.barnyardromance.eggs.Laying;
import net.modcrafters.minecraft.barnyardromance.eggs.api.EggOutlook;
import net.modcrafters.minecraft.barnyardromance.herd.api.Familiar;
import net.modcrafters.minecraft.barnyardromance.milk.MilkActions;
import net.modcrafters.minecraft.barnyardromance.milk.api.MilkStatus;
import net.modcrafters.minecraft.barnyardromance.pregnancy.Pregnancy;
import net.modcrafters.minecraft.barnyardromance.shear.ShearRules;
import net.modcrafters.minecraft.barnyardromance.shear.ShearSlices;
import net.modcrafters.minecraft.barnyardromance.shear.api.ShearState;
import net.modcrafters.minecraft.barnyardromance.stats.Subject;
import org.jspecify.annotations.Nullable;

import java.util.Optional;

// The animal as the book last saw it, with the meals it has missed since.
final class RecordSubject implements Subject {
    private final HerdRecord record;
    private final AnimalTraits traits;
    private final AgeStage stage;
    private final long shownAt;
    private final Familiar familiar;
    private final double cap;
    private final boolean laysEggs;
    private final @Nullable EggOutlook eggs;
    private final long seenTicksAgo;
    private final long diedDay;

    RecordSubject(HerdRecord record, AnimalTraits traits, AgeStage stage, long shownAt, Familiar familiar, double cap, boolean laysEggs,
                  @Nullable EggOutlook eggs, long seenTicksAgo, long diedDay) {
        this.record = record;
        this.traits = traits;
        this.stage = stage;
        this.shownAt = shownAt;
        this.familiar = familiar;
        this.cap = cap;
        this.laysEggs = laysEggs;
        this.eggs = eggs;
        this.seenTicksAgo = seenTicksAgo;
        this.diedDay = diedDay;
    }

    @Override
    public String species() {
        return record.species();
    }

    @Override
    public AnimalTraits traits() {
        return traits;
    }

    @Override
    public AgeStage stage() {
        return stage;
    }

    @Override
    public boolean baby() {
        return record.baby();
    }

    @Override
    public boolean alive() {
        return record.alive();
    }

    @Override
    public boolean needsTaming() {
        return record.needsTaming();
    }

    @Override
    public boolean tamed() {
        return record.tamed();
    }

    @Override
    public long shownAt() {
        return shownAt;
    }

    @Override
    public float health() {
        return record.health();
    }

    @Override
    public float maxHealth() {
        return record.maxHealth();
    }

    @Override
    public @Nullable Pregnancy pregnancy() {
        return record.alive() ? record.pregnancy() : null;
    }

    @Override
    public Familiar familiar() {
        return familiar;
    }

    @Override
    public double cap() {
        return cap;
    }

    @Override
    public boolean laysEggs() {
        return laysEggs;
    }

    @Override
    public boolean layingHen() {
        return laysEggs && traits.sex() == net.modcrafters.minecraft.barnyardromance.api.Sex.FEMALE && !record.baby()
                && (stage == AgeStage.ADULT || stage == AgeStage.OLD);
    }

    @Override
    public Laying laying() {
        return record.laying();
    }

    @Override
    public @Nullable EggOutlook eggsTomorrow() {
        return eggs;
    }

    @Override
    public long seenTicksAgo() {
        return seenTicksAgo;
    }

    @Override
    public long diedDay() {
        return diedDay;
    }

    @Override
    public boolean killedByRival() {
        return !record.alive() && record.cause() == DeathCause.RIVAL;
    }

    // Only a living female of a species that gives milk has any, as the record last saw her.
    @Override
    public Optional<MilkStatus> milk(long now, long clock) {
        if (traits.sex() != Sex.FEMALE || !record.milkable() || !record.alive()) {
            return Optional.empty();
        }
        return MilkActions.status(traits, SizeClasses.of(traits.sex(), traits.scale(), SizeRanges.rangeOf(traits, record.species())), now, clock);
    }

    @Override
    public ShearState shear(long clock) {
        return record.alive()
                ? ShearRules.state(record.shearable(), record.woolly(), record.baby(), traits.get(ShearSlices.LAST_SHEARED), clock)
                : ShearState.NONE;
    }
}
