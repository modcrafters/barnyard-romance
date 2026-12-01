package net.modcrafters.minecraft.barnyardromance.fabric.gametest;

import net.modcrafters.minecraft.barnyardromance.gametest.SeasonGameTests;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

import static net.modcrafters.minecraft.barnyardromance.fabric.gametest.FabricBreedingGameTests.PEN;

public class FabricSeasonGameTests {
    @GameTest(structure = PEN, maxTicks = 20)
    public void winterCalfInTheColdIsChilled(GameTestHelper helper) {
        SeasonGameTests.winterCalfInTheColdIsChilled(helper);
    }

    @GameTest(structure = PEN, maxTicks = 20)
    public void winterCalfInAWarmBarnIsNotChilled(GameTestHelper helper) {
        SeasonGameTests.winterCalfInAWarmBarnIsNotChilled(helper);
    }

    @GameTest(structure = PEN, maxTicks = 20)
    public void winterChickHatchedColdIsChilled(GameTestHelper helper) {
        SeasonGameTests.winterChickHatchedColdIsChilled(helper);
    }

    @GameTest(structure = PEN, maxTicks = 20)
    public void earlySummerCalfIsSummerBorn(GameTestHelper helper) {
        SeasonGameTests.earlySummerCalfIsSummerBorn(helper);
    }

    @GameTest(structure = PEN, maxTicks = 20)
    public void noSeasonsModNoMarks(GameTestHelper helper) {
        SeasonGameTests.noSeasonsModNoMarks(helper);
    }

    @GameTest(structure = PEN, maxTicks = 20)
    public void switchedOffSpeciesIsNeverChilled(GameTestHelper helper) {
        SeasonGameTests.switchedOffSpeciesIsNeverChilled(helper);
    }

    @GameTest(structure = PEN, maxTicks = 400)
    public void chilledCalfGrowsSlower(GameTestHelper helper) {
        SeasonGameTests.chilledCalfGrowsSlower(helper);
    }
}
