package net.modcrafters.minecraft.barnyardromance.feed;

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
