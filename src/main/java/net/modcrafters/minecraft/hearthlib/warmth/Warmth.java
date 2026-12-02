package net.modcrafters.minecraft.hearthlib.warmth;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.modcrafters.minecraft.hearthlib.util.ServerScoped;
import org.jspecify.annotations.Nullable;

// Whether a spot is warm. Near a light, until a mod installs a better answer (a temperature mod's).
public final class Warmth {
    private static volatile IWarmthProvider provider = new LightWarmth(() -> 9);
    // An answer game tests set for every spot; null when none is set. Cleared when the server stops.
    private static volatile @Nullable Boolean testWarm;

    static {
        ServerScoped.onStop(() -> testWarm = null);
    }

    private Warmth() {
    }

    public static void install(IWarmthProvider next) {
        provider = next;
    }

    public static boolean isWarm(Level level, BlockPos pos) {
        Boolean test = testWarm;
        return test != null ? test : provider.isWarm(level, pos);
    }

    // The answer game tests set now, or null for none.
    public static @Nullable Boolean testWarm() {
        return testWarm;
    }

    // For game tests: every spot warm (true) or cold (false) until set back to null.
    public static void setTestWarm(@Nullable Boolean warm) {
        testWarm = warm;
    }
}
