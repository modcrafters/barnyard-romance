package net.modcrafters.minecraft.barnyardromance.feed;

import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.RandomPositionGenerator;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityChicken;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.pathfinding.Path;
import net.minecraft.pathfinding.PathPoint;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.modcrafters.minecraft.barnyardromance.advancement.BarnyardAdvancements;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.hearthlib.path.Reach;
import net.modcrafters.minecraft.hearthlib.util.ServerScoped;
import org.jspecify.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

// An animal MorningFeeding sent walks over to its feeding block, eats one item there and walks off to make room, as the
// newer versions' EatAtFeederGoal. The meal counts the moment it starts; the animal then stands a few seconds with its
// head down in the block, crumbs of the food at its mouth, before it goes, and a scare or a lead cuts that short
// without undoing the meal. It keeps the task while it walks off, so wandering can't turn it round at the block. If the
// crowd keeps it from the block for 30 seconds it eats where it stands when it's close, and otherwise rests a while
// before it's sent again. A panic stops the walk, and the next round sends it again. Every animal gets the task when it
// joins a world (FeedEvents), and it does nothing until the animal is sent: checking for that is only a map lookup.
public class EatAtFeederTask extends EntityAIBase {
    public static final int PRIORITY = 2;
    // Crumbs at its mouth this often, a munch this often, and a sheep's grazing nod (40 ticks long) this often.
    private static final int CRUMB_TICKS = 4;
    private static final int MUNCH_TICKS = 25;
    private static final int GRAZE_TICKS = 35;
    // The entity event that starts a sheep's grazing nod, as when it eats grass.
    private static final byte GRAZE_EVENT = 10;
    // The longest it keeps walking off before other tasks may have it.
    private static final int WALK_OFF_TICKS = 100;
    // A trip whose walk never got going (another task kept the animal busy, or it has no AI) is let go after this. A
    // trip that ends in a meal just before giving up runs on for the meal and the walk off, so this leaves room for them.
    private static final int FORGET_TICKS = FeederRules.GIVE_UP_TICKS + FeederRules.EAT_TICKS + WALK_OFF_TICKS + 2 * FeederRules.ROUND_TICKS;
    // Between path searches while it's still on its way and its path has run out.
    private static final int PATH_TICKS = 40;
    private static final int STEP_TICKS = 20;
    // How far past the block's reach the way to it may wander.
    private static final int DETOUR = 8;
    // How far it walks off once it has eaten.
    private static final int WALK_OFF = 5;
    private static final double WALK_OFF_AT_LEAST = 3.0;
    private static final int WALK_OFF_TRIES = 5;
    // The ways off it tries last, in degrees from straight away from the block.
    private static final int[] WALK_OFF_TURNS = {0, 45, -45, 90, -90, 135, -135, 180};
    private static final Map<EntityAnimal, Trip> TRIPS = ServerScoped.track(new WeakHashMap<>());
    private static final Map<EntityAnimal, Long> RESTING = ServerScoped.track(new WeakHashMap<>());
    private final EntityAnimal animal;
    // The game time of its last path search.
    private long pathed;
    // Fed and on its way off, until this game time at the latest. The task runs on while it does, and stopping leaves
    // the walk be.
    private boolean walkingOff;
    private long walkingOffUntil;
    // Until this game time it steps straight at the block, having found no way on from where it stood.
    private long stepping;
    // While it eats: when it's done (-1 when it isn't eating), and what it's eating, for the crumbs.
    private long eatingUntil = -1L;
    private ItemStack food = ItemStack.EMPTY;

    // over is set once it has eaten or given up. The trip is only forgotten when the task stops, so the animals still
    // counted as walking are never fewer than those with the task running. One walking off after its meal doesn't take
    // a walker's place (see headingTo).
    private static final class Trip {
        final BlockPos feeder;
        final long since;
        final boolean over;

        Trip(BlockPos feeder, long since, boolean over) {
            this.feeder = feeder;
            this.since = since;
            this.over = over;
        }
    }

