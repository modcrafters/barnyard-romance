package net.modcrafters.minecraft.barnyardromance.eggs;

import net.minecraft.nbt.NBTTagCompound;
import net.modcrafters.minecraft.barnyardromance.core.animal.TraitsNbt;
import net.modcrafters.minecraft.barnyardromance.core.config.SizeSettings;
import org.jspecify.annotations.Nullable;

import java.util.UUID;

// What a fertilized egg remembers of its parents, made when it is laid, and how long it has left to hatch, as the
// newer versions' EggData. Only a nesting box counts it down, so an egg anywhere else is paused. variant is always ""
// on 1.12.2, which has one chicken. sizeRange is the range the parents' scales were set in.
public final class EggData {
    private final String species;
    private final UUID mother;
    private final @Nullable UUID father;
    private final double motherScale;
    private final int motherGrowth;
    private final double motherWeight;
    private final double motherFamiliarity;
    private final double fatherScale;
    private final int fatherGrowth;
    private final double fatherWeight;
    private final String variant;
    private final long totalTicks;
    private final long remainingTicks;
    private final @Nullable SizeSettings sizeRange;

    public EggData(String species, UUID mother, @Nullable UUID father, double motherScale, int motherGrowth, double motherWeight,
                   double motherFamiliarity, double fatherScale, int fatherGrowth, double fatherWeight, String variant,
                   long totalTicks, long remainingTicks, @Nullable SizeSettings sizeRange) {
        this.species = species;
        this.mother = mother;
        this.father = father;
        this.motherScale = motherScale;
        this.motherGrowth = motherGrowth;
        this.motherWeight = motherWeight;
        this.motherFamiliarity = motherFamiliarity;
        this.fatherScale = fatherScale;
        this.fatherGrowth = fatherGrowth;
        this.fatherWeight = fatherWeight;
        this.variant = variant;
        this.totalTicks = totalTicks;
        this.remainingTicks = remainingTicks;
        this.sizeRange = sizeRange;
    }

    public String species() {
        return species;
    }

    public UUID mother() {
        return mother;
    }

    public @Nullable UUID father() {
        return father;
    }

    public double motherScale() {
        return motherScale;
    }

    public int motherGrowth() {
        return motherGrowth;
    }

    public double motherWeight() {
        return motherWeight;
    }

    public double motherFamiliarity() {
        return motherFamiliarity;
    }

    public double fatherScale() {
        return fatherScale;
    }

    public int fatherGrowth() {
        return fatherGrowth;
    }

    public double fatherWeight() {
        return fatherWeight;
    }

    public String variant() {
        return variant;
    }

    public long totalTicks() {
        return totalTicks;
    }

    public long remainingTicks() {
        return remainingTicks;
    }

    public @Nullable SizeSettings sizeRange() {
        return sizeRange;
    }

    public EggData withSizeRange(SizeSettings range) {
        return new EggData(species, mother, father, motherScale, motherGrowth, motherWeight, motherFamiliarity,
                fatherScale, fatherGrowth, fatherWeight, variant, totalTicks, remainingTicks, range);
    }

    public EggData counted(long ticks) {
        return new EggData(species, mother, father, motherScale, motherGrowth, motherWeight, motherFamiliarity,
                fatherScale, fatherGrowth, fatherWeight, variant, totalTicks, Math.max(0L, remainingTicks - ticks), sizeRange);
    }

    public NBTTagCompound write() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("species", species);
        tag.setUniqueId("mother", mother);
        if (father != null) {
            tag.setUniqueId("father", father);
        }
        tag.setDouble("motherScale", motherScale);
        tag.setInteger("motherGrowth", motherGrowth);
        tag.setDouble("motherWeight", motherWeight);
        tag.setDouble("motherFamiliarity", motherFamiliarity);
        tag.setDouble("fatherScale", fatherScale);
        tag.setInteger("fatherGrowth", fatherGrowth);
        tag.setDouble("fatherWeight", fatherWeight);
        tag.setString("variant", variant);
        tag.setLong("totalTicks", totalTicks);
        tag.setLong("remainingTicks", remainingTicks);
        if (sizeRange != null) {
            tag.setTag("sizeRange", TraitsNbt.writeSize(sizeRange));
        }
        return tag;
    }

    // Null when a field the egg can't do without is missing.
    public static @Nullable EggData read(NBTTagCompound tag) {
        if (!tag.hasKey("species", 8) || !tag.hasUniqueId("mother") || !tag.hasKey("remainingTicks", 99)) {
            return null;
        }
        return new EggData(
                tag.getString("species"),
                tag.getUniqueId("mother"),
                tag.hasUniqueId("father") ? tag.getUniqueId("father") : null,
                tag.getDouble("motherScale"),
                tag.getInteger("motherGrowth"),
                tag.getDouble("motherWeight"),
                tag.getDouble("motherFamiliarity"),
                tag.getDouble("fatherScale"),
                tag.getInteger("fatherGrowth"),
                tag.getDouble("fatherWeight"),
                tag.getString("variant"),
                tag.getLong("totalTicks"),
                tag.getLong("remainingTicks"),
                tag.hasKey("sizeRange", 10) ? TraitsNbt.readSize(tag.getCompoundTag("sizeRange")) : null);
    }
}
