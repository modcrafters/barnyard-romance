package net.modcrafters.minecraft.barnyardromance.pregnancy;

import net.minecraft.nbt.NBTTagCompound;
import net.modcrafters.minecraft.barnyardromance.core.animal.NbtSlice;
import net.modcrafters.minecraft.barnyardromance.core.animal.TraitsNbt;

// Breeding's fields in the animal record, saved inline under the newer versions' names.
public final class PregnancySlices {
    public static final NbtSlice<BreedingState> BREEDING = new NbtSlice<BreedingState>() {
        @Override
        public String name() {
            return "breeding";
        }

        @Override
        public BreedingState defaultValue() {
            return BreedingState.NONE;
        }

        @Override
        public BreedingState read(NBTTagCompound tag) {
            return new BreedingState(
                    longOr(tag, "lastBirthTick", -1L),
                    tag.getString("lastBirthSpecies"),
                    longOr(tag, "loveUntil", -1L),
                    longOr(tag, "cooldownUntil", -1L),
                    tag.hasKey("fertility", 99) ? tag.getDouble("fertility") : 1.0,
                    longOr(tag, "fertilityTick", -1L));
        }

        @Override
        public void write(BreedingState breeding, NBTTagCompound tag) {
            tag.setLong("lastBirthTick", breeding.lastBirthTick());
            tag.setString("lastBirthSpecies", breeding.lastBirthSpecies());
            tag.setLong("loveUntil", breeding.loveUntil());
            tag.setLong("cooldownUntil", breeding.cooldownUntil());
            tag.setDouble("fertility", breeding.fertility());
            tag.setLong("fertilityTick", breeding.fertilityTick());
        }
    };

    private static boolean registered;

    private PregnancySlices() {
    }

    public static synchronized void register() {
        if (!registered) {
            TraitsNbt.register(BREEDING);
            registered = true;
        }
    }

    private static long longOr(NBTTagCompound tag, String key, long fallback) {
        return tag.hasKey(key, 99) ? tag.getLong(key) : fallback;
    }
}
