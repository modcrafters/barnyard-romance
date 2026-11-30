package net.modcrafters.minecraft.barnyardromance.compat.environmental;

import net.modcrafters.minecraft.barnyardromance.compat.AnimalModCompat;
import net.modcrafters.minecraft.barnyardromance.core.config.EggSettings;
import net.modcrafters.minecraft.barnyardromance.core.config.MilkEntry;
import net.modcrafters.minecraft.barnyardromance.core.config.SpeciesDefaults;
import net.modcrafters.minecraft.barnyardromance.core.config.SpeciesDefaults.Birth;

import java.util.List;

// Environmental's duck and yak are matched by id, so this does nothing without the mod. The duck lays by the barnyard's
// rules (EnvironmentalDuckEggTimerMixin and EnvironmentalThrownEggMixin turn off the mod's own timer and hatching) and
// shares ducks' breeding ladder; the yak is cattle, milked with an iron bucket only and sheared once a day by the same
// rules as the rest. Its deer, reindeer, zebra and the rest stay out. EnvironmentalLitterMixin keeps its bigger pig and
// hoglin litters off animals the barnyard looks after.
public final class EnvironmentalCompat implements AnimalModCompat {
    public static final String DUCK = "environmental:duck";
    public static final String YAK = "environmental:yak";

    @Override
    public String name() {
        return "environmental";
    }

    @Override
    public String modId() {
        return "environmental";
    }

    @Override
    public List<SpeciesDefaults> species() {
        return List.of(
                SpeciesDefaults.of(DUCK).lays(EggSettings.CHICKEN.withPlainEgg("environmental:duck_egg")).fighter()
                        .onLadder("duck"),
                SpeciesDefaults.of(YAK).born(Birth.CATTLE).fighter().onLadder("yak")
                        .milked(new MilkEntry("minecraft:bucket", "minecraft:milk_bucket", null))
        );
    }
}
