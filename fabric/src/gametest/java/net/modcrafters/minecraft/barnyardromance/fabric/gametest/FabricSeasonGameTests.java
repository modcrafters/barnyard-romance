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

    @GameTest(structure = PEN, maxTicks = 40)
    public void winterShearingInTheColdChills(GameTestHelper helper) {
        SeasonGameTests.winterShearingInTheColdChills(helper);
    }

    @GameTest(structure = PEN, maxTicks = 20)
    public void winterShearingInAWarmBarnDoesNotChill(GameTestHelper helper) {
        SeasonGameTests.winterShearingInAWarmBarnDoesNotChill(helper);
    }

    @GameTest(structure = PEN, maxTicks = 40)
    public void shearingChillWearsOffWhenWoolGrowsBack(GameTestHelper helper) {
        SeasonGameTests.shearingChillWearsOffWhenWoolGrowsBack(helper);
    }

    @GameTest(structure = PEN, maxTicks = 40)
    public void chillLiftsWhenSeasonsSwitchOff(GameTestHelper helper) {
        SeasonGameTests.chillLiftsWhenSeasonsSwitchOff(helper);
    }

    @GameTest(structure = PEN, maxTicks = 20)
    public void springWoolFactorReachesTheDrops(GameTestHelper helper) {
        SeasonGameTests.springWoolFactorReachesTheDrops(helper);
    }

    @GameTest(structure = PEN, maxTicks = 20)
    public void everyStackOfASpringShearingGetsTheBonus(GameTestHelper helper) {
        SeasonGameTests.everyStackOfASpringShearingGetsTheBonus(helper);
    }

    @GameTest(structure = PEN, maxTicks = 20)
    public void warmingTonicCrafts(GameTestHelper helper) {
        SeasonGameTests.warmingTonicCrafts(helper);
    }

    @GameTest(structure = PEN, maxTicks = 20)
    public void threeTonicDaysCureAChilledCalf(GameTestHelper helper) {
        SeasonGameTests.threeTonicDaysCureAChilledCalf(helper);
    }

    @GameTest(structure = PEN, maxTicks = 20)
    public void tonicRefusedWhenNotChilled(GameTestHelper helper) {
        SeasonGameTests.tonicRefusedWhenNotChilled(helper);
    }

    @GameTest(structure = PEN, maxTicks = 20)
    public void secondTonicSameDayRefused(GameTestHelper helper) {
        SeasonGameTests.secondTonicSameDayRefused(helper);
    }

    @GameTest(structure = PEN, maxTicks = 20)
    public void chilledKidGrowsUpFrail(GameTestHelper helper) {
        SeasonGameTests.chilledKidGrowsUpFrail(helper);
    }

    @GameTest(structure = PEN, maxTicks = 20)
    public void curedKidGrowsUpPlain(GameTestHelper helper) {
        SeasonGameTests.curedKidGrowsUpPlain(helper);
    }

    @GameTest(structure = PEN, maxTicks = 20)
    public void summerBornKidGrowsUpHardy(GameTestHelper helper) {
        SeasonGameTests.summerBornKidGrowsUpHardy(helper);
    }

    @GameTest(structure = PEN, maxTicks = 20)
    public void frailParentsHaveUnmarkedYoung(GameTestHelper helper) {
        SeasonGameTests.frailParentsHaveUnmarkedYoung(helper);
    }

    @GameTest(structure = PEN, maxTicks = 20)
    public void frailSizeStepReachesAppliedSize(GameTestHelper helper) {
        SeasonGameTests.frailSizeStepReachesAppliedSize(helper);
    }

    @GameTest(structure = PEN, maxTicks = 20)
    public void winterRefusalSkipsLoveUntilMidnight(GameTestHelper helper) {
        SeasonGameTests.winterRefusalSkipsLoveUntilMidnight(helper);
    }

    @GameTest(structure = PEN, maxTicks = 20)
    public void aRefusalFromYesterdayIsForgotten(GameTestHelper helper) {
        SeasonGameTests.aRefusalFromYesterdayIsForgotten(helper);
    }

    @GameTest(structure = PEN, maxTicks = 20)
    public void noRefusalOutsideWinter(GameTestHelper helper) {
        SeasonGameTests.noRefusalOutsideWinter(helper);
    }

    @GameTest(structure = PEN, maxTicks = 20)
    public void coldHenSkipsWinterDay(GameTestHelper helper) {
        SeasonGameTests.coldHenSkipsWinterDay(helper);
    }

    @GameTest(structure = PEN, maxTicks = 20)
    public void litCoopKeepsWinterEggs(GameTestHelper helper) {
        SeasonGameTests.litCoopKeepsWinterEggs(helper);
    }

    @GameTest(structure = PEN, maxTicks = 20)
    public void autumnRutMakesMalesFightMoreAndMateCheaper(GameTestHelper helper) {
        SeasonGameTests.autumnRutMakesMalesFightMoreAndMateCheaper(helper);
    }

    @GameTest(structure = PEN, maxTicks = 20)
    public void springEggsHatchSoonerAndMoreOften(GameTestHelper helper) {
        SeasonGameTests.springEggsHatchSoonerAndMoreOften(helper);
    }

    @GameTest(structure = PEN, maxTicks = 20)
    public void herdBookShowsFrail(GameTestHelper helper) {
        SeasonGameTests.herdBookShowsFrail(helper);
    }

    @GameTest(structure = PEN, maxTicks = 20)
    public void springBonusComesBackNextSpring(GameTestHelper helper) {
        SeasonGameTests.springBonusComesBackNextSpring(helper);
    }

    @GameTest(structure = PEN, maxTicks = 20)
    public void aShearedMooshroomsCowIsNotChilled(GameTestHelper helper) {
        SeasonGameTests.aShearedMooshroomsCowIsNotChilled(helper);
    }

    @GameTest(structure = PEN, maxTicks = 20)
    public void aKidGrownUpWithoutSeasonsLosesItsChill(GameTestHelper helper) {
        SeasonGameTests.aKidGrownUpWithoutSeasonsLosesItsChill(helper);
    }

    @GameTest(structure = PEN, maxTicks = 40)
    public void aLockedSummerBornCalfStaysABaby(GameTestHelper helper) {
        SeasonGameTests.aLockedSummerBornCalfStaysABaby(helper);
    }
}
