package net.modcrafters.minecraft.barnyardromance.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.modcrafters.minecraft.hearthlib.platform.HearthServices;
import net.modcrafters.minecraft.hearthlib.season.Seasons;
import net.modcrafters.minecraft.hearthlib.season.SubSeason;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

// Runs in every game test run and checks a seasons mod only where it's loaded. Its own run (runGameTestServerSereneSeasons,
// runGametestSereneSeasons) sets barnyard_romance.expect_serene_seasons, so a jar missing there fails instead of skipping.
public final class SeasonModsGameTests {
    public static final List<BreedingGameTests.Case> CASES = List.of(
            new BreedingGameTests.Case("serene_seasons_reports_its_season", 20, SeasonModsGameTests::sereneSeasonsReportsItsSeason)
    );

    private SeasonModsGameTests() {
    }

    // Every sub-season Serene's /season set takes comes back from Hearth Lib's Seasons on plains; a jungle, which Serene
    // gives wet and dry seasons instead, has none. The test sets its own biome: worlds differ between runs.
    public static void sereneSeasonsReportsItsSeason(GameTestHelper helper) {
        if (!HearthServices.PLATFORM.isModLoaded("sereneseasons")) {
            if (Boolean.getBoolean("barnyard_romance.expect_serene_seasons")) {
                throw GameTestCompat.failure(helper, "this run should have Serene Seasons in its mods folder, and it isn't loaded");
            }
            helper.succeed();
            return;
        }
        BlockPos pos = helper.absolutePos(BlockPos.ZERO);
        command(helper, "fillbiome " + area(pos) + " minecraft:plains");
        for (SubSeason season : SubSeason.values()) {
            command(helper, "season set " + season.name().toLowerCase(Locale.ROOT));
            helper.assertTrue(Seasons.at(helper.getLevel(), pos).equals(Optional.of(season)),
                    "after /season set " + season + " Seasons says " + Seasons.at(helper.getLevel(), pos) + " on plains");
        }
        command(helper, "fillbiome " + area(pos) + " minecraft:jungle");
        helper.assertTrue(Seasons.at(helper.getLevel(), pos).isEmpty(), "a jungle has a season: " + Seasons.at(helper.getLevel(), pos));
        helper.succeed();
    }

    private static String area(BlockPos pos) {
        return (pos.getX() - 2) + " " + (pos.getY() - 2) + " " + (pos.getZ() - 2) + " " + (pos.getX() + 2) + " " + (pos.getY() + 2) + " " + (pos.getZ() + 2);
    }

    private static void command(GameTestHelper helper, String command) {
        MinecraftServer server = helper.getLevel().getServer();
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), command);
    }
}
