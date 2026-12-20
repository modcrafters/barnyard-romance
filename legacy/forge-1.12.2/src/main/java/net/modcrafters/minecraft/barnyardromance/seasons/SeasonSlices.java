package net.modcrafters.minecraft.barnyardromance.seasons;

import net.minecraft.nbt.NBTTagCompound;
import net.modcrafters.minecraft.barnyardromance.core.animal.NbtSlice;
import net.modcrafters.minecraft.barnyardromance.core.animal.TraitsNbt;
import net.modcrafters.minecraft.hearthlib.season.SubSeason;

import java.util.Optional;

// Seasons' fields in the animal record, under the newer versions' names: what the seasons did to it (seasons), and its
// constitution, the lifelong factor on its maximum health, fertility recovery and Vigour (1 for most animals, less for a
// Frail one, more for a Hardy one). An animal the seasons never touched saves neither.
public final class SeasonSlices {
    public static final NbtSlice<SeasonState> SEASONS = new NbtSlice<SeasonState>() {
        @Override
        public String name() {
            return "seasons";
        }

        @Override
        public SeasonState defaultValue() {
            return SeasonState.NONE;
        }

        @Override
        public SeasonState read(NBTTagCompound tag) {
            if (!tag.hasKey("seasons", 10)) {
                return SeasonState.NONE;
            }
            NBTTagCompound saved = tag.getCompoundTag("seasons");
            NBTTagCompound chill = saved.getCompoundTag("chill");
            SeasonState.Cause cause = named(SeasonState.Cause.class, chill, "cause").orElse(SeasonState.Cause.NONE);
            return new SeasonState(
                    named(SubSeason.class, saved, "bornIn"),
                    cause == SeasonState.Cause.NONE ? SeasonState.Chill.NONE
                            : new SeasonState.Chill(cause, number(chill, "since"), chill.getInteger("doses"), number(chill, "lastDoseDay")),
                    named(SeasonState.Mark.class, saved, "mark").orElse(SeasonState.Mark.NONE),
                    number(saved, "springShearTick"),
                    number(saved, "loveRefusedDay"));
        }

        @Override
        public void write(SeasonState state, NBTTagCompound tag) {
            if (state.equals(SeasonState.NONE)) {
                return;
            }
            NBTTagCompound saved = new NBTTagCompound();
            if (state.bornIn().isPresent()) {
                saved.setString("bornIn", state.bornIn().get().name());
            }
            if (state.chilled()) {
                NBTTagCompound chill = new NBTTagCompound();
                chill.setString("cause", state.chill().cause().name());
                chill.setLong("since", state.chill().since());
                chill.setInteger("doses", state.chill().doses());
                chill.setLong("lastDoseDay", state.chill().lastDoseDay());
                saved.setTag("chill", chill);
            }
            saved.setString("mark", state.mark().name());
            saved.setLong("springShearTick", state.springShearTick());
            saved.setLong("loveRefusedDay", state.loveRefusedDay());
            tag.setTag("seasons", saved);
        }
    };

    public static final NbtSlice<Double> CONSTITUTION = new NbtSlice<Double>() {
        @Override
        public String name() {
            return "constitution";
        }

        @Override
        public Double defaultValue() {
            return 1.0;
        }

        @Override
        public Double read(NBTTagCompound tag) {
            return tag.hasKey("constitution", 99) ? tag.getDouble("constitution") : 1.0;
        }

        @Override
        public void write(Double factor, NBTTagCompound tag) {
            if (factor != 1.0) {
                tag.setDouble("constitution", factor);
            }
        }
    };

    private static boolean registered;

    private SeasonSlices() {
    }

    public static synchronized void register() {
        if (!registered) {
            TraitsNbt.register(SEASONS);
            TraitsNbt.register(CONSTITUTION);
            registered = true;
        }
    }

    private static long number(NBTTagCompound tag, String key) {
        return tag.hasKey(key, 99) ? tag.getLong(key) : -1L;
    }

    // Empty for a name this version doesn't know, too.
    private static <E extends Enum<E>> Optional<E> named(Class<E> type, NBTTagCompound tag, String key) {
        for (E value : type.getEnumConstants()) {
            if (value.name().equals(tag.getString(key))) {
                return Optional.of(value);
            }
        }
        return Optional.empty();
    }
}
