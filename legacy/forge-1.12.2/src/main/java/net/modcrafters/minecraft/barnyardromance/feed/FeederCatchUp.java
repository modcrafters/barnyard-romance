package net.modcrafters.minecraft.barnyardromance.feed;

import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.data.Tracked;
import net.modcrafters.minecraft.barnyardromance.familiarity.Familiarity;
import net.modcrafters.minecraft.barnyardromance.familiarity.FamiliarityCare;
import net.modcrafters.minecraft.barnyardromance.familiarity.api.UpkeepOutcome;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalLong;
import java.util.UUID;

import static net.modcrafters.minecraft.barnyardromance.familiarity.FamiliaritySlices.CARE;

// A feeding block settling the days its herd missed, as the newer versions' FeederCatchUp: day by day across the whole
// herd so the food is shared fairly. On the first day every member eats while there's food, then the second day, and
// so on. When the food runs out partway through a day, the members that came first that day ate, so the most it's
// ever uneven is one day. Nobody walks: that's taken to have happened. The work is spread over ticks so a big herd
// never makes a lag spike.
public final class FeederCatchUp {
    // A member that has finished, or left the job, is never due again.
    private static final long OUT = Long.MIN_VALUE;
    private final long today;
    // Days up to this one were spent with the block loaded, when the herd could walk over and eat from it, so the
    // block hands out no food for them now. The live day itself only if the block ran on to its end (liveDayFed).
    private final long liveDay;
    private final boolean liveDayFed;
    private final List<UUID> members;
    // The day each member settles next.
    private final long[] next;
    // Hunger damage owed this tick, dealt in one blow per animal at the end of it, as a lone settle deals it.
    private final Map<UUID, Float> owed = new LinkedHashMap<>();
    private long day;
    private int at;
    private int left;

    private FeederCatchUp(long today, long liveDay, boolean liveDayFed, List<UUID> members, long[] next) {
        this.today = today;
        this.liveDay = liveDay;
        this.liveDayFed = liveDayFed;
        this.members = members;
        this.next = next;
        this.left = members.size();
        long first = today;
        for (long from : next) {
            first = Math.min(first, from);
        }
        this.day = first;
    }

    // Gathers the members loaded now that have days before today to settle. The config may count fewer days than were
    // missed; familiarity passes over the ones it doesn't at once, as a lone settle passes them over.
    static FeederCatchUp start(FeederTile feeder, long today, long liveDay, boolean liveDayFed) {
        List<UUID> members = new ArrayList<>();
        List<Long> from = new ArrayList<>();
        for (UUID id : feeder.herd()) {
            EntityAnimal animal = loaded(feeder.getWorld(), id);
            AnimalTraits traits = animal == null ? null : Tracked.traits(animal).orElse(null);
            // A nursing baby is fed by its mother, so it never goes hungry.
            if (traits == null || animal.isChild()) {
                continue;
            }
            OptionalLong first = FamiliarityCare.catchUpFrom(animal, traits, today);
            if (first.isPresent()) {
                members.add(id);
                from.add(first.getAsLong());
            }
        }
        long[] next = new long[from.size()];
        for (int i = 0; i < next.length; i++) {
            next[i] = from.get(i);
        }
        return new FeederCatchUp(today, liveDay, liveDayFed, members, next);
    }

    long today() {
        return today;
    }

    // Settles up to budget animal-days, day first, then member. True once every day before today is done.
    boolean step(FeederTile feeder, int budget) {
        int work = budget;
        while (work > 0 && left > 0 && day < today) {
            if (at >= members.size()) {
                day++;
                at = 0;
                continue;
            }
            int member = at++;
            if (next[member] == day) {
                work--;
                settle(feeder, member);
            }
        }
        pay(feeder.getWorld());
        return left == 0 || day >= today;
    }

    private void settle(FeederTile feeder, int member) {
        UUID id = members.get(member);
        EntityAnimal animal = loaded(feeder.getWorld(), id);
        AnimalTraits traits = animal == null ? null : Tracked.traits(animal).orElse(null);
        // Dead, unloaded, out of the herd, or settled by something else since: it settles alone later, from the day it
        // has reached.
        if (traits == null || animal.isChild() || !feeder.herdHolds(id) || traits.get(CARE).hunger().settledDay() != day) {
            leave(member);
            return;
        }
        // A meal it had that day before the pen unloaded counts. Otherwise a member still familiar enough eats from the
        // block, on days the pen wasn't loaded to feed itself.
        boolean ate = traits.get(CARE).hunger().lastAteDay() == day;
        boolean eats = !ate && unfedDay(feeder, animal) && Familiarity.ready(traits.get(CARE).familiarity()) && feeder.food() > 0;
        float owing = owed.containsKey(id) ? owed.get(id) : 0f;
        // The hungry days before a meal (only when food came in partway through) hurt before it heals.
        if (eats && owing > 0f) {
            owed.remove(id);
            FamiliarityCare.toll(animal, owing, false, true);
            owing = 0f;
            if (!animal.isEntityAlive()) {
                leave(member);
                return;
            }
            traits = Tracked.traits(animal).orElse(traits);
        }
        ItemStack meal = eats ? feeder.takeOne() : ItemStack.EMPTY;
        boolean fromBlock = !meal.isEmpty();
        ate |= fromBlock;
        UpkeepOutcome outcome = FamiliarityCare.settleDay(animal, traits, day, ate, fromBlock ? feeder.kind().id() : null, owing);
        if (fromBlock) {
            FeederMeal.heal(animal, meal);
        }
        if (day + 1L >= today) {
            leave(member);
        } else {
            next[member] = day + 1L;
        }
        if (outcome.escapes()) {
            owed.remove(id);
            FamiliarityCare.toll(animal, owing + outcome.damage(), true, true);
        } else if (outcome.damage() > 0f) {
            owed.put(id, owing + outcome.damage());
        }
    }

    // A day the morning feeding didn't have, for this member (see FeederRules.unfedDay).
    private boolean unfedDay(FeederTile feeder, EntityAnimal animal) {
        boolean sittingOutOfReach = animal instanceof EntityTameable && ((EntityTameable) animal).isSitting()
                && !EatAtFeederTask.within(animal, feeder.getPos(), FeederRules.SITTING_REACH);
        return FeederRules.unfedDay(day, liveDay, liveDayFed, sittingOutOfReach);
    }

    private void leave(int member) {
        next[member] = OUT;
        left--;
    }

    private void pay(World world) {
        for (Map.Entry<UUID, Float> debt : owed.entrySet()) {
            EntityAnimal animal = loaded(world, debt.getKey());
            if (animal != null) {
                FamiliarityCare.toll(animal, debt.getValue(), false, true);
            }
        }
        owed.clear();
    }

    private static @Nullable EntityAnimal loaded(World world, UUID id) {
        Entity entity = world instanceof WorldServer ? ((WorldServer) world).getEntityFromUuid(id) : null;
        return entity instanceof EntityAnimal && entity.isEntityAlive() ? (EntityAnimal) entity : null;
    }
}
