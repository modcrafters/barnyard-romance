package net.modcrafters.minecraft.barnyardromance.core.config;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

// A species' milking entries. fromConfig is true when a species entry's own list replaced the built-in one.
public final class MilkSettings {
    public static final MilkSettings NONE = new MilkSettings(Collections.emptyList(), false);

    private final List<MilkEntry> entries;
    private final boolean fromConfig;

    public MilkSettings(List<MilkEntry> entries, boolean fromConfig) {
        this.entries = entries;
        this.fromConfig = fromConfig;
    }

    public List<MilkEntry> entries() {
        return entries;
    }

    public boolean fromConfig() {
        return fromConfig;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof MilkSettings)) {
            return false;
        }
        MilkSettings other = (MilkSettings) o;
        return Objects.equals(entries, other.entries) && fromConfig == other.fromConfig;
    }

    @Override
    public int hashCode() {
        return Objects.hash(entries, fromConfig);
    }

    @Override
    public String toString() {
        return "MilkSettings[entries=" + entries + ", fromConfig=" + fromConfig + "]";
    }
}
