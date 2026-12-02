package net.modcrafters.minecraft.barnyardromance.fabric.gametest;

import net.modcrafters.minecraft.barnyardromance.gametest.SeasonModsGameTests;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

import static net.modcrafters.minecraft.barnyardromance.fabric.gametest.FabricBreedingGameTests.PEN;

public class FabricSeasonModsGameTests {
    // Fabric makes each game test class when it registers the tests, before any runs: the place to start with no season.
    public FabricSeasonModsGameTests() {
        SeasonModsGameTests.noSeasonByDefault();
    }

    @GameTest(structure = PEN, maxTicks = 20)
    public void sereneSeasonsReportsItsSeason(GameTestHelper helper) {
        SeasonModsGameTests.sereneSeasonsReportsItsSeason(helper);
    }
}
