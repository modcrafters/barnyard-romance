package net.modcrafters.minecraft.barnyardromance.familiarity;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.pathfinding.Path;
import net.minecraft.pathfinding.PathNavigate;
import net.minecraft.pathfinding.PathPoint;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.modcrafters.minecraft.barnyardromance.core.data.AnimalStore;
import net.modcrafters.minecraft.hearthlib.path.Reach;
import net.modcrafters.minecraft.hearthlib.util.ServerScoped;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import static net.modcrafters.minecraft.barnyardromance.familiarity.FamiliaritySlices.CARE;

// A neglected animal running off, as the newer versions' Escapes. Penned in, it walks up to the fence or wall in the
// way and leaps it; free, it just wanders away. Where "outside" is takes a few dozen path searches, made once when it
// sets off (at most once a day); after that only the leap is looked after tick by tick. A neglected pen catching up, or
// midnight on a big one, can send many off at once, so they queue and only STARTS_PER_TICK set off in a world each
// tick. A runaway in progress lives only while the animal is loaded.
public final class Escapes {
    // Spots are sampled on rings this far out, 16 to a ring, but only 6 on the farthest: each is a search, and a free
    // animal reaches most of them.
    private static final int[] RINGS = {4, 8, 12};
    private static final int SAMPLES = 16;
    private static final int FAR_SAMPLES = 6;
    // Runaways that work out their way out in one world in one game tick.
    public static final int STARTS_PER_TICK = 2;
    // A queued runaway that is never ticked again (unloaded or dead) is forgotten after this long.
    private static final long QUEUE_TICKS = 1_200L;
    // The farthest ring, with room to climb or drop a little on the way.
    private static final int RANGE = 16;
    private static final double WALK_SPEED = 1.0;
    // A fence is a block and a half high, so a normal jump won't do. The sideways speed is held while it rises, which
    // carries it about three blocks: over a fence two blocks off, or one it's pressed against.
    private static final double LEAP_UP = 0.6;
    private static final double LEAP_SPEED = 0.3;
    // It leaps once it's this close to where its walk toward the outside ends, beside the fence.
    private static final double LEAP_FROM = 1.5;
    private static final long GIVE_UP_TICKS = 200L;

    private enum Stage {
        // Waiting for its turn to set off, and, if it's off the ground, where no path can be found, to land.
        QUEUED,
        APPROACH,
        LEAP
    }

    private static final class Escape {
        final Stage stage;
        final @Nullable BlockPos outside;
        final @Nullable Path path;
        final Vec3d heading;
        final boolean catchingUp;
        final long until;

        Escape(Stage stage, @Nullable BlockPos outside, @Nullable Path path, Vec3d heading, boolean catchingUp, long until) {
            this.stage = stage;
            this.outside = outside;
            this.path = path;
            this.heading = heading;
            this.catchingUp = catchingUp;
            this.until = until;
        }
    }

    private static final class Way {
        final BlockPos spot;
        final boolean penned;

        Way(BlockPos spot, boolean penned) {
            this.spot = spot;
            this.penned = penned;
        }
    }

    // How many runaways have set off in a world this game tick.
    private static final class Starts {
        final long tick;
        final int count;

        Starts(long tick, int count) {
            this.tick = tick;
            this.count = count;
        }
    }

    private static final Map<UUID, Escape> RUNNING = ServerScoped.track(new ConcurrentHashMap<>());
    private static final Map<Integer, Starts> STARTS = ServerScoped.track(new ConcurrentHashMap<>());

    private Escapes() {
    }

    // catchingUp is true when the escape was worked out for days spent away, with no one there to see it go. It is
    // marked as run away at once, and sets off when its turn comes (see tick). A lead or a rider holds it where it is,
    // so it doesn't run away today and is still cared for.
    public static void runAway(EntityAnimal animal, boolean catchingUp) {
        if (held(animal)) {
            return;
        }
        AnimalStore.get(animal).ifPresent(traits -> {
            FamiliarityState care = traits.get(CARE);
            AnimalStore.set(animal, traits.with(CARE, care.withUpkeep(care.upkeep().runAway())));
        });
        long now = animal.world.getTotalWorldTime();
        // Escapes cut short by an unload or a death are never ticked again.
        RUNNING.values().removeIf(escape -> now > escape.until);
        RUNNING.put(animal.getUniqueID(), new Escape(Stage.QUEUED, null, null, Vec3d.ZERO, catchingUp, now + QUEUE_TICKS));
    }

    // Still waiting for its turn to set off.
    public static boolean queued(EntityAnimal animal) {
        Escape escape = RUNNING.get(animal.getUniqueID());
        return escape != null && escape.stage == Stage.QUEUED;
    }

