package net.modcrafters.minecraft.barnyardromance.familiarity;

import net.minecraft.nbt.NBTTagCompound;
import net.modcrafters.minecraft.barnyardromance.core.animal.NbtSlice;
import net.modcrafters.minecraft.barnyardromance.core.animal.TraitsNbt;
import net.modcrafters.minecraft.barnyardromance.familiarity.api.Upkeep;

// Familiarity's fields in the animal record, saved inline under the newer versions' names. A save without upkeep is
// from before it was kept (Upkeep.UNKNOWN), as on the newer versions; an origin this version doesn't know reads as
// unknown.
public final class FamiliaritySlices {
    public static final NbtSlice<FamiliarityState> CARE = new NbtSlice<FamiliarityState>() {
        @Override
        public String name() {
            return "care";
        }

        @Override
        public FamiliarityState defaultValue() {
            return FamiliarityState.NONE;
        }

        @Override
        public FamiliarityState read(NBTTagCompound tag) {
            NBTTagCompound hunger = tag.getCompoundTag("hunger");
            Upkeep upkeep = Upkeep.UNKNOWN;
            if (tag.hasKey("upkeep", 10)) {
                NBTTagCompound saved = tag.getCompoundTag("upkeep");
                upkeep = new Upkeep(saved.getBoolean("cared"), saved.getBoolean("ranAway"), longOr(saved, "feederDay", -1L),
                        saved.getString("feeder"), saved.getBoolean("inHerd"));
            }
            return new FamiliarityState(
                    tag.hasKey("familiarity", 99) ? tag.getDouble("familiarity") : 0.0,
                    longOr(tag, "lastFedTick", -1L),
                    new Hunger(longOr(hunger, "settledDay", -1L), longOr(hunger, "lastAteDay", -1L), longOr(hunger, "lastHungryDay", -1L)),
                    origin(tag.getString("origin")),
                    new Refusals(longOr(tag, "milkRefusedDay", -1L), longOr(tag, "shearRefusedDay", -1L)),
                    upkeep);
        }

        @Override
        public void write(FamiliarityState care, NBTTagCompound tag) {
            tag.setDouble("familiarity", care.familiarity());
            tag.setLong("lastFedTick", care.lastFedTick());
            NBTTagCompound hunger = new NBTTagCompound();
            hunger.setLong("settledDay", care.hunger().settledDay());
            hunger.setLong("lastAteDay", care.hunger().lastAteDay());
            hunger.setLong("lastHungryDay", care.hunger().lastHungryDay());
            tag.setTag("hunger", hunger);
            tag.setString("origin", care.origin().name());
            tag.setLong("milkRefusedDay", care.refusals().milkDay());
            tag.setLong("shearRefusedDay", care.refusals().shearDay());
            NBTTagCompound upkeep = new NBTTagCompound();
            upkeep.setBoolean("cared", care.upkeep().cared());
            upkeep.setBoolean("ranAway", care.upkeep().ranAway());
            upkeep.setLong("feederDay", care.upkeep().feederDay());
            upkeep.setString("feeder", care.upkeep().feeder());
            upkeep.setBoolean("inHerd", care.upkeep().inHerd());
            tag.setTag("upkeep", upkeep);
        }
    };

    private static boolean registered;

    private FamiliaritySlices() {
    }

    public static synchronized void register() {
        if (!registered) {
            TraitsNbt.register(CARE);
            registered = true;
        }
    }

    private static long longOr(NBTTagCompound tag, String key, long fallback) {
        return tag.hasKey(key, 99) ? tag.getLong(key) : fallback;
    }

    private static Origin origin(String name) {
        try {
            return name.isEmpty() ? Origin.UNKNOWN : Origin.valueOf(name);
        } catch (IllegalArgumentException exception) {
            return Origin.UNKNOWN;
        }
    }
}
