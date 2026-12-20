package net.modcrafters.minecraft.barnyardromance.stats.api;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import net.modcrafters.minecraft.barnyardromance.api.AgeStage;
import net.modcrafters.minecraft.barnyardromance.eggs.api.EggOutlook;
import net.modcrafters.minecraft.barnyardromance.herd.api.Familiar;
import net.modcrafters.minecraft.barnyardromance.shear.api.ShearState;
import net.modcrafters.minecraft.hearthlib.text.Text;
import net.modcrafters.minecraft.hearthlib.util.Jdk;
import org.jspecify.annotations.Nullable;

// Everything the stat sheet can say about one animal. Start from builder(), which leaves every value "not shown".
public final class AnimalFacts {
    private final String sizeLetter;
    private final AgeStage stage;
    // -1 when unknown.
    private final long ageTicks;
    // Counted on the overworld clock, like the once-a-day rule.
    private final boolean fedToday;
    // The feeding block that fed it today, by name; empty when none did.
    private final Text fedBy;
    // -1 when never fed.
    private final long ticksSinceFed;
    private final boolean pregnant;
    // How far along, 0 to 1.
    private final double pregnancy;
    private final long dueTicks;
    // Empty when there is no milk row.
    private final Text milk;
    private final double familiarity;
    // Negative when not shown; only grown females show it.
    private final double fertility;
    // -1 when the animal is loaded.
    private final long seenTicksAgo;
    private final Familiar familiar;
    // -1 while alive.
    private final long diedDay;
    private final ShearState shear;
    // What shearing turns the animal into, as a name; empty when it stays itself.
    private final Text shearsInto;
    private final boolean grumpy;
    // What a hen lays tomorrow; null for everything else.
    private final @Nullable EggOutlook eggs;
    // The highest familiarity a wild-caught animal can reach; 1 for everything else.
    private final double cap;
    // Killed by another male in a fight.
    private final boolean killedByRival;
    // Ran off for want of care; the note stays until it is familiar again.
    private final boolean ranAway;
    // -1 hides the row.
    private final long growthTicks;
    // -1 hides the row.
    private final double weight;
    private final float health;
    // 0 or less hides the health row.
    private final float maxHealth;
    // -1 hides the row.
    private final double vigour;
    private final boolean vigourHungry;
    // Already labelled: "Eggs: 2/3 today" or "Rooster: ...".
    private final Text eggsToday;
    // The value only; empty hides the row.
    private final Text breeding;
    private final Text father;
    private final Text lastBirth;
    // What the seasons did to it, one note each (born in early summer or winter, Chilled, Frail or Hardy); empty for none.
    private final List<Text> seasonNotes;

    public AnimalFacts(String sizeLetter, AgeStage stage, long ageTicks, boolean fedToday, Text fedBy,
            long ticksSinceFed, boolean pregnant, double pregnancy, long dueTicks, Text milk, double familiarity,
            double fertility, long seenTicksAgo, Familiar familiar, long diedDay, ShearState shear, Text shearsInto,
            boolean grumpy, @Nullable EggOutlook eggs, double cap, boolean killedByRival, boolean ranAway,
            long growthTicks, double weight, float health, float maxHealth, double vigour, boolean vigourHungry,
            Text eggsToday, Text breeding, Text father, Text lastBirth, List<Text> seasonNotes) {
        this.sizeLetter = sizeLetter;
        this.stage = stage;
        this.ageTicks = ageTicks;
        this.fedToday = fedToday;
        this.fedBy = fedBy;
        this.ticksSinceFed = ticksSinceFed;
        this.pregnant = pregnant;
        this.pregnancy = pregnancy;
        this.dueTicks = dueTicks;
        this.milk = milk;
        this.familiarity = familiarity;
        this.fertility = fertility;
        this.seenTicksAgo = seenTicksAgo;
        this.familiar = familiar;
        this.diedDay = diedDay;
        this.shear = shear;
        this.shearsInto = shearsInto;
        this.grumpy = grumpy;
        this.eggs = eggs;
        this.cap = cap;
        this.killedByRival = killedByRival;
        this.ranAway = ranAway;
        this.growthTicks = growthTicks;
        this.weight = weight;
        this.health = health;
        this.maxHealth = maxHealth;
        this.vigour = vigour;
        this.vigourHungry = vigourHungry;
        this.eggsToday = eggsToday;
        this.breeding = breeding;
        this.father = father;
        this.lastBirth = lastBirth;
        this.seasonNotes = seasonNotes;
    }

    public static Builder builder(String sizeLetter, AgeStage stage) {
        return new Builder(sizeLetter, stage);
    }

