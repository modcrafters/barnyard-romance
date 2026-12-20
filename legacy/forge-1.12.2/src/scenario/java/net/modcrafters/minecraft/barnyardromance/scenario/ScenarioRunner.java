package net.modcrafters.minecraft.barnyardromance.scenario;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.modcrafters.minecraft.barnyardromance.core.Constants;

import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

// Runs the scenarios one after another on the server's ticks, each in a fresh plot, then writes the report and stops
// the server: exit code 0 when every scenario passed, 1 otherwise. -Dscenarios.only=a,b picks scenarios by name, and
// -Dscenarios.repeat=N runs each one N times, to shake out a flaky one.
final class ScenarioRunner {
    static final Path REPORT = Paths.get("scenarios", "report.txt");

    private final WorldServer world;
    private final Plots plots;
    private final Deque<Method> queue;
    private final List<String> lines = new ArrayList<>();
    private int started;
    private int failed;
    private Method method;
    private ScenarioRun run;
    private BlockPos origin;
    private int size;

    ScenarioRunner(WorldServer world, List<Method> scenarios) {
        this.world = world;
        this.plots = new Plots(world);
        this.queue = new ArrayDeque<>(scenarios);
        plots.clearAll();
    }

    // Every scenario in the listed classes, sorted by class then name, narrowed and repeated by the system properties.
    static List<Method> select(List<Class<?>> classes) {
        List<Method> all = new ArrayList<>();
        for (Class<?> type : classes) {
            List<Method> methods = new ArrayList<>();
            for (Method candidate : type.getDeclaredMethods()) {
                if (candidate.isAnnotationPresent(Scenario.class)) {
                    if (!Modifier.isStatic(candidate.getModifiers()) || !Modifier.isPublic(candidate.getModifiers())
                            || !Arrays.equals(candidate.getParameterTypes(), new Class<?>[]{ScenarioHelper.class})) {
                        throw new IllegalStateException(type.getSimpleName() + "." + candidate.getName()
                                + " must be public static void and take a ScenarioHelper");
                    }
                    methods.add(candidate);
                }
            }
            methods.sort(Comparator.comparing(Method::getName));
            all.addAll(methods);
        }
        String only = System.getProperty("scenarios.only", "").trim();
        if (!only.isEmpty()) {
            Set<String> names = new HashSet<>(Arrays.asList(only.split("\\s*,\\s*")));
            // A scenario by its name, by its class's simple name and its name, as the report writes it, or a whole class
            // by its simple name.
            all.removeIf(candidate -> !names.contains(candidate.getName())
                    && !names.contains(candidate.getDeclaringClass().getSimpleName() + "." + candidate.getName())
                    && !names.contains(candidate.getDeclaringClass().getSimpleName()));
            if (all.isEmpty()) {
                throw new IllegalStateException("No scenario is named " + only);
            }
        }
        int repeat = Integer.getInteger("scenarios.repeat", 1);
        List<Method> repeated = new ArrayList<>();
        for (Method candidate : all) {
            for (int i = 0; i < repeat; i++) {
                repeated.add(candidate);
            }
        }
        return repeated;
    }

    // Called at the end of every server tick.
    void tick() {
        // A world with no players stops ticking its entities 300 ticks after the last one left; a scenario's animals
        // must keep living, however long the run has gone on.
        world.resetUpdateEntityTick();
        if (run != null) {
            run.tick();
            if (run.finished()) {
                finish();
            }
            return;
        }
        if (queue.isEmpty()) {
            stop();
            return;
        }
        begin(queue.poll());
    }

    private void begin(Method next) {
        method = next;
        Scenario settings = next.getAnnotation(Scenario.class);
        size = settings.plotSize();
        origin = plots.origin(started++);
        plots.clear(origin, size);
        plots.build(origin, size);
        run = new ScenarioRun(next.getName(), settings.timeoutTicks());
        ScenarioHelper helper = new ScenarioHelper(run, world, origin, size);
        run.start(() -> invoke(next, helper));
        if (run.finished()) {
            finish();
        }
    }

    private static void invoke(Method scenario, ScenarioHelper helper) {
        try {
            scenario.invoke(null, helper);
        } catch (InvocationTargetException e) {
            Throwable cause = e.getCause();
            if (cause instanceof RuntimeException) {
                throw (RuntimeException) cause;
            }
            if (cause instanceof Error) {
                throw (Error) cause;
            }
            throw new IllegalStateException(cause);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    private void finish() {
        run.runCleanUps();
        String name = method.getDeclaringClass().getSimpleName() + "." + method.getName();
        if (run.status() == ScenarioRun.Status.PASSED) {
            lines.add("PASS " + name + " (" + run.ticks() + " ticks)");
        } else {
            failed++;
            lines.add("FAIL " + name + " at tick " + run.ticks() + ": " + run.message());
            if (run.cause() instanceof AssertionError || run.cause() == null) {
                Constants.LOG.error("Scenario {} failed at tick {}: {}", name, run.ticks(), run.message());
            } else {
                Constants.LOG.error("Scenario {} failed at tick {}: {}", name, run.ticks(), run.message(), run.cause());
            }
        }
        plots.clear(origin, size);
        run = null;
        method = null;
    }

    private void stop() {
        lines.add((started - failed) + " passed, " + failed + " failed, of " + started);
        try {
            Files.createDirectories(REPORT.getParent());
            Files.write(REPORT, lines, StandardCharsets.UTF_8);
        } catch (IOException e) {
            Constants.LOG.error("Couldn't write the scenario report", e);
            failed++;
        }
        Constants.LOG.info("Scenarios finished: {}", lines.get(lines.size() - 1));
        FMLCommonHandler.instance().exitJava(failed == 0 && started > 0 ? 0 : 1, false);
    }
}
