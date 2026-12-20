package net.modcrafters.minecraft.barnyardromance.core.animal;

import net.minecraft.nbt.NBTTagCompound;

// A slice of the animal record (AnimalSlice, in core) with its 1.12.2 save format: its fields are read from and written
// to the animal's compound, beside the core fields, under the names the newer versions save them as.
public interface NbtSlice<T> extends AnimalSlice<T> {
    T read(NBTTagCompound tag);

    void write(T value, NBTTagCompound tag);
}
