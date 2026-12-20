package net.modcrafters.minecraft.hearthlib.season;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.modcrafters.minecraft.hearthlib.util.ServerScoped;
import org.jspecify.annotations.Nullable;

import java.util.Optional;

// Which part of the year it is at a position, from the installed seasons mod, as on the newer versions. With none
// installed there are no seasons anywhere, and everything that asks leaves the world as it would be without them.
public final class Seasons {
    private static volatile @Nullable ISeasonsProvider provider;
    // A season scenarios set, everywhere at once; null when none is set. Cleared when the server stops.
    @SuppressWarnings("OptionalUsedAsFieldOrParameterType")
    private static volatile @Nullable Optional<SubSeason> testSeason;

    static {
        ServerScoped.onStop(Seasons::clearTestSeason);
    }

    private Seasons() {
    }

    // The first provider installed is the one used.
    public static synchronized void install(ISeasonsProvider next) {
        if (provider == null) {
            provider = next;
        }
    }

    // Whether anything can answer: a seasons mod, or a scenario's season.
    public static boolean active() {
        return testSeason != null || provider != null;
    }

    public static Optional<SubSeason> at(World world, BlockPos pos) {
        Optional<SubSeason> test = testSeason;
        if (test != null) {
            return test;
        }
        ISeasonsProvider current = provider;
        return current == null ? Optional.<SubSeason>empty() : current.subSeasonAt(world, pos);
    }

    // For scenarios: this season everywhere until cleared (empty means "no season here").
    @SuppressWarnings("OptionalUsedAsFieldOrParameterType")
    public static void setTestSeason(@Nullable Optional<SubSeason> season) {
        testSeason = season;
    }

    // The test season set now, or null for none.
    @SuppressWarnings("OptionalUsedAsFieldOrParameterType")
    public static @Nullable Optional<SubSeason> testSeason() {
        return testSeason;
    }

    public static void clearTestSeason() {
        testSeason = null;
    }
}
