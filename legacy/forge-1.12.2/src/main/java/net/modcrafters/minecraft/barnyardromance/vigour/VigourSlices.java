package net.modcrafters.minecraft.barnyardromance.vigour;

import net.minecraft.nbt.NBTTagCompound;
import net.modcrafters.minecraft.barnyardromance.core.animal.NbtSlice;
import net.modcrafters.minecraft.barnyardromance.core.animal.TraitsNbt;

// Vigour's field in the animal record, saved under vigour as {value, day, rollDay}, the newer versions' names. A save
// without it is a male nobody has settled yet, who starts full (Vigour.NONE).
public final class VigourSlices {
    public static final NbtSlice<Vigour> VIGOUR = new NbtSlice<Vigour>() {
        @Override
        public String name() {
            return "vigour";
        }

        @Override
        public Vigour defaultValue() {
            return Vigour.NONE;
        }

        @Override
        public Vigour read(NBTTagCompound tag) {
            if (!tag.hasKey("vigour", 10)) {
                return Vigour.NONE;
            }
            NBTTagCompound saved = tag.getCompoundTag("vigour");
            return new Vigour(saved.hasKey("value", 99) ? saved.getDouble("value") : 1.0,
                    saved.hasKey("day", 99) ? saved.getLong("day") : -1L,
                    saved.hasKey("rollDay", 99) ? saved.getLong("rollDay") : -1L);
        }

        @Override
        public void write(Vigour vigour, NBTTagCompound tag) {
            NBTTagCompound saved = new NBTTagCompound();
            saved.setDouble("value", vigour.value());
            saved.setLong("day", vigour.day());
            saved.setLong("rollDay", vigour.rollDay());
            tag.setTag("vigour", saved);
        }
    };

    private static boolean registered;

    private VigourSlices() {
    }

    public static synchronized void register() {
        if (!registered) {
            TraitsNbt.register(VIGOUR);
            registered = true;
        }
    }
}
