package net.modcrafters.minecraft.hearthlib.path;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.pathfinding.Path;
import net.minecraft.pathfinding.PathPoint;
import net.minecraft.pathfinding.WalkNodeProcessor;
import net.minecraft.util.math.BlockPos;

import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;
import java.util.function.Predicate;

// Whether one mob can walk to another or to a block, and a way to the side of a block: within range, and with a way that really gets there, so a fence or a wall
// between pens keeps them apart. It's a search, so it's only asked now and then, never every tick.
//
// 1.12.2's own path search gives up after 200 steps, so a path to anything ten or so blocks off stops short of it, and
// a mob gets there by searching again as it goes. Here the search walks by the same rules (vanilla's ground node
// processor, as a mob's ground navigation sets it up) but keeps going for longer, heading for her first; boxed in, it
// runs out of places to go long before that.
public final class Reach {
    private static final int MAX_NODES = 2_048;
    private static final int MAX_OPTIONS = 32;

    private Reach() {
    }

    public static boolean canWalk(EntityLiving from, Entity to, int range) {
        if (from.getDistanceSq(to) > (double) range * range) {
            return false;
        }
        BlockPos goal = new BlockPos(to);
        return search(from, to.posX, to.getEntityBoundingBox().minY, to.posZ, range, point -> beside(point, goal), new int[1]) != null;
    }

    // Whether from can walk to the spot, or right beside it, within range.
    public static boolean canWalkTo(EntityLiving from, BlockPos to, int range) {
        return walkTo(from, to, range) == Walk.YES;
    }

    // The same, but a search that never got anywhere (from its start there was nowhere to go, as for a mob in the air or
    // boxed in on the spot) is UNKNOWN rather than NO.
    public static Walk walkTo(EntityLiving from, BlockPos to, int range) {
        if (from.getDistanceSq(to.getX() + 0.5, to.getY(), to.getZ() + 0.5) > (double) range * range) {
            return Walk.NO;
        }
        int[] searched = new int[1];
        if (search(from, to.getX() + 0.5, to.getY(), to.getZ() + 0.5, range, point -> beside(point, to), searched) != null) {
            return Walk.YES;
        }
        return searched[0] <= 1 ? Walk.UNKNOWN : Walk.NO;
    }

    // A path to one of the spots, heading for aim first, or null when none is in range.
    public static @Nullable Path toOneOf(EntityLiving from, BlockPos aim, Collection<BlockPos> spots, int range) {
        return path(search(from, aim.getX() + 0.5, aim.getY(), aim.getZ() + 0.5, range,
                point -> spots.contains(new BlockPos(point.x, point.y, point.z)), new int[1]));
    }

    // A path to a spot next to the block on one of its four sides, where a mob can stand, or null when there's none in
    // range. Never the block itself: a mob can't stand on a box with a fence on it.
    public static @Nullable Path toSideOf(EntityLiving from, BlockPos block, int range) {
        return path(search(from, block.getX() + 0.5, block.getY(), block.getZ() + 0.5, range, point -> nextTo(point, block), new int[1]));
    }

    private static @Nullable Path path(@Nullable PathPoint end) {
        if (end == null) {
            return null;
        }
        List<PathPoint> points = new ArrayList<>();
        for (PathPoint point = end; point != null; point = point.previous) {
            points.add(point);
        }
        Collections.reverse(points);
        return new Path(points.toArray(new PathPoint[0]));
    }

    // Walks by vanilla's rules (its ground node processor, as a mob's ground navigation sets it up), heading for the
    // target first, until a point is where it should be. searched[0] is set to how many points it looked at.
    private static @Nullable PathPoint search(EntityLiving from, double x, double y, double z, int range, Predicate<PathPoint> arrived,
                                              int[] searched) {
        WalkNodeProcessor nodes = new WalkNodeProcessor();
        nodes.setCanEnterDoors(true);
        nodes.init(from.world, from);
        try {
            PathPoint start = nodes.getStart();
            PathPoint target = nodes.getPathPointToCoords(x, y, z);
            PriorityQueue<PathPoint> open = new PriorityQueue<>(Comparator.comparingDouble(point -> point.distanceManhattan(target)));
            PathPoint[] options = new PathPoint[MAX_OPTIONS];
            start.visited = true;
            start.previous = null;
            open.add(start);
            for (searched[0] = 0; !open.isEmpty() && searched[0] < MAX_NODES; ) {
                PathPoint point = open.poll();
                searched[0]++;
                if (arrived.test(point)) {
                    return point;
                }
                int count = nodes.findPathOptions(options, point, target, range);
                for (int i = 0; i < count; i++) {
                    options[i].visited = true;
                    options[i].previous = point;
                    open.add(options[i]);
                }
            }
            return null;
        } finally {
            nodes.postProcess();
        }
    }

    private static boolean nextTo(PathPoint point, BlockPos block) {
        int dx = Math.abs(point.x - block.getX());
        int dz = Math.abs(point.z - block.getZ());
        return dx + dz == 1 && Math.abs(point.y - block.getY()) <= 1;
    }

    // At her or right beside her. A fence keeps the male at least two blocks off, so it still keeps him out.
    private static boolean beside(PathPoint point, BlockPos target) {
        return Math.abs(point.x - target.getX()) <= 1 && Math.abs(point.z - target.getZ()) <= 1 && Math.abs(point.y - target.getY()) <= 1;
    }
}
