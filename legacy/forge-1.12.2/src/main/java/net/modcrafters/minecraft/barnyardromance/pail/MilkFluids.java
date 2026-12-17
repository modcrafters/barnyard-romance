package net.modcrafters.minecraft.barnyardromance.pail;

import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.modcrafters.minecraft.barnyardromance.core.Constants;
import org.jspecify.annotations.Nullable;

// Milk as a fluid. Forge 1.12.2 has none of its own, though vanilla's milk bucket holds the fluid called milk whenever
// a mod registers one: the mod registers milk unless another mod already has, and sheep_milk the same way. 1.12.2 has
// no goats, so no goat milk. Both share one texture, tinted with their colour. Look them up by name, never keep them:
// another mod's milk may be the one in the registry.
public final class MilkFluids {
    public static final String COW = "milk";
    public static final String SHEEP = "sheep_milk";
    public static final int COW_COLOUR = 0xFFFFFF;
    public static final int SHEEP_COLOUR = 0xFDF5E2;
    public static final ResourceLocation STILL_TEXTURE = new ResourceLocation(Constants.MOD_ID, "block/milk_still");
    public static final ResourceLocation FLOW_TEXTURE = new ResourceLocation(Constants.MOD_ID, "block/milk_flow");

    private MilkFluids() {
    }

    // In pre-init, before any recipe or other mod looks for them.
    public static void register() {
        register(COW, COW_COLOUR);
        register(SHEEP, SHEEP_COLOUR);
    }

    private static void register(String name, int colour) {
        if (!FluidRegistry.isFluidRegistered(name)) {
            FluidRegistry.registerFluid(new Fluid(name, STILL_TEXTURE, FLOW_TEXTURE)
                    .setColor(0xFF000000 | colour)
                    .setUnlocalizedName(Constants.MOD_ID + "." + name));
        }
    }

    public static @Nullable Fluid get(String name) {
        return FluidRegistry.getFluid(name);
    }
}
