package net.modcrafters.minecraft.barnyardromance.familiarity;

import net.minecraft.entity.passive.AbstractHorse;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityOcelot;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.passive.EntityWolf;
import net.modcrafters.minecraft.barnyardromance.core.Constants;
import net.modcrafters.minecraft.barnyardromance.core.age.AgeController;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.animal.Species;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.core.config.HungerSettings;
import net.modcrafters.minecraft.barnyardromance.core.config.Tuning;
import net.modcrafters.minecraft.barnyardromance.core.data.AnimalStore;
import net.modcrafters.minecraft.barnyardromance.core.data.Tracked;
import net.modcrafters.minecraft.barnyardromance.familiarity.api.Upkeep;
import net.modcrafters.minecraft.barnyardromance.familiarity.api.UpkeepOutcome;
import net.modcrafters.minecraft.hearthlib.util.GameDay;
import net.modcrafters.minecraft.hearthlib.world.WorldClock;

import java.util.Optional;

import static net.modcrafters.minecraft.barnyardromance.familiarity.FamiliaritySlices.CARE;

// Looking after an animal day by day on 1.12.2, as FamiliarityCare does on the newer versions: each hungry day costs
// familiarity (core's DailyUpkeep), and a tamed animal that has lost too much is grumpy rather than wild. Settling runs
// every server tick but only changes anything after midnight. Until the feeders-and-hunger slice, a hungry day does no
// damage and nothing runs away (the README's 1.12.2 differences).
public final class FamiliarityCare {
    private FamiliarityCare() {
    }

    public static void serverTick(EntityAnimal animal) {
        try {
            settle(animal, WorldClock.overworld(animal.world));
            if (animal instanceof EntityTameable) {
                Sulk.tick((EntityTameable) animal, animal.world.getTotalWorldTime());
            }
        } catch (RuntimeException exception) {
            Constants.LOG.error("Failed to settle a {}'s hunger", Species.id(animal), exception);
        }
    }

    public static Optional<AnimalTraits> settle(EntityAnimal animal) {
        return settle(animal, WorldClock.overworld(animal.world));
    }

    // Applies the days up to yesterday and returns the traits as they are now. clock is an overworld clock time.
    public static Optional<AnimalTraits> settle(EntityAnimal animal, long clock) {
        Optional<AnimalTraits> tracked = Tracked.traits(animal);
        if (!tracked.isPresent() || animal.world.isRemote) {
            return tracked;
        }
        AnimalTraits traits = tracked.get();
        long today = GameDay.of(clock);
        FamiliarityState care = traits.get(CARE);
        if (care.hunger().settledDay() >= today) {
            return tracked;
        }
        Hunger.Settled settled = Hunger.settle(care.hunger(), today, animal.isChild());
        if (settled.hunger().equals(care.hunger())) {
            return tracked;
        }
        BarnyardConfig config = BarnyardConfig.current();
        HungerSettings hunger = config.hunger();
        Tuning tuning = config.tuning();
        // Nothing is counted the first time, as in Hunger, and the config may count fewer days than were missed.
        long days = settled.first() ? 0L : DailyUpkeep.daysToSettle(today - care.hunger().settledDay(), hunger.catchUp());
        long hungryDays = Math.min(settled.hungryDays(), days);
        Hunger hungerNow = hungryDays > 0L ? settled.hunger()
                : new Hunger(today, care.hunger().lastAteDay(), care.hunger().lastHungryDay());

        Upkeep upkeep = upkeep(traits);
        boolean cared = upkeep.cared() || Familiarity.ready(care.familiarity());
        boolean grown = grown(animal);
        double familiarity = care.familiarity();
        for (long day = 0L; day < days; day++) {
            boolean ate = day < days - hungryDays;
            // Every animal settles as one that never runs away, until the hunger slice brings runaways (see above).
            UpkeepOutcome outcome = DailyUpkeep.day(new DailyUpkeep.State(familiarity, animal.getHealth(), cared, grown, true),
                    ate, 1.0, hunger, tuning);
            familiarity = outcome.familiarity();
            cared = outcome.cared();
        }
        AnimalTraits updated = traits.with(CARE, care.withFamiliarity(familiarity).withHunger(hungerNow));
        // A pet tamed before hunger was kept gets the same grace as a newly tamed one.
        if (settled.first() && tamed(animal)) {
            updated = toTamingGrace(animal, updated);
        }
        updated = withCare(updated, upkeep, cared);
        AnimalStore.set(animal, updated);
        if (animal instanceof EntityTameable && grumpy(animal)) {
            // A pet that has just turned grumpy stops obeying, so one left sitting gets up.
            EntityTameable pet = (EntityTameable) animal;
            pet.getAISit().setSitting(false);
            pet.setSitting(false);
        }
        return Optional.of(updated);
    }

