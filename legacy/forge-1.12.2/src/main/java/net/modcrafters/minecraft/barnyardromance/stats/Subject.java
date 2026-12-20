package net.modcrafters.minecraft.barnyardromance.stats;

import net.modcrafters.minecraft.barnyardromance.api.AgeStage;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.eggs.Laying;
import net.modcrafters.minecraft.barnyardromance.eggs.api.EggOutlook;
import net.modcrafters.minecraft.barnyardromance.herd.api.Familiar;
import net.modcrafters.minecraft.barnyardromance.milk.api.MilkStatus;
import net.modcrafters.minecraft.barnyardromance.pregnancy.Pregnancy;
import net.modcrafters.minecraft.barnyardromance.shear.api.ShearState;
import org.jspecify.annotations.Nullable;

import java.util.Optional;

// What the stat sheet is filled from on 1.12.2, as the newer versions' AnimalSubject: an animal loaded right now
// (LiveSubject) or the herd book's record of one (herd.RecordSubject).
public interface Subject {
    String species();

    // For a record of an animal far from home, as they'd be after the meals it has missed.
    AnimalTraits traits();

    AgeStage stage();

    boolean baby();

    boolean alive();

    // A wolf, ocelot or one of the horse family, which only breed when tamed.
    boolean needsTaming();

    boolean tamed();

    // The game time the animal is shown at: now, or when it died.
    long shownAt();

    float health();

    float maxHealth();

    @Nullable Pregnancy pregnancy();

    Familiar familiar();

    // The most familiar it can become.
    double cap();

    // Its species lays eggs, so a grown one has an egg row.
    boolean laysEggs();

    boolean layingHen();

    // Its laying as last seen; only one from today counts.
    Laying laying();

    // Her milk today: empty for an animal that gives none, a male, or one that's dry.
    Optional<MilkStatus> milk(long now, long clock);

    // Whether it can be sheared now; NONE for an animal that isn't sheared.
    ShearState shear(long clock);

    // What a hen lays tomorrow, as far as the herd book can tell; null for a loaded animal, whose card doesn't say.
    default @Nullable EggOutlook eggsTomorrow() {
        return null;
    }

    // How long ago the herd book last saw it; -1 for a loaded animal.
    default long seenTicksAgo() {
        return -1L;
    }

    // -1 while alive.
    default long diedDay() {
        return -1L;
    }

    // Whether another male killed it in a fight; false while alive.
    default boolean killedByRival() {
        return false;
    }
}