    public EatAtFeederTask(EntityAnimal animal) {
        this.animal = animal;
        // Look too, so a watch-the-player task doesn't lift its head out of the block while it eats.
        setMutexBits(3);
    }

    // Sends the animal off to the block; it plans its path once the task starts.
    static void send(EntityAnimal animal, BlockPos feeder, long now) {
        RESTING.remove(animal);
        TRIPS.put(animal, new Trip(feeder.toImmutable(), now, false));
    }

    // Sent to a block and not yet back: the walk is under way, or about to be.
    public static boolean walking(EntityAnimal animal) {
        return TRIPS.containsKey(animal);
    }

    // The same, letting go of a trip whose walk never started.
    static boolean walking(EntityAnimal animal, long now) {
        Trip trip = TRIPS.get(animal);
        if (trip != null && now - trip.since > FORGET_TICKS) {
            TRIPS.remove(animal);
            return false;
        }
        return trip != null;
    }

    // Sent to a block and not done there: on its way, or eating. One walking off after its meal isn't.
    public static boolean onTheWay(EntityAnimal animal) {
        Trip trip = TRIPS.get(animal);
        return trip != null && !trip.over;
    }

    static boolean headingTo(EntityAnimal animal, BlockPos feeder) {
        Trip trip = TRIPS.get(animal);
        return trip != null && !trip.over && trip.feeder.equals(feeder);
    }

    static boolean resting(EntityAnimal animal, long now) {
        Long until = RESTING.get(animal);
        return until != null && now < until;
    }

    // A leashed, ridden or riding animal, or a pet told to sit, stays where it is.
    static boolean walks(EntityAnimal animal) {
        return !animal.isRiding() && !animal.isBeingRidden() && !animal.getLeashed()
                && !(animal instanceof EntityTameable && ((EntityTameable) animal).isSitting());
    }

    // As 1.12.2's panic task decides: hit by something in the last five seconds, or on fire.
    static boolean panicking(EntityAnimal animal) {
        return animal.getRevengeTarget() != null || animal.isBurning();
    }

    // From the animal's body to the block, so a big animal and a small one stand as near.
    public static boolean within(EntityAnimal animal, BlockPos feeder, double distance) {
        AxisAlignedBB body = animal.getEntityBoundingBox();
        return FeederRules.within(body.minX, body.minY, body.minZ, body.maxX, body.maxY, body.maxZ,
                feeder.getX(), feeder.getY(), feeder.getZ(), distance);
    }

    @Override
    public boolean shouldExecute() {
        Trip trip = TRIPS.get(animal);
        return trip != null && !trip.over && !panicking(animal);
    }

    @Override
    public boolean shouldContinueExecuting() {
        Trip trip = TRIPS.get(animal);
        if (trip == null || !animal.isEntityAlive() || panicking(animal)) {
            return false;
        }
        if (!trip.over) {
            return true;
        }
        return walkingOff && walks(animal) && !animal.getNavigator().noPath() && animal.world.getTotalWorldTime() < walkingOffUntil;
    }

    // It looks for a path on its first tick.
    @Override
    public void startExecuting() {
        pathed = animal.world.getTotalWorldTime() - PATH_TICKS;
        stepping = 0L;
        eatingUntil = -1L;
        food = ItemStack.EMPTY;
    }

