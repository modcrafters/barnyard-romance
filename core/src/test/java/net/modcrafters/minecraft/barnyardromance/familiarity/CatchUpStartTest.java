package net.modcrafters.minecraft.barnyardromance.familiarity;

import net.modcrafters.minecraft.barnyardromance.core.config.HungerSettings;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CatchUpStartTest {
    @Test
    void nothingMissedStartsNothing() {
        assertEquals(CatchUpStart.NONE, CatchUpStart.firstCountedDay(10, 10, HungerSettings.CatchUp.EVERY_DAY));
        assertEquals(CatchUpStart.NONE, CatchUpStart.firstCountedDay(11, 10, HungerSettings.CatchUp.EVERY_DAY));
        // Never settled: its first settle counts nothing.
        assertEquals(CatchUpStart.NONE, CatchUpStart.firstCountedDay(-1, 10, HungerSettings.CatchUp.EVERY_DAY));
    }

    @Test
    void everyDayCountsEveryMissedDay() {
        assertEquals(3, CatchUpStart.firstCountedDay(3, 10, HungerSettings.CatchUp.EVERY_DAY));
    }

    @Test
    void oneDayCountsOnlyTheLast() {
        assertEquals(9, CatchUpStart.firstCountedDay(3, 10, HungerSettings.CatchUp.ONE_DAY));
    }

    @Test
    void noneCountsNothingButLastNight() {
        assertEquals(10, CatchUpStart.firstCountedDay(3, 10, HungerSettings.CatchUp.NONE));
        // A single missed day always counts.
        assertEquals(9, CatchUpStart.firstCountedDay(9, 10, HungerSettings.CatchUp.NONE));
    }
}
