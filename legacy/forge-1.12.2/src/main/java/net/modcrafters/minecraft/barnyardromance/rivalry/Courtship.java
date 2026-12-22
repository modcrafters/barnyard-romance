package net.modcrafters.minecraft.barnyardromance.rivalry;

import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityDonkey;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.world.WorldServer;
import net.modcrafters.minecraft.barnyardromance.api.Sex;
import net.modcrafters.minecraft.barnyardromance.core.Constants;
import net.modcrafters.minecraft.barnyardromance.core.age.AgeController;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.animal.Species;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.core.config.Tuning;
import net.modcrafters.minecraft.barnyardromance.core.data.Tracked;
import net.modcrafters.minecraft.barnyardromance.familiarity.Familiarity;
import net.modcrafters.minecraft.barnyardromance.seasons.SeasonFactors;
import net.modcrafters.minecraft.barnyardromance.vigour.VigourActions;
import net.modcrafters.minecraft.hearthlib.path.Reach;
import net.modcrafters.minecraft.hearthlib.util.ServerScoped;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.DoubleSupplier;

import static net.modcrafters.minecraft.barnyardromance.familiarity.FamiliaritySlices.CARE;

// Only females fall in love. When one does, the males who could have her are looked over and one is chosen; only he
// is put in love, quietly (no hearts), so the mating tasks pair the two and MatingGate accepts no one else. A male
// mates only while he can pay its Vigour (and, hungry, its health), and pays when they breed. Two or more rivals of a
// species that fights may fight over her instead (see CourtshipRules). Nothing here is saved: love lasts half a minute.
public final class Courtship {
    private static final int CHECK_TICKS = 20;
    private static final long FORGET_TICKS = 6_000L;
    private static final double WALK_OVER_DISTANCE = 6.0;

    private static final class State {
        final long startedAt;
        UUID chosen;
        boolean rolled;
        // Her love time while males fight over her, or -1 when it's counting down as usual.
        int held = -1;

        State(long startedAt) {
            this.startedAt = startedAt;
        }
    }

    // Only the server thread uses these.
    private static final Map<UUID, State> STATES = ServerScoped.track(new HashMap<>());
    // Each chosen male and the female he was chosen for.
    private static final Map<UUID, UUID> CHOSEN_FOR = ServerScoped.track(new HashMap<>());

    private Courtship() {
    }

    // A tracked female has just fallen in love.
    public static void start(EntityAnimal female) {
        if (!female.world.isRemote && isTracked(female, Sex.FEMALE)) {
            court(female, female.getRNG()::nextDouble);
        }
    }

    // Every pair of rivals rolls the same; for tests.
    public static void court(EntityAnimal female, double roll) {
        court(female, () -> roll);
    }

    // Each roll decides a fight between a pair of rivals (below rivalFightChance means a fight); pairs only roll once
    // per love, so a female who is looked at again later gets the closest male left.
    public static void court(EntityAnimal female, DoubleSupplier rolls) {
        try {
            long now = female.world.getTotalWorldTime();
            forgetOld(now);
            State state = STATES.get(female.getUniqueID());
            if (state == null) {
                state = new State(now);
                STATES.put(female.getUniqueID(), state);
            }
            if (state.chosen != null) {
                return;
            }
            Tuning tuning = BarnyardConfig.current().tuning();
            int range = tuning.matingRange();
            boolean fights = !state.rolled && BarnyardConfig.current().fightsFor(Species.id(female));
            CourtshipRules.Outcome<EntityAnimal> outcome = CourtshipRules.decide(candidates(female, range),
                    male -> Reach.canWalk(male, female, range), fights, rolls, Math.min(1.0, tuning.rivalFightChance() * SeasonFactors.fightFactor(female)));
            state.rolled |= outcome.rolled();
            for (CourtshipRules.Pair<EntityAnimal> pair : outcome.fights()) {
                fightStarted(female, pair.a(), pair.b());
            }
            if (outcome.mate() != null) {
                choose(female, state, outcome.mate());
            }
        } catch (RuntimeException exception) {
            Constants.LOG.error("Failed to find a mate for a {}", Species.id(female), exception);
        }
    }

    // A female in love is courted, wherever her love came from, and looked at again now and then while she waits; one
    // whose love has ended is let go.
    public static void tick(EntityAnimal animal) {
        State state = STATES.get(animal.getUniqueID());
        if (state == null) {
            if (animal.isInLove() && isTracked(animal, Sex.FEMALE)) {
                court(animal, animal.getRNG()::nextDouble);
            }
            return;
        }
        if (state.held > 0 && animal.isInLove()) {
            animal.inLove = state.held;
        }
        if ((animal.ticksExisted + animal.getEntityId()) % CHECK_TICKS != 0) {
            return;
        }
        if (!animal.isInLove() || !animal.isEntityAlive()) {
            end(animal.getUniqueID());
            return;
        }
        if (state.chosen != null) {
            Entity male = ((WorldServer) animal.world).getEntityFromUuid(state.chosen);
            if (male instanceof EntityAnimal && male.isEntityAlive() && ((EntityAnimal) male).isInLove()) {
                walkOver((EntityAnimal) male, animal);
                return;
            }
            CHOSEN_FOR.remove(state.chosen);
            state.chosen = null;
        }
        court(animal, animal.getRNG()::nextDouble);
    }

    public static boolean chosen(EntityAnimal female, EntityAnimal male) {
        State state = STATES.get(female.getUniqueID());
        return state != null && male.getUniqueID().equals(state.chosen);
    }

    // A male in love for a female: his love is the courtship's, not his own.
    public static boolean isChosen(EntityAnimal male) {
        return CHOSEN_FOR.containsKey(male.getUniqueID());
    }

