package net.modcrafters.minecraft.barnyardromance.scenario;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

// The scenario runner's bookkeeping, which decides pass and fail for every 1.12.2 scenario.
class ScenarioRunTest {
    @Test
    void succeedingInSetupPassesAtTickZero() {
        ScenarioRun run = new ScenarioRun("a", 20);
        run.start(run::succeed);

        assertEquals(ScenarioRun.Status.PASSED, run.status());
        assertEquals(0, run.ticks());
    }

    @Test
    void anActionRunsOnTheTickItWasScheduledFor() {
        ScenarioRun run = new ScenarioRun("a", 20);
        AtomicInteger ranAt = new AtomicInteger(-1);
        run.start(() -> run.runAfter(5, () -> {
            ranAt.set(run.ticks());
            run.succeed();
        }));
        for (int i = 0; i < 10; i++) {
            run.tick();
        }

        assertEquals(5, ranAt.get());
        assertEquals(ScenarioRun.Status.PASSED, run.status());
        assertEquals(5, run.ticks());
    }

    @Test
    void succeedWhenWaitsUntilTheCheckHolds() {
        ScenarioRun run = new ScenarioRun("a", 20);
        AtomicInteger counter = new AtomicInteger();
        run.start(() -> run.succeedWhen(() -> {
            if (counter.incrementAndGet() < 3) {
                throw new AssertionError("only " + counter.get());
            }
        }));
        while (!run.finished()) {
            run.tick();
        }

        assertEquals(ScenarioRun.Status.PASSED, run.status());
        assertEquals(3, run.ticks());
    }

    @Test
    void aCheckThatNeverHoldsTimesOutWithItsLastReason() {
        ScenarioRun run = new ScenarioRun("a", 4);
        run.start(() -> run.succeedWhen(() -> {
            throw new AssertionError("the cow is still not pregnant");
        }));
        while (!run.finished()) {
            run.tick();
        }

        assertEquals(ScenarioRun.Status.FAILED, run.status());
        assertEquals(4, run.ticks());
        assertEquals("Timed out after 4 ticks: the cow is still not pregnant", run.message());
    }

    @Test
    void anActionThatThrowsFailsAtOnce() {
        ScenarioRun run = new ScenarioRun("a", 20);
        run.start(() -> run.runAfter(2, () -> {
            throw new IllegalStateException("no calf");
        }));
        while (!run.finished()) {
            run.tick();
        }

        assertEquals(ScenarioRun.Status.FAILED, run.status());
        assertEquals(2, run.ticks());
        assertEquals("no calf", run.message());
    }

    @Test
    void setupThatThrowsFails() {
        ScenarioRun run = new ScenarioRun("a", 20);
        run.start(() -> {
            throw new AssertionError("broken setup");
        });

        assertEquals(ScenarioRun.Status.FAILED, run.status());
        assertEquals("broken setup", run.message());
    }

    @Test
    void aScenarioThatWaitsForNothingAndNeverSucceedsFails() {
        ScenarioRun run = new ScenarioRun("a", 20);
        run.start(() -> {
        });
        run.tick();

        assertEquals(ScenarioRun.Status.FAILED, run.status());
        assertTrue(run.message().contains("never called succeed"));
    }

    @Test
    void theFirstEndingSticks() {
        ScenarioRun run = new ScenarioRun("a", 20);
        run.start(() -> {
            run.fail("first");
            run.succeed();
            run.fail("second");
        });

        assertEquals(ScenarioRun.Status.FAILED, run.status());
        assertEquals("first", run.message());
    }

    @Test
    void cleanUpsRunLastFirstAndEvenAfterAFailure() {
        ScenarioRun run = new ScenarioRun("a", 20);
        StringBuilder order = new StringBuilder();
        run.start(() -> {
            run.cleanUp(() -> order.append("first "));
            run.cleanUp(() -> {
                order.append("second ");
                throw new IllegalStateException("broken");
            });
            run.fail("the cow ran off");
        });
        run.runCleanUps();

        assertEquals("second first ", order.toString());
        assertEquals("the cow ran off", run.message());
    }

    @Test
    void aBrokenCleanUpFailsAPassedScenario() {
        ScenarioRun run = new ScenarioRun("a", 20);
        run.start(() -> {
            run.cleanUp(() -> {
                throw new IllegalStateException("the clock is stuck");
            });
            run.succeed();
        });
        run.runCleanUps();

        assertEquals(ScenarioRun.Status.FAILED, run.status());
        assertEquals("Clean-up failed: the clock is stuck", run.message());
    }
}
