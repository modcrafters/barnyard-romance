package net.modcrafters.minecraft.hearthlib.warmth;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.World;

import java.util.function.IntSupplier;

// A spot near a light is warm: block light (torches, glowstone, fire; not the sun) at least minLight.
public final class LightWarmth implements IWarmthProvider {
    private final IntSupplier minLight;

    public LightWarmth(IntSupplier minLight) {
        this.minLight = minLight;
    }

    @Override
    public boolean isWarm(World world, BlockPos pos) {
        return world.getLightFor(EnumSkyBlock.BLOCK, pos) >= minLight.getAsInt();
    }
}
