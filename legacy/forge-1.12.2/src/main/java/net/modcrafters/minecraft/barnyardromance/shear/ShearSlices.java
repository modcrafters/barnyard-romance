package net.modcrafters.minecraft.barnyardromance.shear;

import net.minecraft.nbt.NBTTagCompound;
import net.modcrafters.minecraft.barnyardromance.core.animal.NbtSlice;
import net.modcrafters.minecraft.barnyardromance.core.animal.TraitsNbt;

// The overworld clock of the last shearing in the animal record, or -1 for never, under the newer versions' name.
public final class ShearSlices {
    public static final NbtSlice<Long> LAST_SHEARED = new NbtSlice<Long>() {
        @Override
        public String name() {
            return "last_sheared";
        }

        @Override
        public Long defaultValue() {
            return -1L;
        }

        @Override
        public Long read(NBTTagCompound tag) {
            return tag.hasKey("lastShearedClock", 99) ? tag.getLong("lastShearedClock") : -1L;
        }

        @Override
        public void write(Long clock, NBTTagCompound tag) {
            if (clock >= 0L) {
                tag.setLong("lastShearedClock", clock);
            }
        }
    };

    private static boolean registered;

    private ShearSlices() {
    }

    public static synchronized void register() {
        if (!registered) {
            TraitsNbt.register(LAST_SHEARED);
            registered = true;
        }
    }
}
