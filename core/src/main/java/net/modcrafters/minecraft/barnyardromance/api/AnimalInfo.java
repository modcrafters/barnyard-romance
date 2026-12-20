package net.modcrafters.minecraft.barnyardromance.api;

import java.util.Objects;
import java.util.Optional;

/**
 * One tracked animal, as the stat card shows it. scale is its size multiplier; ageTicks is -1 when its birth isn't
 * known; familiarity runs from 0 to 1, and familiar is whether it has reached the familiar mark; wildCaught is an
 * animal tamed as an adult, whose familiarity is capped.
 */
public final class AnimalInfo {
    private final Sex sex;
    private final double scale;
    private final SizeClass sizeClass;
    private final AgeStage ageStage;
    private final long ageTicks;
    private final double familiarity;
    private final boolean familiar;
    private final boolean wildCaught;
    private final Optional<PregnancyInfo> pregnancy;

    public AnimalInfo(Sex sex, double scale, SizeClass sizeClass, AgeStage ageStage, long ageTicks, double familiarity,
            boolean familiar, boolean wildCaught, Optional<PregnancyInfo> pregnancy) {
        this.sex = sex;
        this.scale = scale;
        this.sizeClass = sizeClass;
        this.ageStage = ageStage;
        this.ageTicks = ageTicks;
        this.familiarity = familiarity;
        this.familiar = familiar;
        this.wildCaught = wildCaught;
        this.pregnancy = pregnancy;
    }

    public Sex sex() {
        return sex;
    }

    public double scale() {
        return scale;
    }

    public SizeClass sizeClass() {
        return sizeClass;
    }

    public AgeStage ageStage() {
        return ageStage;
    }

    public long ageTicks() {
        return ageTicks;
    }

    public double familiarity() {
        return familiarity;
    }

    public boolean familiar() {
        return familiar;
    }

    public boolean wildCaught() {
        return wildCaught;
    }

    public Optional<PregnancyInfo> pregnancy() {
        return pregnancy;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof AnimalInfo)) {
            return false;
        }
        AnimalInfo other = (AnimalInfo) o;
        return Objects.equals(sex, other.sex)
                && Double.compare(scale, other.scale) == 0
                && Objects.equals(sizeClass, other.sizeClass)
                && Objects.equals(ageStage, other.ageStage)
                && ageTicks == other.ageTicks
                && Double.compare(familiarity, other.familiarity) == 0
                && familiar == other.familiar
                && wildCaught == other.wildCaught
                && Objects.equals(pregnancy, other.pregnancy);
    }

    @Override
    public int hashCode() {
        return Objects.hash(sex, scale, sizeClass, ageStage, ageTicks, familiarity, familiar, wildCaught, pregnancy);
    }

    @Override
    public String toString() {
        return "AnimalInfo[sex=" + sex + ", scale=" + scale + ", sizeClass=" + sizeClass + ", ageStage=" + ageStage + ", ageTicks=" + ageTicks + ", familiarity=" + familiarity + ", familiar=" + familiar + ", wildCaught=" + wildCaught + ", pregnancy=" + pregnancy + "]";
    }
}
