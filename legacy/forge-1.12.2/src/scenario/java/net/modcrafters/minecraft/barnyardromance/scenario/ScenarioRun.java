package net.modcrafters.minecraft.barnyardromance.scenario;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

// One scenario's progress, tick by tick, without Minecraft: the actions it has waiting, the condition it succeeds on,
// and how it ended. It passes when succeed is called, or when its succeedWhen check runs without throwing; it fails when
// anything it runs throws, or when it reaches its tick limit first, with the last reason its check gave.
public final class ScenarioRun {
    public enum Status {
        RUNNING, PASSED, FAILED
    }

    private final String name;
    private final int timeoutTicks;
    private final List<Delayed> delayed = new ArrayList<>();
    private final List<Runnable> conditions = new ArrayList<>();
    private final List<Runnable> cleanUps = new ArrayList<>();
    private Status status = Status.RUNNING;
    private String message = "";
    private int tick;
    private Throwable lastWait;
    private Throwable cause;

    public ScenarioRun(String name, int timeoutTicks) {
        this.name = name;
        this.timeoutTicks = timeoutTicks;
    }

    public String name() {
        return name;
    }

    public Status status() {
        return status;
    }

    // Why it failed, or empty.
    public String message() {
        return message;
    }

    // Ticks since it started: the tick it passed or failed on, once it has.
    public int ticks() {
        return tick;
    }

    // What it failed on, when that was something thrown; null otherwise.
    public Throwable cause() {
        return cause;
    }

    public boolean finished() {
        return status != Status.RUNNING;
    }

    // Runs the scenario's own setup, which schedules the rest.
    public void start(Runnable setup) {
        run(setup);
    }

    // Runs action once, ticks from now (0: on the next tick).
    public void runAfter(int ticks, Runnable action) {
        delayed.add(new Delayed(tick + Math.max(ticks, 0), action));
    }

    // Passes on the first tick check runs without throwing. Until then it's waiting, not failing.
    public void succeedWhen(Runnable check) {
        conditions.add(check);
    }

    // Runs once the scenario has ended, passed or failed, last added first: puts back what it changed in the world.
    public void cleanUp(Runnable action) {
        cleanUps.add(0, action);
    }

    // Each clean-up runs even when an earlier one throws; a throwing clean-up fails a scenario that passed.
    public void runCleanUps() {
        for (Runnable action : cleanUps) {
            try {
                action.run();
            } catch (RuntimeException | AssertionError e) {
                if (status == Status.PASSED) {
                    status = Status.FAILED;
                    message = "Clean-up failed: " + describe(e);
                }
            }
        }
        cleanUps.clear();
    }

    public void succeed() {
        if (status == Status.RUNNING) {
            status = Status.PASSED;
        }
    }

    public void fail(String why) {
        if (status == Status.RUNNING) {
            status = Status.FAILED;
            message = why;
        }
    }

    public void tick() {
        if (finished()) {
            return;
        }
        tick++;
        List<Delayed> due = new ArrayList<>();
        for (Iterator<Delayed> it = delayed.iterator(); it.hasNext(); ) {
            Delayed next = it.next();
            if (next.atTick <= tick) {
                due.add(next);
                it.remove();
            }
        }
        for (Delayed next : due) {
            run(next.action);
            if (finished()) {
                return;
            }
        }
        for (Runnable check : conditions) {
            try {
                check.run();
                succeed();
                return;
            } catch (RuntimeException | AssertionError notYet) {
                lastWait = notYet;
            }
        }
        if (tick >= timeoutTicks) {
            fail("Timed out after " + timeoutTicks + " ticks" + (lastWait == null ? "" : ": " + describe(lastWait)));
        } else if (conditions.isEmpty() && delayed.isEmpty()) {
            fail("Nothing left to wait for, and it never called succeed");
        }
    }

    private void run(Runnable action) {
        try {
            action.run();
        } catch (RuntimeException | AssertionError e) {
            if (status == Status.RUNNING) {
                cause = e;
            }
            fail(describe(e));
        }
    }

    private static String describe(Throwable e) {
        return e.getMessage() == null ? e.toString() : e.getMessage();
    }

    private static final class Delayed {
        final int atTick;
        final Runnable action;

        Delayed(int atTick, Runnable action) {
            this.atTick = atTick;
            this.action = action;
        }
    }
}