    // Called as a pair breeds, from wherever the breeding happens. Only a chosen pair is charged, and only once.
    public static void mated(EntityAnimal self, EntityAnimal partner) {
        try {
            EntityAnimal female = isTracked(self, Sex.FEMALE) ? self : partner;
            EntityAnimal male = female == self ? partner : self;
            if (!chosen(female, male)) {
                return;
            }
            end(female.getUniqueID());
            Tuning tuning = BarnyardConfig.current().tuning();
            VigourActions.pay(male, tuning.vigourPerMating() * SeasonFactors.matingCostFactor(male), tuning.hungryMatingHealth());
        } catch (RuntimeException exception) {
            Constants.LOG.error("Failed to charge a {} for mating", Species.id(self), exception);
        }
    }

    // Vigour is a male's only limit, so he gets no breeding rest; a female rests as she always has.
    public static int restAfterMating(EntityAnimal animal, int rest) {
        return isTracked(animal, Sex.MALE) ? 0 : rest;
    }

    // The males who could mate with her now, closest first, before anyone checks they can walk to her.
    private static List<EntityAnimal> candidates(EntityAnimal female, int range) {
        List<EntityAnimal> males = new ArrayList<>();
        for (EntityAnimal male : female.world.getEntitiesWithinAABB(EntityAnimal.class, female.getEntityBoundingBox().grow(range))) {
            if (male != female && male.isEntityAlive() && !male.isChild() && sameKind(female, male) && available(female, male)) {
                males.add(male);
            }
        }
        males.sort(Comparator.comparingDouble(male -> male.getDistanceSq(female)));
        return males;
    }

    // Two rivals fight over her; her love waits for them.
    static void fightStarted(EntityAnimal female, EntityAnimal a, EntityAnimal b) {
        Fights.start(a, b, female.getUniqueID());
        holdLove(female);
    }

    // While held, her love doesn't run out; once let go it counts down from where it stood.
    public static void holdLove(EntityAnimal female) {
        State state = STATES.get(female.getUniqueID());
        if (state != null) {
            state.held = Math.max(1, female.inLove);
        }
    }

    static void releaseLove(UUID female) {
        State state = STATES.get(female);
        if (state != null) {
            state.held = -1;
        }
    }

    // The male who won a fight over her gets her, if she's still waiting and he can still have her.
    public static void offerWinner(EntityAnimal female, EntityAnimal winner) {
        try {
            State state = STATES.get(female.getUniqueID());
            if (state == null || state.chosen != null || !female.isInLove()) {
                return;
            }
            int range = BarnyardConfig.current().tuning().matingRange();
            if (sameKind(female, winner) && available(female, winner) && Reach.canWalk(winner, female, range)) {
                choose(female, state, winner);
            }
        } catch (RuntimeException exception) {
            Constants.LOG.error("Failed to give a {} the winner of a fight", Species.id(female), exception);
        }
    }

    // A grown, familiar male who isn't fighting, resting, chosen for another female or short of the Vigour (or,
    // hungry, the health) to mate.
    private static boolean available(EntityAnimal female, EntityAnimal male) {
        Optional<AnimalTraits> traits = Tracked.traits(male);
        if (!traits.isPresent() || traits.get().sex() != Sex.MALE || !AgeController.grown(male)
                || !Familiarity.ready(traits.get().get(CARE).familiarity()) || male.getGrowingAge() != 0) {
            return false;
        }
        UUID taken = CHOSEN_FOR.get(male.getUniqueID());
        if (taken != null && !taken.equals(female.getUniqueID())) {
            return false;
        }
        if (Fights.fighting(male)) {
            return false;
        }
        Tuning tuning = BarnyardConfig.current().tuning();
        return VigourActions.canPay(male, tuning.vigourPerMating() * SeasonFactors.matingCostFactor(male), tuning.hungryMatingHealth());
    }

    private static void choose(EntityAnimal female, State state, EntityAnimal male) {
        state.chosen = male.getUniqueID();
        CHOSEN_FOR.put(male.getUniqueID(), female.getUniqueID());
        male.inLove = Math.max(1, female.inLove);
        walkOver(male, female);
    }

    // The mating task only looks about 8 blocks for a partner, and a chosen male can be farther off, so he walks over
    // until they're close enough for it to take it from there.
    private static void walkOver(EntityAnimal male, EntityAnimal female) {
        if (male.getDistanceSq(female) > WALK_OVER_DISTANCE * WALK_OVER_DISTANCE) {
            male.getNavigator().tryMoveToEntityLiving(female, 1.0);
        }
    }

    private static void end(UUID female) {
        State state = STATES.remove(female);
        if (state != null && state.chosen != null) {
            CHOSEN_FOR.remove(state.chosen, female);
        }
    }

    // Females whose chunk unloaded while they were in love are never ticked again; a clock from another world or set
    // back lets go too.
    private static void forgetOld(long now) {
        STATES.entrySet().removeIf(entry -> {
            boolean old = entry.getValue().startedAt < now - FORGET_TICKS || entry.getValue().startedAt > now;
            if (old && entry.getValue().chosen != null) {
                CHOSEN_FOR.remove(entry.getValue().chosen, entry.getKey());
            }
            return old;
        });
    }

    // A horse and a donkey of opposite sexes make a mule, as vanilla allows.
    private static boolean sameKind(EntityAnimal female, EntityAnimal male) {
        if (female.getClass() == male.getClass()) {
            return true;
        }
        return (female instanceof EntityHorse || female instanceof EntityDonkey) && (male instanceof EntityHorse || male instanceof EntityDonkey);
    }

    private static boolean isTracked(EntityAnimal animal, Sex sex) {
        Optional<AnimalTraits> traits = Tracked.traits(animal);
        return traits.isPresent() && traits.get().sex() == sex;
    }
}
