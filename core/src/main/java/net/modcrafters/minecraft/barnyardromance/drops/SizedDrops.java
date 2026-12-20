package net.modcrafters.minecraft.barnyardromance.drops;

import net.modcrafters.minecraft.barnyardromance.api.Sex;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.core.config.SizeSettings;

import java.util.function.BooleanSupplier;
import java.util.function.DoubleSupplier;

// How many of an item an animal of a size, sex and age drops, on death or from shearing: meat by its own curve,
// anything sized (the sized_drops tag: leather, rabbit hide, wool) by vanilla × size; both × sex × age. The rest is left
// alone.
public final class SizedDrops {
    private SizedDrops() {
    }

    public static int count(
            BarnyardConfig config,
            String speciesId,
            Sex sex,
            double scale,
            boolean old,
            String itemId,
            BooleanSupplier sized,
            int count,
            DoubleSupplier random
    ) {
        if (count <= 0) {
            return count;
        }
        double sexAge = Yield.sexAge(sex, old, config.tuning());
        if (MeatDrop.isMeat(itemId)) {
            SizeSettings range = config.defaultSize();
            return MeatDrop.resizedCount(itemId, count, scale, range.smallest(), range.largest(), sexAge,
                    random.getAsDouble(), random.getAsDouble());
        }
        if (!sized.getAsBoolean()) {
            return count;
        }
        SizeSettings size = config.sizeFor(speciesId);
        double base = sex == Sex.FEMALE ? size.femaleScale() : size.maleScale();
        return Yield.round(count * Yield.size(scale, base, config.tuning().yieldScaleExponent()) * sexAge, random.getAsDouble());
    }
}
