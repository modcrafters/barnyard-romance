package net.modcrafters.minecraft.barnyardromance.familiarity;

import net.modcrafters.minecraft.barnyardromance.core.config.HungerSettings;

// The first missed day a herd's catch-up settles for a member, by the catchUp mode: every missed day, the last one
// only, or none. Days before it are passed over uncounted, as a lone settle passes them over.
public final class CatchUpStart {
    // Nothing missed: the member's days are settled up to today, or it has never been settled at all.
    public static final long NONE = -1L;

    private CatchUpStart() {
    }

    // settledDay is the member's first unsettled day. Returns that day when every missed day counts, a later one when
    // the mode counts fewer (today when it counts none), or NONE when no day is missed.
    public static long firstCountedDay(long settledDay, long today, HungerSettings.CatchUp mode) {
        if (settledDay < 0L || settledDay >= today) {
            return NONE;
        }
        long missed = today - settledDay;
        return today - DailyUpkeep.daysToSettle(missed, mode);
    }
}
