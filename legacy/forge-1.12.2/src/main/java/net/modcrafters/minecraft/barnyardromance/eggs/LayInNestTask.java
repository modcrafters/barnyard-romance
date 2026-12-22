package net.modcrafters.minecraft.barnyardromance.eggs;

import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityChicken;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.item.ItemStack;
import net.minecraft.pathfinding.Path;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.modcrafters.minecraft.hearthlib.path.Reach;
import net.modcrafters.minecraft.hearthlib.util.ServerScoped;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;

// A hen with eggs due walks to the nesting box EggLaying picked and goes in to lay them all, as the newer versions'
// LayInNestGoal. If the box is taken or full when she gets there she looks once more; if she can't get anywhere in time
// she lays on the ground where she is. Every animal gets the task when it joins a world (EggEvents), so turning eggs on
// for a species works without a respawn; it does nothing until EggLaying sends the animal on a trip.
public class LayInNestTask extends EntityAIBase {
    public static final int PRIORITY = 2;
    private static final int GIVE_UP_TICKS = 600;
    // From the box to anywhere she can stop on a spot beside it.
    private static final double REACH_SQR = 2.0 * 2.0;
    // How far past the box's range the way to it may wander.
    private static final int DETOUR = 8;
    private static final Map<EntityAnimal, Trip> TRIPS = ServerScoped.track(new WeakHashMap<>());

    private final EntityAnimal hen;

    // planned is false until she has a path, which can only be worked out once she's on the ground.
    private static final class Trip {
        final List<ItemStack> eggs;
        final BlockPos box;
        final long since;
        final boolean retried;
        final boolean planned;

        Trip(List<ItemStack> eggs, BlockPos box, long since, boolean retried, boolean planned) {
            this.eggs = Collections.unmodifiableList(new ArrayList<>(eggs));
            this.box = box.toImmutable();
            this.since = since;
            this.retried = retried;
            this.planned = planned;
        }

        Trip withPlanned() {
            return new Trip(eggs, box, since, retried, true);
        }
    }

    public LayInNestTask(EntityAnimal hen) {
        this.hen = hen;
        setMutexBits(1);
    }

    // Only species that lay by the mod's rules walk to a box, and a hen that's leashed, ridden, riding or told to sit
    // stays where she is.
    public static boolean walks(EntityAnimal hen) {
        return EggLaying.laysEggs(hen) && !hen.isRiding() && !hen.isBeingRidden() && !hen.getLeashed()
                && !(hen instanceof EntityTameable && ((EntityTameable) hen).isSitting());
    }

    // A duck on a pond is never on the ground, so she plans from the water. Chickens keep waiting to land.
    private static boolean canPlan(EntityAnimal hen) {
        return hen.onGround || hen.isInWater() && !(hen instanceof EntityChicken);
    }

    // Starts her off towards the box if she can get there. A hen flapping in the air can't plan a path yet, so she sets
    // off anyway and finds her way once she lands, or gives up in time.
    public static boolean headFor(EntityAnimal hen, List<ItemStack> eggs, BlockPos box, long now, boolean retried) {
        boolean ready = canPlan(hen);
        Path path = ready ? pathTo(hen, box) : null;
        if (ready && path == null) {
            return false;
        }
        Trip trip = new Trip(eggs, box, now, retried, path != null);
        TRIPS.put(hen, trip);
        EggLaying.setCarried(hen, trip.eggs);
        if (path != null) {
            hen.getNavigator().setPath(path, 1.0);
        }
        return true;
    }

    // A path to a spot beside the box, never the box itself: no hen can stand on it once a fence or anything else is on
    // it.
    private static @Nullable Path pathTo(EntityAnimal hen, BlockPos box) {
        return Reach.toSideOf(hen, box, EggLaying.settings(hen).boxRange() + DETOUR);
    }

    // Her eggs stop being hers to carry too, before a box saves her with them.
    private static void endTrip(EntityAnimal hen) {
        TRIPS.remove(hen);
        EggLaying.setCarried(hen, Collections.emptyList());
    }

    public static Optional<BlockPos> target(EntityAnimal hen) {
        Trip trip = TRIPS.get(hen);
        return trip == null ? Optional.empty() : Optional.of(trip.box);
    }

    @Override
    public boolean shouldExecute() {
        return TRIPS.containsKey(hen);
    }

    @Override
    public boolean shouldContinueExecuting() {
        return TRIPS.containsKey(hen) && hen.isEntityAlive();
    }

    @Override
    public void updateTask() {
        Trip trip = TRIPS.get(hen);
        if (trip == null || hen.world.isRemote) {
            return;
        }
        long now = hen.world.getTotalWorldTime();
        // Put on a lead or ridden on her way, or too long about it: she lays where she is.
        if (!walks(hen) || now - trip.since > GIVE_UP_TICKS) {
            layHere(trip);
            return;
        }
        if (!trip.planned) {
            if (!canPlan(hen)) {
                return;
            }
            Path path = pathTo(hen, trip.box);
            if (path == null) {
                endTrip(hen);
                lookElsewhere(trip);
                return;
            }
            TRIPS.put(hen, trip.withPlanned());
            hen.getNavigator().setPath(path, 1.0);
            return;
        }
        if (hen.getDistanceSq(trip.box.getX() + 0.5, trip.box.getY(), trip.box.getZ() + 0.5) > REACH_SQR) {
            if (hen.getNavigator().noPath()) {
                Path again = pathTo(hen, trip.box);
                if (again != null) {
                    hen.getNavigator().setPath(again, 1.0);
                }
            }
            return;
        }
        endTrip(hen);
        TileEntity box = hen.world.getTileEntity(trip.box);
        if (box instanceof NestingBoxTile && ((NestingBoxTile) box).enter(hen, trip.eggs, now)) {
            return;
        }
        lookElsewhere(trip);
    }

    private void layHere(Trip trip) {
        endTrip(hen);
        EggLaying.resume(hen);
        EggLaying.layOnGround(hen, trip.eggs.size());
    }

    // The box can't be reached, or was taken or filled on the way: one more look, then the ground.
    private void lookElsewhere(Trip trip) {
        if (trip.retried || !EggLaying.headForBox(hen, trip.eggs, Collections.singleton(trip.box), true)) {
            EggLaying.resume(hen);
            EggLaying.layOnGround(hen, trip.eggs.size());
        }
    }

    @Override
    public void resetTask() {
        hen.getNavigator().clearPath();
    }
}
