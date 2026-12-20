package net.modcrafters.minecraft.barnyardromance.herd;

import net.minecraft.nbt.NBTTagCompound;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.animal.TraitsNbt;
import net.modcrafters.minecraft.barnyardromance.eggs.EggSlices;
import net.modcrafters.minecraft.barnyardromance.eggs.Laying;
import net.modcrafters.minecraft.barnyardromance.eggs.api.RoosterNear;
import net.modcrafters.minecraft.barnyardromance.pregnancy.Pregnancy;
import net.modcrafters.minecraft.barnyardromance.pregnancy.PregnancyNbt;
import org.jspecify.annotations.Nullable;

import static net.modcrafters.minecraft.barnyardromance.familiarity.FamiliaritySlices.CARE;

// What the server last saw of an animal in a herd book, so the book can show it while it isn't loaded, as the newer
// versions' HerdRecord. The pregnancy is kept without its litter; diedAt (game time) and diedClock (overworld clock)
// are -1 while the animal is alive, and cause says what killed it, if the book knows. rooster and boxWithRoom are
// what was around a hen (NONE and false for others).
public final class HerdRecord {
    private final String species;
    private final String name;
    private final AnimalTraits traits;
    private final @Nullable Pregnancy pregnancy;
    private final boolean baby;
    private final long refreshedAt;
    private final long diedAt;
    private final long diedClock;
    private final boolean tamed;
    private final boolean needsTaming;
    private final float health;
    private final float maxHealth;
    private final Laying laying;
    private final RoosterNear rooster;
    private final boolean boxWithRoom;
    // Whether its species gives milk, whether it's sheared, and whether it had wool to shear (as the newer versions'
    // records keep them).
    private final boolean milkable;
    private final boolean shearable;
    private final boolean woolly;
    private final DeathCause cause;

    public HerdRecord(String species, String name, AnimalTraits traits, @Nullable Pregnancy pregnancy, boolean baby, long refreshedAt,
                      long diedAt, long diedClock, boolean tamed, boolean needsTaming, float health, float maxHealth, Laying laying,
                      RoosterNear rooster, boolean boxWithRoom, boolean milkable, boolean shearable, boolean woolly) {
        this(species, name, traits, pregnancy, baby, refreshedAt, diedAt, diedClock, tamed, needsTaming, health, maxHealth, laying, rooster,
                boxWithRoom, milkable, shearable, woolly, DeathCause.NONE);
    }

    public HerdRecord(String species, String name, AnimalTraits traits, @Nullable Pregnancy pregnancy, boolean baby, long refreshedAt,
                      long diedAt, long diedClock, boolean tamed, boolean needsTaming, float health, float maxHealth, Laying laying,
                      RoosterNear rooster, boolean boxWithRoom, boolean milkable, boolean shearable, boolean woolly, DeathCause cause) {
        this.species = species;
        this.name = name;
        this.traits = traits;
        this.pregnancy = pregnancy == null ? null : pregnancy.forClient();
        this.baby = baby;
        this.refreshedAt = refreshedAt;
        this.diedAt = diedAt;
        this.diedClock = diedClock;
        this.tamed = tamed;
        this.needsTaming = needsTaming;
        this.health = health;
        this.maxHealth = maxHealth;
        this.laying = laying;
        this.rooster = rooster;
        this.boxWithRoom = boxWithRoom;
        this.milkable = milkable;
        this.shearable = shearable;
        this.woolly = woolly;
        this.cause = cause;
    }

    public boolean alive() {
        return diedAt < 0L;
    }

    public HerdRecord died(long tick, long clock, DeathCause cause) {
        return new HerdRecord(species, name, traits, pregnancy, baby, refreshedAt, tick, clock, tamed, needsTaming, health, maxHealth,
                laying, rooster, boxWithRoom, milkable, shearable, woolly, cause);
    }