    // Every server tick, for every animal; it does nothing unless this one is running away.
    public static void tick(EntityAnimal animal) {
        if (RUNNING.isEmpty()) {
            return;
        }
        Escape escape = RUNNING.get(animal.getUniqueID());
        if (escape == null) {
            return;
        }
        World world = animal.world;
        boolean late = world.getTotalWorldTime() > escape.until;
        if (!animal.isEntityAlive() || late && escape.stage != Stage.APPROACH) {
            RUNNING.remove(animal.getUniqueID());
            return;
        }
        switch (escape.stage) {
            case QUEUED:
                // Leashed or mounted while it waited: it stays where it's held, cared for after all, and leaves the
                // tick's starts to the others.
                if (held(animal)) {
                    RUNNING.remove(animal.getUniqueID());
                    AnimalStore.get(animal).ifPresent(traits -> {
                        FamiliarityState care = traits.get(CARE);
                        AnimalStore.set(animal, traits.with(CARE, care.withUpkeep(care.upkeep().caredFor())));
                    });
                } else if (canSearch(animal) && takeStart(world)) {
                    RUNNING.remove(animal.getUniqueID());
                    setOff(animal, escape.catchingUp);
                }
                break;
            case APPROACH:
                approach(animal, escape, late);
                break;
            case LEAP:
                fly(animal, escape);
                break;
            default:
                break;
        }
    }

    // One of this tick's starts in the world, if any are left.
    private static boolean takeStart(World world) {
        long now = world.getTotalWorldTime();
        int dimension = world.provider.getDimension();
        Starts last = STARTS.get(dimension);
        int count = last != null && last.tick == now ? last.count : 0;
        if (count >= STARTS_PER_TICK) {
            return false;
        }
        STARTS.put(dimension, new Starts(now, count + 1));
        return true;
    }

    // The give-up timer of the walk to the fence starts here, when it sets off, not when it was queued.
    private static void setOff(EntityAnimal animal, boolean catchingUp) {
        Way way = way(animal);
        if (way == null) {
            return;
        }
        BlockPos spot = way.spot;
        PathNavigate navigation = animal.getNavigator();
        if (!way.penned) {
            navigation.tryMoveToXYZ(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, WALK_SPEED);
            return;
        }
        if (catchingUp) {
            navigation.clearPath();
            animal.setPositionAndUpdate(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5);
            return;
        }
        // Its walk toward the spot ends at the fence in the way, which is where it leaps from.
        navigation.tryMoveToXYZ(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, WALK_SPEED);
        Path path = navigation.getPath();
        if (path == null || path.isFinished() || nearEnd(animal, path)) {
            leap(animal, spot);
        } else {
            RUNNING.put(animal.getUniqueID(), new Escape(Stage.APPROACH, spot, path, Vec3d.ZERO, false,
                    animal.world.getTotalWorldTime() + GIVE_UP_TICKS));
        }
    }

    // Walks the path it was given; another task that takes the navigation over is given the same path back, which
    // needs no new search. If it can't get there in time it leaps from where it is.
    private static void approach(EntityAnimal animal, Escape escape, boolean late) {
        Path path = escape.path;
        BlockPos outside = escape.outside;
        if (path == null || outside == null) {
            RUNNING.remove(animal.getUniqueID());
            return;
        }
        if (late || path.isFinished() || nearEnd(animal, path)) {
            leap(animal, outside);
        } else if (animal.getNavigator().getPath() != path) {
            animal.getNavigator().setPath(path, WALK_SPEED);
        }
    }

    private static void leap(EntityAnimal animal, BlockPos outside) {
        double dx = outside.getX() + 0.5 - animal.posX;
        double dz = outside.getZ() + 0.5 - animal.posZ;
        double length = Math.sqrt(dx * dx + dz * dz);
        if (length < 1.0e-3) {
            RUNNING.remove(animal.getUniqueID());
            return;
        }
        Vec3d heading = new Vec3d(dx / length * LEAP_SPEED, 0.0, dz / length * LEAP_SPEED);
        animal.getNavigator().clearPath();
        animal.motionX = heading.x;
        animal.motionY = LEAP_UP;
        animal.motionZ = heading.z;
        animal.velocityChanged = true;
        RUNNING.put(animal.getUniqueID(), new Escape(Stage.LEAP, outside, null, heading, false, animal.world.getTotalWorldTime() + GIVE_UP_TICKS));
    }

    // While it rises it keeps its speed, even after bumping into the fence low down; once it lands (or splashes down)
    // it walks on.
    private static void fly(EntityAnimal animal, Escape escape) {
        if (animal.motionY > 0.0 && !animal.isInWater() && !animal.isInLava()) {
            animal.motionX = escape.heading.x;
            animal.motionZ = escape.heading.z;
        } else if (canSearch(animal)) {
            RUNNING.remove(animal.getUniqueID());
            BlockPos outside = escape.outside;
            if (outside != null) {
                animal.getNavigator().tryMoveToXYZ(outside.getX() + 0.5, outside.getY(), outside.getZ() + 0.5, WALK_SPEED);
            }
        }
    }

