package net.modcrafters.minecraft.barnyardromance.core.data;

import net.minecraft.nbt.NBTTagCompound;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.animal.TraitsNbt;
import net.modcrafters.minecraft.barnyardromance.pregnancy.Pregnancy;
import net.modcrafters.minecraft.barnyardromance.pregnancy.PregnancyNbt;
import org.jspecify.annotations.Nullable;

import java.util.Optional;

// What the mod keeps on one animal on 1.12.2 (the capability AnimalDataCapability attaches): its record, empty until
// the mod first meets it, the scale its body is drawn and sized at, which the server decides and syncs, and a mother's
// pregnancy.
public final class AnimalData {
    private @Nullable AnimalTraits traits;
    private @Nullable Pregnancy pregnancy;
    private double appliedScale = 1.0;
    private boolean wasBaby;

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

    // Whether it was a baby when it was last looked at, so the server sees it grow up. Not saved: it's set again as the
    // animal joins a world.
    public boolean wasBaby() {
        return wasBaby;
    }

    public void setWasBaby(boolean wasBaby) {
        this.wasBaby = wasBaby;
    }

    public Optional<Pregnancy> pregnancy() {
        return Optional.ofNullable(pregnancy);
    }

    public void setPregnancy(@Nullable Pregnancy pregnancy) {
        this.pregnancy = pregnancy;
    }

    public NBTTagCompound write() {
        return write(false);
    }

    // What a client is sent: the same, but a pregnancy without what stays on the server (Pregnancy.forClient).
    public NBTTagCompound writeForClient() {
        return write(true);
    }

    private NBTTagCompound write(boolean forClient) {
        NBTTagCompound tag = new NBTTagCompound();
        if (traits != null) {
            tag.setTag("traits", TraitsNbt.write(traits));
        }
        tag.setDouble("appliedScale", appliedScale);
        if (pregnancy != null) {
            tag.setTag("pregnancy", PregnancyNbt.write(forClient ? pregnancy.forClient() : pregnancy));
        }
        return tag;
    }

    public void read(NBTTagCompound tag) {
        traits = tag.hasKey("traits", 10) ? TraitsNbt.read(tag.getCompoundTag("traits")) : null;
        appliedScale = tag.hasKey("appliedScale", 99) ? tag.getDouble("appliedScale") : 1.0;
        pregnancy = tag.hasKey("pregnancy", 10) ? PregnancyNbt.read(tag.getCompoundTag("pregnancy")) : null;
    }
}