    @Override
    public void updateTask() {
        Trip trip = TRIPS.get(animal);
        if (trip == null || trip.over || animal.world.isRemote) {
            return;
        }
        long now = animal.world.getTotalWorldTime();
        TileEntity entity = animal.world.getTileEntity(trip.feeder);
        // The block is gone, or the animal was put on a lead, mounted or told to sit on the way.
        if (!(entity instanceof FeederTile) || !walks(animal)) {
            end(trip);
            return;
        }
        FeederTile feeder = (FeederTile) entity;
        if (eatingUntil >= 0L) {
            if (now >= eatingUntil) {
                walkOff(trip.feeder);
                walkingOffUntil = now + WALK_OFF_TICKS;
                end(trip);
            } else {
                chew(trip.feeder, now);
            }
            return;
        }
        long clock = feeder.clock();
        // Fed by hand on the way, or the day ended (at midnight, or by sleeping): no meal from this trip.
        if (!FeederMeal.due(animal, clock)) {
            end(trip);
            return;
        }
        if (within(animal, trip.feeder, FeederRules.REACH)) {
            if (!eat(feeder, clock, now)) {
                end(trip);
            }
            return;
        }
        if (now - trip.since >= FeederRules.GIVE_UP_TICKS) {
            if (within(animal, trip.feeder, FeederRules.CLOSE_ENOUGH)) {
                if (eat(feeder, clock, now)) {
                    return;
                }
            } else {
                RESTING.put(animal, now + FeederRules.REST_TICKS);
            }
            end(trip);
            return;
        }
        if (now < stepping) {
            // The move helper only takes one tick's step at a time.
            animal.getMoveHelper().setMoveTo(trip.feeder.getX() + 0.5, animal.posY, trip.feeder.getZ() + 0.5, 1.0);
            return;
        }
        if (animal.getNavigator().noPath() && now - pathed >= PATH_TICKS && canPlan(animal)) {
            pathed = now;
            Path path = pathTo(animal, trip.feeder);
            animal.getNavigator().clearPath();
            if (path != null && path.getCurrentPathLength() > 1) {
                animal.getNavigator().setPath(path, 1.0);
            } else {
                // No way on from where it stands, as when it's wedged in a fence corner: a second's steps straight at
                // the block, and a new search from wherever that gets it.
                stepping = now + STEP_TICKS;
            }
        }
    }

    @Override
    public void resetTask() {
        eatingUntil = -1L;
        food = ItemStack.EMPTY;
        if (walkingOff) {
            walkingOff = false;
            TRIPS.remove(animal);
            return;
        }
        animal.getNavigator().clearPath();
        TRIPS.remove(animal);
    }

    // Its meal, if the block has food: it stops where it is and starts eating.
    private boolean eat(FeederTile feeder, long clock, long now) {
        ItemStack eaten = FeederMeal.eat(animal, feeder, clock);
        if (eaten.isEmpty()) {
            return false;
        }
        BarnyardAdvancements.feederMeal(animal);
        food = eaten;
        eatingUntil = now + FeederRules.EAT_TICKS;
        stepping = 0L;
        animal.getNavigator().clearPath();
        chew(feeder.getPos(), now);
        return true;
    }

    // A tick of eating: head down into the block (a sheep nods down to graze), crumbs of the food at its mouth, and now
    // and then a munch. The meal's first munch came with the meal.
    private void chew(BlockPos feeder, long now) {
        long into = FeederRules.EAT_TICKS - (eatingUntil - now);
        animal.getLookHelper().setLookPosition(feeder.getX() + 0.5, feeder.getY() + 0.4, feeder.getZ() + 0.5, 10.0F, animal.getVerticalFaceSpeed());
        if (animal instanceof EntitySheep && into % GRAZE_TICKS == 0) {
            animal.world.setEntityState(animal, GRAZE_EVENT);
        }
        if (into > 0 && into % MUNCH_TICKS == 0) {
            animal.playSound(SoundEvents.ENTITY_GENERIC_EAT, 1.0F, 1.0F);
        }
        if (into % CRUMB_TICKS == 0) {
            FeederMeal.crumbs(animal, food, 3);
        }
    }

    // Done eating, it walks off a little way to make room at the block for the next one.
    private void walkOff(BlockPos feeder) {
        animal.getNavigator().clearPath();
        Path way = wayOff(animal, feeder);
        walkingOff = way != null && animal.getNavigator().setPath(way, 1.0);
    }

