package net.modcrafters.minecraft.barnyardromance.pregnancy.api;

import java.util.Objects;

// The game time and overworld clock time a pregnancy was last looked at. Sleeping or /time add moves the clock
// without the game time a pregnancy counts in, so the clock getting ahead of the game time is time skipped.
public final class SkippedTime {
    public static final SkippedTime UNSEEN = new SkippedTime(Long.MIN_VALUE, Long.MIN_VALUE);

    private final long game;
    private final long clock;

    public SkippedTime(long game, long clock) {
        this.game = game;
        this.clock = clock;
    }

    public boolean seen() {
        return game != Long.MIN_VALUE;
    }

    // How far the clock got ahead of the game time since then: positive for time skipped, negative while the
    // daylight cycle is stopped or after the clock was set back.
    public long drift(long game, long clock) {
        return seen() ? (clock - this.clock) - (game - this.game) : 0L;
    }

    public long game() {
        return game;
    }

    public long clock() {
        return clock;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof SkippedTime)) {
            return false;
        }
        SkippedTime other = (SkippedTime) o;
        return game == other.game && clock == other.clock;
    }

    @Override
    public int hashCode() {
        return Objects.hash(game, clock);
    }

    @Override
    public String toString() {
        return "SkippedTime[game=" + game + ", clock=" + clock + "]";
    }
}