    public static final class Builder {
        private final String sizeLetter;
        private final AgeStage stage;
        private long ageTicks = -1L;
        private boolean fedToday = false;
        private Text fedBy = Text.EMPTY;
        private long ticksSinceFed = -1L;
        private boolean pregnant = false;
        private double pregnancy = -1.0;
        private long dueTicks = -1L;
        private Text milk = Text.EMPTY;
        private double familiarity = -1.0;
        private double fertility = -1.0;
        private long seenTicksAgo = -1L;
        private Familiar familiar = Familiar.FAMILIAR;
        private long diedDay = -1L;
        private ShearState shear = ShearState.NONE;
        private Text shearsInto = Text.EMPTY;
        private boolean grumpy = false;
        private @Nullable EggOutlook eggs = null;
        private double cap = 1.0;
        private boolean killedByRival = false;
        private boolean ranAway = false;
        private long growthTicks = -1L;
        private double weight = -1.0;
        private float health = -1.0F;
        private float maxHealth = -1.0F;
        private double vigour = -1.0;
        private boolean vigourHungry = false;
        private Text eggsToday = Text.EMPTY;
        private Text breeding = Text.EMPTY;
        private Text father = Text.EMPTY;
        private Text lastBirth = Text.EMPTY;
        private List<Text> seasonNotes = Collections.emptyList();

        private Builder(String sizeLetter, AgeStage stage) {
            this.sizeLetter = sizeLetter;
            this.stage = stage;
        }

        public Builder ageTicks(long ageTicks) {
            this.ageTicks = ageTicks;
            return this;
        }

        public Builder fedBy(Text fedBy) {
            this.fedBy = fedBy;
            return this;
        }

        public Builder fedToday(boolean fedToday) {
            this.fedToday = fedToday;
            return this;
        }

        public Builder ticksSinceFed(long ticksSinceFed) {
            this.ticksSinceFed = ticksSinceFed;
            return this;
        }

        public Builder pregnant(boolean pregnant) {
            this.pregnant = pregnant;
            return this;
        }

        public Builder pregnancy(double pregnancy) {
            this.pregnancy = pregnancy;
            return this;
        }

        public Builder dueTicks(long dueTicks) {
            this.dueTicks = dueTicks;
            return this;
        }

        public Builder milk(Text milk) {
            this.milk = milk;
            return this;
        }

        public Builder familiarity(double familiarity) {
            this.familiarity = familiarity;
            return this;
        }

        public Builder fertility(double fertility) {
            this.fertility = fertility;
            return this;
        }

        public Builder seenTicksAgo(long seenTicksAgo) {
            this.seenTicksAgo = seenTicksAgo;
            return this;
        }

        public Builder familiar(Familiar familiar) {
            this.familiar = familiar;
            return this;
        }

        public Builder diedDay(long diedDay) {
            this.diedDay = diedDay;
            return this;
        }

        public Builder shear(ShearState shear) {
            this.shear = shear;
            return this;
        }

        public Builder shearsInto(Text shearsInto) {
            this.shearsInto = shearsInto;
            return this;
        }

        public Builder grumpy(boolean grumpy) {
            this.grumpy = grumpy;
            return this;
        }

        public Builder eggs(@Nullable EggOutlook eggs) {
            this.eggs = eggs;
            return this;
        }

        public Builder cap(double cap) {
            this.cap = cap;
            return this;
        }

        public Builder killedByRival(boolean killedByRival) {
            this.killedByRival = killedByRival;
            return this;
        }

        public Builder ranAway(boolean ranAway) {
            this.ranAway = ranAway;
            return this;
        }

        public Builder growthTicks(long growthTicks) {
            this.growthTicks = growthTicks;
            return this;
        }

        public Builder weight(double weight) {
            this.weight = weight;
            return this;
        }

        public Builder health(float health) {
            this.health = health;
            return this;
        }

        public Builder maxHealth(float maxHealth) {
            this.maxHealth = maxHealth;
            return this;
        }

        public Builder vigour(double vigour) {
            this.vigour = vigour;
            return this;
        }

        public Builder vigourHungry(boolean vigourHungry) {
            this.vigourHungry = vigourHungry;
            return this;
        }

        public Builder eggsToday(Text eggsToday) {
            this.eggsToday = eggsToday;
            return this;
        }

        public Builder breeding(Text breeding) {
            this.breeding = breeding;
            return this;
        }

        public Builder father(Text father) {
            this.father = father;
            return this;
        }

        public Builder lastBirth(Text lastBirth) {
            this.lastBirth = lastBirth;
            return this;
        }

        public Builder seasonNotes(List<Text> seasonNotes) {
            this.seasonNotes = Jdk.copyOf(seasonNotes);
            return this;
        }

        public AnimalFacts build() {
            return new AnimalFacts(sizeLetter, stage,
                    ageTicks,
                    fedToday,
                    fedBy,
                    ticksSinceFed,
                    pregnant,
                    pregnancy,
                    dueTicks,
                    milk,
                    familiarity,
                    fertility,
                    seenTicksAgo,
                    familiar,
                    diedDay,
                    shear,
                    shearsInto,
                    grumpy,
                    eggs,
                    cap,
                    killedByRival,
                    ranAway,
                    growthTicks,
                    weight,
                    health,
                    maxHealth,
                    vigour,
                    vigourHungry,
                    eggsToday,
                    breeding,
                    father,
                    lastBirth,
                    seasonNotes);
        }
    }

    public String sizeLetter() {
        return sizeLetter;
    }

    public AgeStage stage() {
        return stage;
    }

    public long ageTicks() {
        return ageTicks;
    }

