package net.modcrafters.minecraft.barnyardromance.core.animal;

// A feature's own part of the animal record (see AnimalTraits.get and with). Each game build gives its slices their
// save format: CodecSlice on the newer versions, NbtSlice on 1.12.2. Slices are singleton keys, compared by identity, so
// an animal that never set one reads as its defaultValue without deep-hashing it.
public interface AnimalSlice<T> {
    // Unique among the slices; it names the slice in AnimalTraits.toString and in each build's registration.
    String name();

    T defaultValue();
}
