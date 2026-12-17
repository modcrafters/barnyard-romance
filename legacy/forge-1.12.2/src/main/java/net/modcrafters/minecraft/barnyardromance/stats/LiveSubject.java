package net.modcrafters.minecraft.barnyardromance.stats;

import net.minecraft.entity.passive.EntityAnimal;
import net.modcrafters.minecraft.barnyardromance.api.AgeStage;
import net.modcrafters.minecraft.barnyardromance.core.age.AgeController;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.animal.Species;
import net.modcrafters.minecraft.barnyardromance.core.data.AnimalStore;
import net.modcrafters.minecraft.barnyardromance.core.data.Tracked;
import net.modcrafters.minecraft.barnyardromance.eggs.EggLaying;
import net.modcrafters.minecraft.barnyardromance.eggs.EggSlices;
import net.modcrafters.minecraft.barnyardromance.eggs.Laying;
import net.modcrafters.minecraft.barnyardromance.familiarity.Familiarity;
import net.modcrafters.minecraft.barnyardromance.familiarity.FamiliarityCare;
import net.modcrafters.minecraft.barnyardromance.herd.api.Familiar;
import net.modcrafters.minecraft.barnyardromance.milk.MilkActions;
import net.modcrafters.minecraft.barnyardromance.milk.api.MilkStatus;
import net.modcrafters.minecraft.barnyardromance.pregnancy.Pregnancy;
import net.modcrafters.minecraft.barnyardromance.shear.ShearActions;
import net.modcrafters.minecraft.barnyardromance.shear.api.ShearState;
import net.modcrafters.minecraft.barnyardromance.stats.api.AnimalFacts;
import net.modcrafters.minecraft.hearthlib.world.WorldClock;
import org.jspecify.annotations.Nullable;

import java.util.Optional;

import static net.modcrafters.minecraft.barnyardromance.familiarity.FamiliaritySlices.CARE;

// An animal loaded right now, on the client (from its synced record) or the server.
public final class LiveSubject implements Subject {
    private final EntityAnimal animal;
    private final AnimalTraits traits;

    private LiveSubject(EntityAnimal animal, AnimalTraits traits) {
        this.animal = animal;
        this.traits = traits;
    }

    // Empty when the animal isn't tracked: it has no traits, or its species was switched off.
    public static Optional<AnimalFacts> facts(EntityAnimal animal) {
        return Tracked.traits(animal).map(traits -> Facts.of(new LiveSubject(animal, traits), animal.world.getTotalWorldTime(),
                WorldClock.overworld(animal.world)));
    }

    @Override
    public String species() {
        return Species.id(animal);
    }

    @Override
    public AnimalTraits traits() {
        return traits;
    }

    @Override
    public AgeStage stage() {
        return AgeController.stage(animal, traits);
    }

    @Override
    public boolean baby() {
        return animal.isChild();
    }

    @Override
    public boolean alive() {
        return true;
    }

    @Override
    public boolean needsTaming() {
        return FamiliarityCare.pet(animal);
    }

    @Override
    public boolean tamed() {
        return FamiliarityCare.tamed(animal);
    }

    @Override
    public long shownAt() {
        return animal.world.getTotalWorldTime();
    }

    @Override
    public float health() {
        return animal.getHealth();
    }

    @Override
    public float maxHealth() {
        return animal.getMaxHealth();
    }

    @Override
    public @Nullable Pregnancy pregnancy() {
        return AnimalStore.pregnancy(animal).orElse(null);
    }

    // A loaded animal is either familiar or not yet; only the herd book remembers one that was.
    @Override
    public Familiar familiar() {
        return Familiarity.ready(traits.get(CARE).familiarity()) ? Familiar.FAMILIAR : Familiar.NOT_YET;
    }

    @Override
    public double cap() {
        return FamiliarityCare.cap(animal, traits);
    }

    @Override
    public boolean laysEggs() {
        return EggLaying.laysEggs(animal);
    }

    @Override
    public boolean layingHen() {
        return EggLaying.isLayingHen(animal);
    }

    @Override
    public Laying laying() {
        return traits.get(EggSlices.LAYING);
    }

    @Override
    public Optional<MilkStatus> milk(long now, long clock) {
        return MilkActions.status(animal, traits, now, clock);
    }

    @Override
    public ShearState shear(long clock) {
        return ShearActions.state(animal, traits, clock);
    }
}
