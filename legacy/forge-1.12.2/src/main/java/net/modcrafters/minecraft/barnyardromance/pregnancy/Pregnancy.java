package net.modcrafters.minecraft.barnyardromance.pregnancy;

import net.minecraft.nbt.NBTTagCompound;
import net.modcrafters.minecraft.barnyardromance.core.config.SizeSettings;
import net.modcrafters.minecraft.barnyardromance.pregnancy.api.PregnancyCare;
import net.modcrafters.minecraft.barnyardromance.pregnancy.api.SkippedTime;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

// A mother's pregnancy on 1.12.2, the newer versions' Pregnancy with the young saved as 1.12.2 compounds. The litter
// is made at conception, while the father is still there to shape it.
public final class Pregnancy {
    private final long conceivedAt;
    private final long durationTicks;
    private final String fatherSpecies;
    private final double fatherScale;
    private final int litterSize;
    private final double motherFamiliarity;
    private final int fatherGrowthTicks;
    private final double fatherWeight;
    private final List<NBTTagCompound> litter;
    private final PregnancyCare care;
    // The father, the time last seen and the player who bred them stay on the server; clients never see them.
    private final @Nullable UUID fatherId;
    private final SkippedTime seen;
    private final @Nullable UUID breederId;
    // The size range the father's scale was set in (see SizeRanges).
    private final @Nullable SizeSettings fatherSizeRange;

    public Pregnancy(long conceivedAt, long durationTicks, String fatherSpecies, double fatherScale, int litterSize,
                     double motherFamiliarity, int fatherGrowthTicks, double fatherWeight, List<NBTTagCompound> litter,
                     PregnancyCare care, @Nullable UUID fatherId, SkippedTime seen, @Nullable UUID breederId,
                     @Nullable SizeSettings fatherSizeRange) {
        this.conceivedAt = conceivedAt;
        this.durationTicks = durationTicks;
        this.fatherSpecies = fatherSpecies;
        this.fatherScale = fatherScale;
        this.litterSize = litterSize;
        this.motherFamiliarity = motherFamiliarity;
        this.fatherGrowthTicks = fatherGrowthTicks;
        this.fatherWeight = fatherWeight;
        this.litter = Collections.unmodifiableList(new ArrayList<>(litter));
        this.care = care;
        this.fatherId = fatherId;
        this.seen = seen;
        this.breederId = breederId;
        this.fatherSizeRange = fatherSizeRange;
    }

    // Set to an exact elapsed time (scenarios, the herd stick's debug steps), so food's gained or lost ticks are dropped.
    public Pregnancy withConceivedAt(long tick) {
        return new Pregnancy(tick, durationTicks, fatherSpecies, fatherScale, litterSize, motherFamiliarity, fatherGrowthTicks,
                fatherWeight, litter, care.withoutTicks(), fatherId, seen, breederId, fatherSizeRange);
    }

    // With its care changed by food (PregnancyCareActions).
    public Pregnancy withCare(PregnancyCare care) {
        return new Pregnancy(conceivedAt, durationTicks, fatherSpecies, fatherScale, litterSize, motherFamiliarity, fatherGrowthTicks,
                fatherWeight, litter, care, fatherId, seen, breederId, fatherSizeRange);
    }

    // Moved on by ticks of skipped time: everything that was counting from a tick now counts from that much earlier.
    public Pregnancy skipped(long ticks, SkippedTime now) {
        return new Pregnancy(conceivedAt - ticks, durationTicks, fatherSpecies, fatherScale, litterSize, motherFamiliarity,
                fatherGrowthTicks, fatherWeight, litter, care.shifted(ticks), fatherId, now, breederId, fatherSizeRange);
    }

    // What a client is sent: no litter, ids or last sighting.
    public Pregnancy forClient() {
        return new Pregnancy(conceivedAt, durationTicks, fatherSpecies, fatherScale, litterSize, motherFamiliarity, fatherGrowthTicks,
                fatherWeight, Collections.<NBTTagCompound>emptyList(), care, null, SkippedTime.UNSEEN, null, fatherSizeRange);
    }

    public long conceivedAt() {
        return conceivedAt;
    }

    public long durationTicks() {
        return durationTicks;
    }

    public String fatherSpecies() {
        return fatherSpecies;
    }

    public double fatherScale() {
        return fatherScale;
    }

    public int litterSize() {
        return litterSize;
    }

    public double motherFamiliarity() {
        return motherFamiliarity;
    }

    public int fatherGrowthTicks() {
        return fatherGrowthTicks;
    }

    public double fatherWeight() {
        return fatherWeight;
    }

    public List<NBTTagCompound> litter() {
        return litter;
    }

    public PregnancyCare care() {
        return care;
    }

    public @Nullable UUID fatherId() {
        return fatherId;
    }

    public SkippedTime seen() {
        return seen;
    }

    public @Nullable UUID breederId() {
        return breederId;
    }

    public @Nullable SizeSettings fatherSizeRange() {
        return fatherSizeRange;
    }
}
