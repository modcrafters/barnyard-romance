package net.modcrafters.minecraft.hearthlib.season;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.modcrafters.minecraft.hearthlib.HearthLib;
import net.modcrafters.minecraft.hearthlib.util.ServerScoped;
import org.jspecify.annotations.Nullable;

import java.util.Optional;

// Which part of the year it is at a position, from the installed seasons mod. With none installed there are no
// seasons anywhere, and everything that asks leaves the world as it would be without them.
public final class Seasons {
    private static volatile @Nullable ISeasonsProvider provider;
    // A season game tests set, everywhere at once; null when none is set. Cleared when the server stops.
    @SuppressWarnings("OptionalUsedAsFieldOrParameterType")
    private static volatile @Nullable Optional<SubSeason> testSeason;

    static {
        ServerScoped.onStop(Seasons::clearTestSeason);
    }

    private Seasons() {
    }

    // The first provider installed is the one used; a second is left out and logged.
    public static synchronized void install(ISeasonsProvider next) {
        ISeasonsProvider kept = choose(provider, next);
        if (kept != next) {
            HearthLib.LOG.info("Seasons come from {}; {} is installed too and left out", kept.name(), next.name());
        }
        provider = kept;
    }

    static ISeasonsProvider choose(@Nullable ISeasonsProvider current, ISeasonsProvider next) {
        return current != null ? current : next;
    }

    // Whether anything can answer: a seasons mod, or a game test's season.
    public static boolean active() {
        return testSeason != null || provider != null;
    }

    public static Optional<SubSeason> at(Level level, BlockPos pos) {
        Optional<SubSeason> test = testSeason;
        if (test != null) {
            return test;
        }
        ISeasonsProvider current = provider;
        return current == null ? Optional.empty() : current.subSeasonAt(level, pos);
    }

    // For game tests: this season everywhere until cleared (empty means "no season here").
    @SuppressWarnings("OptionalUsedAsFieldOrParameterType")
    public static void setTestSeason(Optional<SubSeason> season) {
        testSeason = season;
    }

    // The test season set now, or null for none; a test that sets its own puts this back when it's done, as tests run
    // side by side.
    @SuppressWarnings("OptionalUsedAsFieldOrParameterType")
    public static @Nullable Optional<SubSeason> testSeason() {
        return testSeason;
    }

    public static void clearTestSeason() {
        testSeason = null;
    }
}
