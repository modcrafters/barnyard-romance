package net.modcrafters.minecraft.barnyardromance.core.animal;

import net.minecraft.nbt.NBTTagCompound;
import net.modcrafters.minecraft.barnyardromance.api.Sex;
import net.modcrafters.minecraft.barnyardromance.core.age.Growth;
import net.modcrafters.minecraft.barnyardromance.core.config.SizeSettings;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

// An animal's record as NBT on 1.12.2: the core fields under the names the newer versions save them as (see
// AnimalTraitCodecs there), then each registered slice beside them. Absent fields read as the newer versions read them.
public final class TraitsNbt {
    private static final List<NbtSlice<?>> SLICES = new ArrayList<>();

    private TraitsNbt() {
    }

    // Each feature registers its slices at start-up, before any animal loads.
    public static void register(NbtSlice<?> slice) {
        for (NbtSlice<?> registered : SLICES) {
            if (registered.name().equals(slice.name())) {
                throw new IllegalStateException("Two slices are named " + slice.name());
            }
        }
        SLICES.add(slice);
    }

    public static List<NbtSlice<?>> slices() {
        return Collections.unmodifiableList(SLICES);
    }

    public static NBTTagCompound write(AnimalTraits traits) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("sex", traits.sex().name());
        tag.setDouble("scale", traits.scale());
        tag.setInteger("growthTicks", traits.growthTicks());
        tag.setDouble("weight", traits.weight());
        tag.setLong("bornTick", traits.bornTick());
        if (traits.lineage().mother() != null) {
            tag.setUniqueId("motherId", traits.lineage().mother());
        }
        if (traits.lineage().father() != null) {
            tag.setUniqueId("fatherId", traits.lineage().father());
        }
        if (traits.sizeRange().isPresent()) {
            tag.setTag("sizeRange", writeSize(traits.sizeRange().get()));
        }
        for (NbtSlice<?> slice : SLICES) {
            writeSlice(slice, traits, tag);
        }
        return tag;
    }

    // Null when the compound isn't a record at all (no sex).
    public static AnimalTraits read(NBTTagCompound tag) {
        if (!tag.hasKey("sex", 8)) {
            return null;
        }
        Sex sex;
        try {
            sex = Sex.valueOf(tag.getString("sex"));
        } catch (IllegalArgumentException e) {
            return null;
        }
        int growthTicks = tag.hasKey("growthTicks", 99) ? tag.getInteger("growthTicks") : Growth.wild();
        double weight = tag.hasKey("weight", 99) ? tag.getDouble("weight") : 0.5;
        long bornTick = tag.hasKey("bornTick", 99) ? tag.getLong("bornTick") : -1L;
        UUID mother = tag.hasUniqueId("motherId") ? tag.getUniqueId("motherId") : null;
        UUID father = tag.hasUniqueId("fatherId") ? tag.getUniqueId("fatherId") : null;
        AnimalTraits traits = AnimalTraits.of(sex, tag.getDouble("scale"))
                .withGrowthTicks(growthTicks)
                .withWeight(weight)
                .withBornTick(bornTick)
                .withLineage(new Lineage(mother, father));
        if (tag.hasKey("sizeRange", 10)) {
            traits = traits.withSizeRange(readSize(tag.getCompoundTag("sizeRange")));
        }
        for (NbtSlice<?> slice : SLICES) {
            traits = readSlice(slice, traits, tag);
        }
        return traits;
    }

    // A size range, as the newer versions save one (an animal's, or a pregnancy's father's).
    public static NBTTagCompound writeSize(SizeSettings range) {
        NBTTagCompound size = new NBTTagCompound();
        size.setDouble("femaleScale", range.femaleScale());
        size.setDouble("maleScale", range.maleScale());
        size.setDouble("scaleVariation", range.variation());
        return size;
    }

    public static SizeSettings readSize(NBTTagCompound size) {
        return new SizeSettings(size.getDouble("femaleScale"), size.getDouble("maleScale"), size.getDouble("scaleVariation"));
    }

    private static <T> void writeSlice(NbtSlice<T> slice, AnimalTraits traits, NBTTagCompound tag) {
        slice.write(traits.get(slice), tag);
    }

    private static <T> AnimalTraits readSlice(NbtSlice<T> slice, AnimalTraits traits, NBTTagCompound tag) {
        return traits.with(slice, slice.read(tag));
    }
}