    // It's free if it can walk to any spot on the farthest ring; then it wanders off there, in no particular direction.
    // Otherwise it's penned in, and the nearest spot it can't walk to is outside. With nothing outside and nothing far,
    // it wanders to the farthest spot it can reach.
    private static @Nullable Way way(EntityAnimal animal) {
        List<List<BlockPos>> rings = new ArrayList<>();
        for (int i = 0; i < RINGS.length; i++) {
            rings.add(ring(animal, RINGS[i], i == RINGS.length - 1 ? FAR_SAMPLES : SAMPLES));
        }
        List<BlockPos> far = rings.get(rings.size() - 1);
        int start = far.isEmpty() ? 0 : animal.getRNG().nextInt(far.size());
        for (int i = 0; i < far.size(); i++) {
            BlockPos spot = far.get((start + i) % far.size());
            if (Reach.canWalkTo(animal, spot, RANGE)) {
                return new Way(spot, false);
            }
        }
        BlockPos farthest = null;
        for (int ring = 0; ring < rings.size(); ring++) {
            boolean last = ring == rings.size() - 1;
            List<BlockPos> outside = new ArrayList<>();
            for (BlockPos spot : rings.get(ring)) {
                // Nothing on the far ring could be reached, or it would have been taken above.
                if (last || !Reach.canWalkTo(animal, spot, RANGE)) {
                    outside.add(spot);
                } else if (farthest == null || distance(animal, spot) > distance(animal, farthest)) {
                    farthest = spot;
                }
            }
            if (!outside.isEmpty()) {
                return new Way(nearest(animal, outside), true);
            }
        }
        return farthest == null ? null : new Way(farthest, false);
    }

    // The nearest of the spots, taking first those with nothing taller than a fence in the way, so it leaps the fence
    // rather than into the house wall behind it.
    private static BlockPos nearest(EntityAnimal animal, List<BlockPos> spots) {
        return spots.stream()
                .min(Comparator.<BlockPos>comparingInt(spot -> leapable(animal, spot) ? 0 : 1)
                        .thenComparingDouble(spot -> distance(animal, spot)))
                .orElseThrow(IllegalStateException::new);
    }

    // The two blocks above its feet are clear all the way there, so what's in the way is no higher than a fence.
    private static boolean leapable(EntityAnimal animal, BlockPos spot) {
        double dx = spot.getX() + 0.5 - animal.posX;
        double dz = spot.getZ() + 0.5 - animal.posZ;
        double length = Math.sqrt(dx * dx + dz * dz);
        int y = MathHelper.floor(animal.posY);
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (double step = 0.5; step < length; step += 0.5) {
            int x = MathHelper.floor(animal.posX + dx * step / length);
            int z = MathHelper.floor(animal.posZ + dz * step / length);
            if (!free(animal.world, at.setPos(x, y + 1, z)) || !free(animal.world, at.setPos(x, y + 2, z))) {
                return false;
            }
        }
        return true;
    }

    // Up to this many spots sampled evenly around the ring, each where it could stand in that column, near its own
    // height.
    private static List<BlockPos> ring(EntityAnimal animal, int radius, int samples) {
        Set<BlockPos> spots = new LinkedHashSet<>();
        for (int i = 0; i < samples; i++) {
            double angle = Math.PI * 2.0 * i / samples;
            BlockPos spot = standable(animal.world, MathHelper.floor(animal.posX + radius * Math.cos(angle)), MathHelper.floor(animal.posY),
                    MathHelper.floor(animal.posZ + radius * Math.sin(angle)));
            if (spot != null) {
                spots.add(spot);
            }
        }
        return new ArrayList<>(spots);
    }

    // Looking down from two above to three below: solid ground with two free blocks over it.
    private static @Nullable BlockPos standable(World world, int x, int y, int z) {
        for (int dy = 2; dy >= -3; dy--) {
            BlockPos pos = new BlockPos(x, y + dy, z);
            if (!world.isBlockLoaded(pos)) {
                return null;
            }
            BlockPos below = pos.down();
            if (world.getBlockState(below).isSideSolid(world, below, EnumFacing.UP) && free(world, pos) && free(world, pos.up())) {
                return pos;
            }
        }
        return null;
    }

    private static boolean free(World world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        return state.getCollisionBoundingBox(world, pos) == null && !state.getMaterial().isLiquid();
    }

    private static boolean nearEnd(EntityAnimal animal, Path path) {
        PathPoint end = path.getFinalPathPoint();
        if (end == null) {
            return true;
        }
        double dx = end.x + 0.5 - animal.posX;
        double dz = end.z + 0.5 - animal.posZ;
        return dx * dx + dz * dz <= LEAP_FROM * LEAP_FROM;
    }

    private static boolean held(EntityAnimal animal) {
        return animal.getLeashed() || animal.isRiding() || animal.isBeingRidden();
    }

    // A path can only be found from the ground (or swimming).
    private static boolean canSearch(EntityAnimal animal) {
        return animal.onGround || animal.isInWater() || animal.isInLava();
    }

    private static double distance(EntityAnimal animal, BlockPos spot) {
        return animal.getDistanceSq(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5);
    }
}
