package net.modcrafters.minecraft.barnyardromance.feed;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// How a feeding block's herd walks over and eats, as every version does it: the timings and reaches of a walk to the
// block, how many go at once, and which days a herd's catch-up hands out food for. Plain Java, so the unit tests and
// 1.12.2 share it.
public final class FeederRules {
    // A morning feeding round a second, on the block's own tick of it.
    public static final int ROUND_TICKS = 20;
    // At most this many walking to one block at once, nearest first, so a big herd never paths all at once.
    public static final int MAX_WALKING = 4;
    // From a pet told to sit to its block: it eats where it sits within this, and stays hungry farther off.
    public static final double SITTING_REACH = 2.0;
    // A walker kept from its block this long by the crowd eats where it stands if it's CLOSE_ENOUGH, and otherwise
    // rests REST_TICKS before it's sent again, so one that can't get through doesn't take a walker's place each round.
    public static final int GIVE_UP_TICKS = 600;
    public static final double CLOSE_ENOUGH = 4.0;
    public static final int REST_TICKS = 600;
    // From the animal's body to the block when it eats there, and how long it stands eating.
    public static final double REACH = 1.5;
    public static final int EAT_TICKS = 70;
    // How far an animal walks off once it has eaten, and how far from the block and from where it ate it must get.
    public static final int WALK_OFF = 5;
    public static final double WALK_OFF_AT_LEAST = 3.0;
    // Animal-days a catch-up settles in a tick: a hundred cows' missed week takes three ticks.
    public static final int ANIMAL_DAYS_PER_TICK = 256;

    private FeederRules() {
    }

    // How many more of the hungry to send this round, with walking already on their way: no more than MAX_WALKING at
    // once, and no more than there is food for. Zero or less sends none.
    public static int toSend(int walking, int food) {
        return Math.min(MAX_WALKING, food) - walking;
    }

    // Whether a body (its box, from min to max on each axis) is within distance of the block at (x, y, z), measured
    // from the body to the block's own box, so a big animal and a small one stand as near.
    public static boolean within(double minX, double minY, double minZ, double maxX, double maxY, double maxZ,
                                 int x, int y, int z, double distance) {
        double dx = gap(minX, maxX, x);
        double dy = gap(minY, maxY, y);
        double dz = gap(minZ, maxZ, z);
        return dx * dx + dy * dy + dz * dz <= distance * distance;
    }

    // The ways off to try when no random spot will do: points WALK_OFF from where the animal stands, the first straight
    // away from the block and each next one turned a little further from that, to either side, as {x, z}. None for an
    // animal at the block's very middle. A fence may end any of them early, so take the first whose path gets it clear.
    public static List<double[]> waysOff(double x, double z, double blockX, double blockZ) {
        if (Math.hypot(x - blockX, z - blockZ) < 1.0E-2) {
            return Collections.emptyList();
        }
        double straight = Math.atan2(z - blockZ, x - blockX);
        List<double[]> ways = new ArrayList<>();
        for (int turn : new int[]{0, 45, -45, 90, -90, 135, -135, 180}) {
            double angle = straight + Math.toRadians(turn);
            ways.add(new double[]{x + Math.cos(angle) * WALK_OFF, z + Math.sin(angle) * WALK_OFF});
        }
        return ways;
    }

    // Whether a walk off that ends in the column at (endX, endZ) leaves room at the block and takes the animal anywhere.
    public static boolean clear(int endX, int endZ, double x, double z, double blockX, double blockZ) {
        return Math.hypot(endX + 0.5 - blockX, endZ + 0.5 - blockZ) >= WALK_OFF_AT_LEAST
                && Math.hypot(endX + 0.5 - x, endZ + 0.5 - z) >= WALK_OFF_AT_LEAST;
    }

    // Between a span and the block's span from start to start + 1.
    private static double gap(double min, double max, int start) {
        return Math.max(0.0, Math.max(start - max, min - (start + 1)));
    }

    // Whether a herd's catch-up hands a member food for day: a day after liveDay, the last one the block ticked after
    // sunrise, wasn't fed by the morning feeding, and days before it were. The live day itself was fed if the block ran
    // on to its end (liveDayFed); if the pen unloaded partway through, it wasn't, except for a pet told to sit out of
    // reach of the block, which would have stayed hungry anyway.
    public static boolean unfedDay(long day, long liveDay, boolean liveDayFed, boolean sittingOutOfReach) {
        if (day > liveDay) {
            return true;
        }
        if (day < liveDay || liveDayFed) {
            return false;
        }
        return !sittingOutOfReach;
    }
}
