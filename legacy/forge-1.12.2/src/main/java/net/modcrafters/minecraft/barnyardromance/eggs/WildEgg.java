package net.modcrafters.minecraft.barnyardromance.eggs;

import net.minecraft.nbt.NBTTagCompound;

// A fertilized egg that has been out of a nesting box, as the newer versions' WildEgg: it remembers only its species
// and the mother's variant, so eggs of one kind stack. Outside a box it has no countdown (totalTicks 0); a box gives it
// a fresh one when it goes in, and taking it out again throws that away.
public final class WildEgg {
    private final String species;
    private final String variant;
    private final long totalTicks;
    private final long remainingTicks;

    public WildEgg(String species, String variant, long totalTicks, long remainingTicks) {
        this.species = species;
        this.variant = variant;
        this.totalTicks = totalTicks;
        this.remainingTicks = remainingTicks;
    }

    public static WildEgg of(String species, String variant) {
        return new WildEgg(species, variant, 0L, 0L);
    }

    public String species() {
        return species;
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

    public boolean started() {
        return totalTicks > 0L;
    }

    public WildEgg withTicks(long ticks) {
        return new WildEgg(species, variant, ticks, ticks);
    }

    public WildEgg counted(long ticks) {
        return new WildEgg(species, variant, totalTicks, Math.max(0L, remainingTicks - ticks));
    }

    public WildEgg outside() {
        return of(species, variant);
    }

    // A wild egg outside a box saves no countdown, so two of a kind have the same tag and stack.
    public NBTTagCompound write() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("species", species);
        if (!variant.isEmpty()) {
            tag.setString("variant", variant);
        }
        if (started()) {
            tag.setLong("totalTicks", totalTicks);
            tag.setLong("remainingTicks", remainingTicks);
        }
        return tag;
    }

    public static WildEgg read(NBTTagCompound tag) {
        return new WildEgg(tag.getString("species"), tag.getString("variant"), tag.getLong("totalTicks"), tag.getLong("remainingTicks"));
    }
}