    public boolean fedToday() {
        return fedToday;
    }

    public Text fedBy() {
        return fedBy;
    }

    public long ticksSinceFed() {
        return ticksSinceFed;
    }

    public boolean pregnant() {
        return pregnant;
    }

    public double pregnancy() {
        return pregnancy;
    }

    public long dueTicks() {
        return dueTicks;
    }

    public Text milk() {
        return milk;
    }

    public double familiarity() {
        return familiarity;
    }

    public double fertility() {
        return fertility;
    }

    public long seenTicksAgo() {
        return seenTicksAgo;
    }

    public Familiar familiar() {
        return familiar;
    }

    public long diedDay() {
        return diedDay;
    }

    public ShearState shear() {
        return shear;
    }

    public Text shearsInto() {
        return shearsInto;
    }

    public boolean grumpy() {
        return grumpy;
    }

    public @Nullable EggOutlook eggs() {
        return eggs;
    }

    public double cap() {
        return cap;
    }

    public boolean killedByRival() {
        return killedByRival;
    }

    public boolean ranAway() {
        return ranAway;
    }

    public long growthTicks() {
        return growthTicks;
    }

    public double weight() {
        return weight;
    }

    public float health() {
        return health;
    }

    public float maxHealth() {
        return maxHealth;
    }

    public double vigour() {
        return vigour;
    }

    public boolean vigourHungry() {
        return vigourHungry;
    }

    public Text eggsToday() {
        return eggsToday;
    }

    public Text breeding() {
        return breeding;
    }

    public Text father() {
        return father;
    }

    public Text lastBirth() {
        return lastBirth;
    }

    public List<Text> seasonNotes() {
        return seasonNotes;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof AnimalFacts)) {
            return false;
        }
        AnimalFacts other = (AnimalFacts) o;
        return Objects.equals(sizeLetter, other.sizeLetter)
                && Objects.equals(stage, other.stage)
                && ageTicks == other.ageTicks
                && fedToday == other.fedToday
                && Objects.equals(fedBy, other.fedBy)
                && ticksSinceFed == other.ticksSinceFed
                && pregnant == other.pregnant
                && Double.compare(pregnancy, other.pregnancy) == 0
                && dueTicks == other.dueTicks
                && Objects.equals(milk, other.milk)
                && Double.compare(familiarity, other.familiarity) == 0
                && Double.compare(fertility, other.fertility) == 0
                && seenTicksAgo == other.seenTicksAgo
                && Objects.equals(familiar, other.familiar)
                && diedDay == other.diedDay
                && Objects.equals(shear, other.shear)
                && Objects.equals(shearsInto, other.shearsInto)
                && grumpy == other.grumpy
                && Objects.equals(eggs, other.eggs)
                && Double.compare(cap, other.cap) == 0
                && killedByRival == other.killedByRival
                && ranAway == other.ranAway
                && growthTicks == other.growthTicks
                && Double.compare(weight, other.weight) == 0
                && Float.compare(health, other.health) == 0
                && Float.compare(maxHealth, other.maxHealth) == 0
                && Double.compare(vigour, other.vigour) == 0
                && vigourHungry == other.vigourHungry
                && Objects.equals(eggsToday, other.eggsToday)
                && Objects.equals(breeding, other.breeding)
                && Objects.equals(father, other.father)
                && Objects.equals(lastBirth, other.lastBirth)
                && Objects.equals(seasonNotes, other.seasonNotes);
    }

    @Override
    public int hashCode() {
        return Objects.hash(sizeLetter, stage, ageTicks, fedToday, fedBy, ticksSinceFed, pregnant, pregnancy, dueTicks, milk, familiarity, fertility, seenTicksAgo, familiar, diedDay, shear, shearsInto, grumpy, eggs, cap, killedByRival, ranAway, growthTicks, weight, health, maxHealth, vigour, vigourHungry, eggsToday, breeding, father, lastBirth, seasonNotes);
    }

    @Override
    public String toString() {
        return "AnimalFacts[sizeLetter=" + sizeLetter + ", stage=" + stage + ", ageTicks=" + ageTicks + ", fedToday=" + fedToday + ", fedBy=" + fedBy + ", ticksSinceFed=" + ticksSinceFed + ", pregnant=" + pregnant + ", pregnancy=" + pregnancy + ", dueTicks=" + dueTicks + ", milk=" + milk + ", familiarity=" + familiarity + ", fertility=" + fertility + ", seenTicksAgo=" + seenTicksAgo + ", familiar=" + familiar + ", diedDay=" + diedDay + ", shear=" + shear + ", shearsInto=" + shearsInto + ", grumpy=" + grumpy + ", eggs=" + eggs + ", cap=" + cap + ", killedByRival=" + killedByRival + ", ranAway=" + ranAway + ", growthTicks=" + growthTicks + ", weight=" + weight + ", health=" + health + ", maxHealth=" + maxHealth + ", vigour=" + vigour + ", vigourHungry=" + vigourHungry + ", eggsToday=" + eggsToday + ", breeding=" + breeding + ", father=" + father + ", lastBirth=" + lastBirth + ", seasonNotes=" + seasonNotes + "]";
    }
}
