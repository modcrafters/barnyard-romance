package net.modcrafters.minecraft.barnyardromance.core.config;

import org.jspecify.annotations.Nullable;

import java.util.Objects;

// One way to milk a species: holding the item bucket gives the item result (both item ids), with the sound id if
// there is one. The bucket may instead be # and an item tag, such as #barnyard_romance:pails. MilkItems checks a held
// item against it.
public final class MilkEntry {
    public static final String TAG_PREFIX = "#";

    private final String bucket;
    private final String result;
    private final @Nullable String sound;

    public MilkEntry(String bucket, String result, @Nullable String sound) {
        this.bucket = bucket;
        this.result = result;
        this.sound = sound;
    }

    public String bucket() {
        return bucket;
    }

    public String result() {
        return result;
    }

    public @Nullable String sound() {
        return sound;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof MilkEntry)) {
            return false;
        }
        MilkEntry other = (MilkEntry) o;
        return Objects.equals(bucket, other.bucket)
                && Objects.equals(result, other.result)
                && Objects.equals(sound, other.sound);
    }

    @Override
    public int hashCode() {
        return Objects.hash(bucket, result, sound);
    }

    @Override
    public String toString() {
        return "MilkEntry[bucket=" + bucket + ", result=" + result + ", sound=" + sound + "]";
    }
}