    // Where it goes: to a random spot at least WALK_OFF_AT_LEAST from the block and from where it stands, that it can get
    // all the way to. Spots away from the block come first. With a fence at its back, every one of those is past the fence,
    // so then it looks all about. When no such spot turns up it goes straight away from the block, or, when a fence ends
    // that way too soon, the nearest way to it that gets it clear. A pen too small for any of them leaves straight away.
    public static @Nullable Path wayOff(EntityAnimal animal, BlockPos feeder) {
        Vec3d block = new Vec3d(feeder.getX() + 0.5, feeder.getY() + 0.5, feeder.getZ() + 0.5);
        for (int i = 0; i < 2 * WALK_OFF_TRIES; i++) {
            Vec3d spot = i < WALK_OFF_TRIES
                    ? RandomPositionGenerator.findRandomTargetBlockAwayFrom(animal, WALK_OFF, 2, block)
                    : RandomPositionGenerator.findRandomTarget(animal, WALK_OFF, 2);
            if (spot == null || Math.hypot(spot.x - block.x, spot.z - block.z) < WALK_OFF_AT_LEAST
                    || Math.hypot(spot.x - animal.posX, spot.z - animal.posZ) < WALK_OFF_AT_LEAST) {
                continue;
            }
            // A spot past a fence would leave it pressed against the fence, as close to the block as it was.
            Path path = animal.getNavigator().getPathToXYZ(spot.x, spot.y, spot.z);
            PathPoint end = path == null ? null : path.getFinalPathPoint();
            if (end != null && Math.abs(end.x - Math.floor(spot.x)) <= 1 && Math.abs(end.z - Math.floor(spot.z)) <= 1) {
                return path;
            }
        }
        double offX = animal.posX - block.x;
        double offZ = animal.posZ - block.z;
        double length = Math.sqrt(offX * offX + offZ * offZ);
        if (length < 1.0E-2) {
            return null;
        }
        Path straight = null;
        for (int turn : WALK_OFF_TURNS) {
            double angle = Math.atan2(offZ, offX) + Math.toRadians(turn);
            Path path = animal.getNavigator().getPathToXYZ(animal.posX + Math.cos(angle) * WALK_OFF, animal.posY,
                    animal.posZ + Math.sin(angle) * WALK_OFF);
            PathPoint end = path == null ? null : path.getFinalPathPoint();
            if (end != null && Math.hypot(end.x + 0.5 - block.x, end.z + 0.5 - block.z) >= WALK_OFF_AT_LEAST
                    && Math.hypot(end.x + 0.5 - animal.posX, end.z + 0.5 - animal.posZ) >= WALK_OFF_AT_LEAST) {
                return path;
            }
            if (turn == 0) {
                straight = path;
            }
        }
        return straight;
    }

    private void end(Trip trip) {
        TRIPS.put(animal, new Trip(trip.feeder, trip.since, true));
    }

    // A chicken flapping in the air can't plan a path yet; a duck on a pond plans from the water.
    private static boolean canPlan(EntityAnimal animal) {
        return animal.onGround || animal.isInWater() && !(animal instanceof EntityChicken);
    }

    // A path to any spot around the block, beside it or a step down for one up on something. A spot another animal
    // stands on is left to it, unless every one is taken. When no spot can be reached, a path that falls short is still
    // taken: closer is better, and close enough will do in the end.
    private static @Nullable Path pathTo(EntityAnimal animal, BlockPos feeder) {
        Set<BlockPos> spots = new HashSet<>();
        for (EnumFacing side : EnumFacing.Plane.HORIZONTAL) {
            BlockPos beside = feeder.offset(side);
            spots.add(beside);
            spots.add(beside.down());
            spots.add(beside.offset(side.rotateY()));
        }
        List<EntityAnimal> others = animal.world.getEntitiesWithinAABB(EntityAnimal.class, new AxisAlignedBB(feeder).grow(1.0),
                other -> other != animal);
        Set<BlockPos> free = new HashSet<>();
        for (BlockPos spot : spots) {
            AxisAlignedBB room = new AxisAlignedBB(spot);
            if (others.stream().noneMatch(other -> other.getEntityBoundingBox().intersects(room))) {
                free.add(spot);
            }
        }
        int range = BarnyardConfig.current().tuning().feederRange() + DETOUR;
        Path path = Reach.toOneOf(animal, feeder, free.isEmpty() ? spots : free, range);
        return path != null ? path : animal.getNavigator().getPathToPos(feeder);
    }
}
