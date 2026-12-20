package net.modcrafters.minecraft.barnyardromance;

import net.modcrafters.minecraft.barnyardromance.core.Feature;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

// The features' names, in registration order. Logs and checks go by these, so moving a feature to another package or
// class must keep its name.
class FeatureNamesSnapshotTest {
    @Test
    void everyFeatureKeepsItsNameAndPlace() {
        assertEquals(List.of("familiarity", "breeding", "pregnancy", "eggs", "feed", "food", "milk", "pail", "shear",
                        "vigour", "rivalry", "drops", "herd", "stats", "seasons", "advancement", "naturalist", "untitled_duck_mod",
                        "friends_and_foes", "meadow", "autumnity", "environmental"),
                BarnyardFeatures.all().stream().map(Feature::name).toList());
    }
}
