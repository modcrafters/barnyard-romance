package net.modcrafters.minecraft.barnyardromance.eggs;

import net.minecraft.nbt.NBTTagCompound;
import net.modcrafters.minecraft.barnyardromance.core.animal.NbtSlice;
import net.modcrafters.minecraft.barnyardromance.core.animal.TraitsNbt;

import java.util.ArrayList;
import java.util.List;

// A hen's day of laying in the animal record, under "laying" with the newer versions' field names. A save without
// laid counts every egg behind her as laid, as there.
public final class EggSlices {
    public static final NbtSlice<Laying> LAYING = new NbtSlice<Laying>() {
        @Override
        public String name() {
            return "laying";
        }

        @Override
        public Laying defaultValue() {
            return Laying.NONE;
        }

        @Override
        public Laying read(NBTTagCompound tag) {
            if (!tag.hasKey("laying", 10)) {
                return Laying.NONE;
            }
            NBTTagCompound laying = tag.getCompoundTag("laying");
            List<Integer> times = new ArrayList<>();
            for (int time : laying.getIntArray("times")) {
                times.add(time);
            }
            return new Laying(laying.getLong("day"), times, laying.getInteger("next"),
                    laying.hasKey("laid", 99) ? laying.getInteger("laid") : -1);
        }

        @Override
        public void write(Laying laying, NBTTagCompound tag) {
            if (laying.equals(Laying.NONE)) {
                return;
            }
            NBTTagCompound saved = new NBTTagCompound();
            saved.setLong("day", laying.day());
            int[] times = new int[laying.times().size()];
            for (int i = 0; i < times.length; i++) {
                times[i] = laying.times().get(i);
            }
            saved.setIntArray("times", times);
            saved.setInteger("next", laying.next());
            saved.setInteger("laid", laying.laid());
            tag.setTag("laying", saved);
        }
    };

    private static boolean registered;

    private EggSlices() {
    }

    public static synchronized void register() {
        if (!registered) {
            TraitsNbt.register(LAYING);
            registered = true;
        }
    }
}
