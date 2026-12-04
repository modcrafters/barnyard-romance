package net.modcrafters.minecraft.barnyardromance.core.data;

import net.minecraft.nbt.NBTTagCompound;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.animal.TraitsNbt;
import org.jspecify.annotations.Nullable;

import java.util.Optional;

// What the mod keeps on one animal on 1.12.2 (the capability AnimalDataCapability attaches): its record, empty until
// the mod first meets it, and the scale its body is drawn and sized at, which the server decides and syncs.
public final class AnimalData {
    private @Nullable AnimalTraits traits;
    private double appliedScale = 1.0;

    public Optional<AnimalTraits> traits() {
        return Optional.ofNullable(traits);
    }

    public void setTraits(@Nullable AnimalTraits traits) {
        this.traits = traits;
    }

    // 1.0 for a vanilla body: a baby, an untracked animal, or visibleSize off.
    public double appliedScale() {
        return appliedScale;
    }

    public void setAppliedScale(double appliedScale) {
        this.appliedScale = appliedScale;
    }

    public NBTTagCompound write() {
        NBTTagCompound tag = new NBTTagCompound();
        if (traits != null) {
            tag.setTag("traits", TraitsNbt.write(traits));
        }
        tag.setDouble("appliedScale", appliedScale);
        return tag;
    }

    public void read(NBTTagCompound tag) {
        traits = tag.hasKey("traits", 10) ? TraitsNbt.read(tag.getCompoundTag("traits")) : null;
        appliedScale = tag.hasKey("appliedScale", 99) ? tag.getDouble("appliedScale") : 1.0;
    }
}
