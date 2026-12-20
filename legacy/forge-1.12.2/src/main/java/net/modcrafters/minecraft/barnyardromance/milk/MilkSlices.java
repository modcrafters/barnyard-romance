package net.modcrafters.minecraft.barnyardromance.milk;

import net.minecraft.nbt.NBTTagCompound;
import net.modcrafters.minecraft.barnyardromance.core.animal.NbtSlice;
import net.modcrafters.minecraft.barnyardromance.core.animal.TraitsNbt;

// A female's milk in the animal record, under "lactation" with the newer versions' field names.
public final class MilkSlices {
    public static final NbtSlice<Lactation> LACTATION = new NbtSlice<Lactation>() {
        @Override
        public String name() {
            return "lactation";
        }

        @Override
        public Lactation defaultValue() {
            return Lactation.NONE;
        }

        @Override
        public Lactation read(NBTTagCompound tag) {
            if (!tag.hasKey("lactation", 10)) {
                return Lactation.NONE;
            }
            NBTTagCompound saved = tag.getCompoundTag("lactation");
            return new Lactation(longOr(saved, "milkUntil"), longOr(saved, "youngUntil"), longOr(saved, "milkedDay"),
                    saved.getInteger("milkedToday"), saved.getBoolean("graceGiven"));
        }

        @Override
        public void write(Lactation lactation, NBTTagCompound tag) {
            if (lactation.equals(Lactation.NONE)) {
                return;
            }
            NBTTagCompound saved = new NBTTagCompound();
            saved.setLong("milkUntil", lactation.milkUntil());
            saved.setLong("youngUntil", lactation.youngUntil());
            saved.setLong("milkedDay", lactation.milkedDay());
            saved.setInteger("milkedToday", lactation.milkedToday());
            saved.setBoolean("graceGiven", lactation.graceGiven());
            tag.setTag("lactation", saved);
        }
    };

    private static boolean registered;

    private MilkSlices() {
    }

    public static synchronized void register() {
        if (!registered) {
            TraitsNbt.register(LACTATION);
            registered = true;
        }
    }

    private static long longOr(NBTTagCompound tag, String key) {
        return tag.hasKey(key, 99) ? tag.getLong(key) : -1L;
    }
}
