package net.modcrafters.minecraft.hearthlib.warmth;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.modcrafters.minecraft.hearthlib.util.ServerScoped;
import org.jspecify.annotations.Nullable;

// Whether a spot is warm, as on the newer versions: near a light, until a mod installs a better answer.
public final class Warmth {
    private static volatile IWarmthProvider provider = new LightWarmth(() -> 9);
    // An answer scenarios set for every spot; null when none is set. Cleared when the server stops.
    private static volatile @Nullable Boolean testWarm;

    static {
        ServerScoped.onStop(() -> testWarm = null);
    }

    private Warmth() {
    }

    public static void install(IWarmthProvider next) {
        provider = next;
    }

    public static boolean isWarm(World world, BlockPos pos) {
        Boolean test = testWarm;
        return test != null ? test : provider.isWarm(world, pos);
    }

    // For scenarios: every spot warm (true) or cold (false) until set back to null.
    public static void setTestWarm(@Nullable Boolean warm) {
        testWarm = warm;
    }
}
