package net.modcrafters.minecraft.barnyardromance.fabric.gametest;

import net.modcrafters.minecraft.barnyardromance.gametest.BodySizeGameTests;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

import static net.modcrafters.minecraft.barnyardromance.fabric.gametest.FabricBreedingGameTests.PEN;

public class FabricBodySizeGameTests {
    @GameTest(structure = PEN, maxTicks = 20)
    public void aBigCowHasABigHitbox(GameTestHelper helper) {
        BodySizeGameTests.aBigCowHasABigHitbox(helper);
    }

    @GameTest(structure = PEN, maxTicks = 20)
    public void aBigHorseHasABigHitbox(GameTestHelper helper) {
        BodySizeGameTests.aBigHorseHasABigHitbox(helper);
    }

    @GameTest(structure = PEN, maxTicks = 20)
    public void aCalfKeepsVanillasBabySize(GameTestHelper helper) {
        BodySizeGameTests.aCalfKeepsVanillasBabySize(helper);
    }

    @GameTest(structure = PEN, maxTicks = 20)
    public void aCalfGrowsIntoItsSize(GameTestHelper helper) {
        BodySizeGameTests.aCalfGrowsIntoItsSize(helper);
    }

    @GameTest(structure = PEN, maxTicks = 20)
    public void aSittingCamelKeepsItsSize(GameTestHelper helper) {
        BodySizeGameTests.aSittingCamelKeepsItsSize(helper);
    }

    @GameTest(structure = PEN, maxTicks = 20)
    public void aBigHorsesSeatIsHigherByItsSize(GameTestHelper helper) {
        BodySizeGameTests.aBigHorsesSeatIsHigherByItsSize(helper);
    }
}