    // Saves from before upkeep was kept start from none.
    private static Upkeep upkeep(AnimalTraits traits) {
        Upkeep upkeep = traits.get(CARE).upkeep();
        return upkeep.equals(Upkeep.UNKNOWN) ? Upkeep.NONE : upkeep;
    }

    // Marked cared for the first time it is, and otherwise left as it was.
    private static AnimalTraits withCare(AnimalTraits updated, Upkeep upkeep, boolean cared) {
        FamiliarityState care = updated.get(CARE);
        boolean caredNow = cared || Familiarity.ready(care.familiarity());
        return updated.with(CARE, care.withUpkeep(caredNow && !upkeep.cared() ? upkeep.caredFor() : upkeep));
    }

    // Any food counts: a normal feed and a hurt animal's heal-only meal.
    public static void markEaten(EntityAnimal animal) {
        long clock = WorldClock.overworld(animal.world);
        settle(animal, clock).ifPresent(traits -> {
            if (!animal.world.isRemote) {
                FamiliarityState care = traits.get(CARE);
                AnimalStore.set(animal, traits.with(CARE, care.withHunger(care.hunger().ate(GameDay.of(clock)))));
            }
        });
    }

    // Milking and shearing cost a little familiarity: animals don't much enjoy them.
    public static void spend(EntityAnimal animal, double cost) {
        settle(animal).ifPresent(traits -> {
            if (!animal.world.isRemote && cost > 0.0) {
                FamiliarityState care = traits.get(CARE);
                AnimalStore.set(animal, traits.with(CARE, care.withFamiliarity(Math.max(0.0, care.familiarity() - cost))));
            }
        });
    }

    // However an animal is tamed (familiarity, riding a horse, another mod), it starts out a week's hunger above the
    // threshold.
    public static void raiseToTamingGrace(EntityAnimal animal) {
        Tracked.traits(animal).ifPresent(traits -> AnimalStore.set(animal, toTamingGrace(animal, traits)));
    }

    // The grace never takes a wild-caught pet past its cap, and never lowers a pet already above it.
    private static AnimalTraits toTamingGrace(EntityAnimal animal, AnimalTraits traits) {
        FamiliarityState care = traits.get(CARE);
        Tuning tuning = BarnyardConfig.current().tuning();
        double grace = WildCaught.tamingGrace(WildCaught.tamingGrace(tuning), care.origin(), grown(animal), tuning);
        return care.familiarity() < grace ? raise(animal, traits, grace, care.lastFedTick()) : traits;
    }

    // Every familiarity gain goes through here, so an animal won over as an adult stays a little wild (WildCaught).
    public static AnimalTraits raise(EntityAnimal animal, AnimalTraits traits, double familiarity, long lastFedTick) {
        return traits.with(CARE, WildCaught.raise(traits.get(CARE), familiarity, lastFedTick, grown(animal), pet(animal),
                BarnyardConfig.current().tuning()));
    }

    public static double cap(EntityAnimal animal, AnimalTraits traits) {
        return WildCaught.cap(traits.get(CARE).origin(), pet(animal), BarnyardConfig.current().tuning());
    }

    // The animals familiarity tames, tamed yet or not: they live close to you, so they get the higher wild cap. 1.12.2's
    // ocelots are its cats.
    public static boolean pet(EntityAnimal animal) {
        return animal instanceof EntityWolf || animal instanceof EntityOcelot || animal instanceof AbstractHorse;
    }

    public static boolean tamed(EntityAnimal animal) {
        return animal instanceof EntityTameable && ((EntityTameable) animal).isTamed()
                || animal instanceof AbstractHorse && ((AbstractHorse) animal).isTame();
    }

    public static boolean grown(EntityAnimal animal) {
        return AgeController.grown(animal);
    }

    // Tamed animals never go wild again; below the threshold they are grumpy instead and won't take orders.
    public static boolean grumpy(EntityAnimal animal) {
        return tamed(animal) && Tracked.traits(animal).map(traits -> !Familiarity.ready(traits.get(CARE).familiarity())).orElse(false);
    }
}
