package net.modcrafters.minecraft.barnyardromance.pail;

import net.minecraft.nbt.NBTTagCompound;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

// What a pail holds: one fluid, by its Forge name, and how many millilitres of it. It keeps the name even when no fluid
// of that name is registered any more, so such a pail can still be poured out. An amount of zero or less is always
// EMPTY, with no fluid. Saved as Forge's own FluidStack tag (FluidName, Amount).
public final class PailContents {
    public static final PailContents EMPTY = new PailContents(null, 0);
    private static final String FLUID_NAME = "FluidName";
    private static final String AMOUNT = "Amount";

    private final @Nullable String fluid;
    private final int amount;

    public PailContents(@Nullable String fluid, int amount) {
        boolean empty = amount <= 0 || fluid == null;
        this.fluid = empty ? null : fluid;
        this.amount = empty ? 0 : amount;
    }

    public @Nullable String fluid() {
        return fluid;
    }

    public int amount() {
        return amount;
    }

    public boolean isEmpty() {
        return amount <= 0;
    }

    public boolean holds(String other) {
        return other.equals(fluid);
    }

    public NBTTagCompound write() {
        NBTTagCompound tag = new NBTTagCompound();
        if (fluid != null) {
            tag.setString(FLUID_NAME, fluid);
            tag.setInteger(AMOUNT, amount);
        }
        return tag;
    }

    public static PailContents read(@Nullable NBTTagCompound tag) {
        if (tag == null || !tag.hasKey(FLUID_NAME)) {
            return EMPTY;
        }
        return new PailContents(tag.getString(FLUID_NAME), tag.getInteger(AMOUNT));
    }

    @Override
    public boolean equals(Object other) {
        if (!(other instanceof PailContents)) {
            return false;
        }
        PailContents contents = (PailContents) other;
        return amount == contents.amount && Objects.equals(fluid, contents.fluid);
    }

    @Override
    public int hashCode() {
        return Objects.hash(fluid, amount);
    }

    @Override
    public String toString() {
        return isEmpty() ? "empty" : amount + " ml of " + fluid;
    }
}