    // Below the familiarity threshold the book stops updating an animal: it keeps the old values and only takes the
    // new familiarity, so it can tell when the animal is familiar again.
    public HerdRecord keptWith(AnimalTraits freshTraits, boolean freshTamed) {
        AnimalTraits kept = traits.with(CARE, traits.get(CARE).withFamiliarity(freshTraits.get(CARE).familiarity()));
        return new HerdRecord(species, name, kept, pregnancy, baby, refreshedAt, diedAt, diedClock, freshTamed, needsTaming, health,
                maxHealth, laying, rooster, boxWithRoom, milkable, shearable, woolly, cause);
    }

    public NBTTagCompound write() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("species", species);
        tag.setString("name", name);
        tag.setTag("traits", TraitsNbt.write(traits));
        if (pregnancy != null) {
            tag.setTag("pregnancy", PregnancyNbt.write(pregnancy));
        }
        tag.setBoolean("baby", baby);
        tag.setLong("refreshedAt", refreshedAt);
        tag.setLong("diedAt", diedAt);
        tag.setLong("diedClock", diedClock);
        tag.setBoolean("tamed", tamed);
        tag.setBoolean("needsTaming", needsTaming);
        tag.setFloat("health", health);
        tag.setFloat("maxHealth", maxHealth);
        EggSlices.LAYING.write(laying, tag);
        tag.setString("rooster", rooster.name());
        tag.setBoolean("boxWithRoom", boxWithRoom);
        tag.setBoolean("milkable", milkable);
        tag.setBoolean("shearable", shearable);
        tag.setBoolean("woolly", woolly);
        tag.setString("cause", cause.name());
        return tag;
    }

    // Null when the record has no species or traits.
    public static @Nullable HerdRecord read(NBTTagCompound tag) {
        if (!tag.hasKey("species", 8) || !tag.hasKey("traits", 10)) {
            return null;
        }
        RoosterNear rooster;
        try {
            rooster = RoosterNear.valueOf(tag.getString("rooster"));
        } catch (IllegalArgumentException unknown) {
            rooster = RoosterNear.NONE;
        }
        return new HerdRecord(
                tag.getString("species"),
                tag.getString("name"),
                TraitsNbt.read(tag.getCompoundTag("traits")),
                tag.hasKey("pregnancy", 10) ? PregnancyNbt.read(tag.getCompoundTag("pregnancy")) : null,
                tag.getBoolean("baby"),
                tag.getLong("refreshedAt"),
                tag.hasKey("diedAt", 99) ? tag.getLong("diedAt") : -1L,
                tag.hasKey("diedClock", 99) ? tag.getLong("diedClock") : -1L,
                tag.getBoolean("tamed"),
                tag.getBoolean("needsTaming"),
                tag.getFloat("health"),
                tag.getFloat("maxHealth"),
                EggSlices.LAYING.read(tag),
                rooster,
                tag.getBoolean("boxWithRoom"),
                tag.getBoolean("milkable"),
                tag.getBoolean("shearable"),
                tag.getBoolean("woolly"),
                cause(tag.getString("cause")));
    }

    public String species() {
        return species;
    }

    public String name() {
        return name;
    }

    public AnimalTraits traits() {
        return traits;
    }

    public @Nullable Pregnancy pregnancy() {
        return pregnancy;
    }

    public boolean baby() {
        return baby;
    }

    public long refreshedAt() {
        return refreshedAt;
    }

    public long diedAt() {
        return diedAt;
    }

    public long diedClock() {
        return diedClock;
    }

    public DeathCause cause() {
        return cause;
    }

    // A cause this version doesn't know, or none saved, reads as NONE.
    private static DeathCause cause(String name) {
        for (DeathCause cause : DeathCause.values()) {
            if (cause.name().equals(name)) {
                return cause;
            }
        }
        return DeathCause.NONE;
    }

    public boolean tamed() {
        return tamed;
    }

    public boolean needsTaming() {
        return needsTaming;
    }

    public float health() {
        return health;
    }

    public float maxHealth() {
        return maxHealth;
    }

    public Laying laying() {
        return laying;
    }

    public RoosterNear rooster() {
        return rooster;
    }

    public boolean boxWithRoom() {
        return boxWithRoom;
    }

    public boolean milkable() {
        return milkable;
    }

    public boolean shearable() {
        return shearable;
    }

    public boolean woolly() {
        return woolly;
    }
}
