package net.modcrafters.minecraft.barnyardromance.pregnancy;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.modcrafters.minecraft.barnyardromance.core.age.Growth;
import net.modcrafters.minecraft.barnyardromance.core.animal.TraitsNbt;
import net.modcrafters.minecraft.barnyardromance.pregnancy.api.PregnancyCare;
import net.modcrafters.minecraft.barnyardromance.pregnancy.api.SkippedTime;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

// A pregnancy in NBT, under the newer versions' field names, with the same fallbacks for a missing field.
public final class PregnancyNbt {
    private PregnancyNbt() {
    }

    public static NBTTagCompound write(Pregnancy pregnancy) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setLong("conceivedAt", pregnancy.conceivedAt());
        tag.setLong("durationTicks", pregnancy.durationTicks());
        tag.setString("fatherSpecies", pregnancy.fatherSpecies());
        tag.setDouble("fatherScale", pregnancy.fatherScale());
        tag.setInteger("litterSize", pregnancy.litterSize());
        tag.setDouble("motherFamiliarity", pregnancy.motherFamiliarity());
        tag.setInteger("fatherGrowthTicks", pregnancy.fatherGrowthTicks());
        tag.setDouble("fatherWeight", pregnancy.fatherWeight());
        if (!pregnancy.litter().isEmpty()) {
            NBTTagList litter = new NBTTagList();
            for (NBTTagCompound young : pregnancy.litter()) {
                litter.appendTag(young.copy());
            }
            tag.setTag("litter", litter);
        }
        if (!pregnancy.care().equals(PregnancyCare.NONE)) {
            PregnancyCare care = pregnancy.care();
            NBTTagCompound saved = new NBTTagCompound();
            saved.setLong("bankedTicks", care.bankedTicks());
            saved.setLong("boostFrom", care.boostFrom());
            saved.setLong("boostUntil", care.boostUntil());
            saved.setDouble("boostFactor", care.boostFactor());
            saved.setDouble("nutritionBonus", care.nutritionBonus());
            tag.setTag("care", saved);
        }
        if (pregnancy.fatherId() != null) {
            tag.setUniqueId("fatherId", pregnancy.fatherId());
        }
        if (pregnancy.seen().seen()) {
            tag.setLong("seenAt", pregnancy.seen().game());
            tag.setLong("seenClock", pregnancy.seen().clock());
        }
        if (pregnancy.breederId() != null) {
            tag.setUniqueId("breederId", pregnancy.breederId());
        }
        if (pregnancy.fatherSizeRange() != null) {
            tag.setTag("fatherSizeRange", TraitsNbt.writeSize(pregnancy.fatherSizeRange()));
        }
        return tag;
    }

    // Null when the compound lacks a field every pregnancy has.
    public static @Nullable Pregnancy read(NBTTagCompound tag) {
        if (!tag.hasKey("conceivedAt", 99) || !tag.hasKey("durationTicks", 99) || !tag.hasKey("fatherSpecies", 8)
                || !tag.hasKey("fatherScale", 99) || !tag.hasKey("litterSize", 99)) {
            return null;
        }
        List<NBTTagCompound> litter = new ArrayList<>();
        NBTTagList saved = tag.getTagList("litter", 10);
        for (int i = 0; i < saved.tagCount(); i++) {
            litter.add(saved.getCompoundTagAt(i));
        }
        PregnancyCare care = PregnancyCare.NONE;
        if (tag.hasKey("care", 10)) {
            NBTTagCompound c = tag.getCompoundTag("care");
            care = new PregnancyCare(c.getLong("bankedTicks"), c.getLong("boostFrom"), c.getLong("boostUntil"),
                    c.hasKey("boostFactor", 99) ? c.getDouble("boostFactor") : 1.0, c.getDouble("nutritionBonus"));
        }
        return new Pregnancy(
                tag.getLong("conceivedAt"),
                tag.getLong("durationTicks"),
                tag.getString("fatherSpecies"),
                tag.getDouble("fatherScale"),
                tag.getInteger("litterSize"),
                tag.getDouble("motherFamiliarity"),
                tag.hasKey("fatherGrowthTicks", 99) ? tag.getInteger("fatherGrowthTicks") : Growth.wild(),
                tag.hasKey("fatherWeight", 99) ? tag.getDouble("fatherWeight") : 0.5,
                litter,
                care,
                tag.hasUniqueId("fatherId") ? tag.getUniqueId("fatherId") : null,
                new SkippedTime(tag.hasKey("seenAt", 99) ? tag.getLong("seenAt") : Long.MIN_VALUE,
                        tag.hasKey("seenClock", 99) ? tag.getLong("seenClock") : Long.MIN_VALUE),
                tag.hasUniqueId("breederId") ? tag.getUniqueId("breederId") : null,
                tag.hasKey("fatherSizeRange", 10) ? TraitsNbt.readSize(tag.getCompoundTag("fatherSizeRange")) : null);
    }
}
