package net.modcrafters.minecraft.barnyardromance.scenario;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

// Every class of scenarios, in the order they run.
final class Scenarios {
    static final List<Class<?>> CLASSES = Collections.unmodifiableList(Arrays.<Class<?>>asList(
            RunnerScenarios.class,
            BootScenarios.class,
            TraitScenarios.class,
            AgeScenarios.class,
            FamiliarityScenarios.class,
            BreedingScenarios.class,
            CourtshipScenarios.class,
            EggScenarios.class,
            HerdScenarios.class,
            UpkeepScenarios.class,
            FeederScenarios.class,
            SuperfoodScenarios.class,
            MilkScenarios.class,
            DropScenarios.class,
            PailScenarios.class,
            VigourScenarios.class,
            FightScenarios.class,
            AdvancementScenarios.class,
            SeasonScenarios.class
    ));

    private Scenarios() {
    }
}
