package net.modcrafters.minecraft.barnyardromance.scenario;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

// Marks a public static void method taking a ScenarioHelper as a scenario. A scenario that checks the same thing as one
// of the newer versions' game tests takes that game test's name.
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface Scenario {
    // The tick it fails at if it hasn't passed by then.
    int timeoutTicks() default 200;

    // The width of its fenced plot, inside the fence.
    int plotSize() default 9;
}
