package net.modcrafters.minecraft.hearthlib.warmth;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.Level;

import java.util.function.IntSupplier;

// A spot near a light is warm: block light (torches, lanterns, fire; not the sun) at least minLight.
public record LightWarmth(IntSupplier minLight) implements IWarmthProvider {
    @Override
    public boolean isWarm(Level level, BlockPos pos) {
        return warm(level.getBrightness(LightLayer.BLOCK, pos), minLight.getAsInt());
    }

    public static boolean warm(int blockLight, int minLight) {
        return blockLight >= minLight;
    }
}
