package net.modcrafters.minecraft.barnyardromance.gametest;

import net.modcrafters.minecraft.hearthlib.platform.HearthServices;
import net.minecraft.gametest.framework.GameTestHelper;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

// Runs in every game test run. A farm-mods run names the mods it should have in barnyard_romance.expect_mods; one whose
// jar is missing fails here, even before any test of that mod exists. A run with no mods named passes.
public final class FarmModsGameTests {
    public static final List<BreedingGameTests.Case> CASES = List.of(
            new BreedingGameTests.Case("expected_farm_mods_are_loaded", 20, FarmModsGameTests::expectedFarmModsAreLoaded),
            new BreedingGameTests.Case("farm_mod_ladders_load", 20, FarmModsGameTests::farmModLaddersLoad),
            new BreedingGameTests.Case("compat_mixins_apply", 20, FarmModsGameTests::compatMixinsApply)
    );

    private FarmModsGameTests() {
    }

    public static void expectedFarmModsAreLoaded(GameTestHelper helper) {
        for (String id : System.getProperty("barnyard_romance.expect_mods", "").split(",")) {
            String mod = id.trim();
            if (!mod.isEmpty() && !HearthServices.PLATFORM.isModLoaded(mod)) {
                throw GameTestCompat.failure(helper, "this run should have " + mod + " in its mods folder, and it isn't loaded");
            }
        }
        helper.succeed();
    }

    // The ladders each farm mod brings, which load only while that mod's animal is registered and tracked. The duck
    // ladder is shared, so it loads with either duck mod.
    private static final Map<String, List<String>> LADDERS = Map.of(
            "untitledduckmod", List.of("goose_10", "goose_100", "duck_10", "duck_100"),
            "friendsandfoes", List.of("moobloom_10", "moobloom_100"),
            "meadow", List.of("water_buffalo_10", "water_buffalo_100", "wooly_cow_10", "wooly_cow_100"),
            "autumnity", List.of("turkey_10", "turkey_100"),
            "environmental", List.of("yak_10", "yak_100", "duck_10", "duck_100")
    );

    public static void farmModLaddersLoad(GameTestHelper helper) {
        for (Map.Entry<String, List<String>> mod : LADDERS.entrySet()) {
            if (!HearthServices.PLATFORM.isModLoaded(mod.getKey())) {
                continue;
            }
            for (String name : mod.getValue()) {
                int split = name.lastIndexOf('_');
                helper.assertTrue(AdvancementGameTests.ladderLoaded(helper, name.substring(0, split), Integer.parseInt(name.substring(split + 1))),
                        "ladder/" + name + " isn't loaded, and " + mod.getKey() + " is");
            }
        }
        helper.succeed();
    }

    // A compat mixin: the mod it's for, the class it changes and one of its handlers, which Mixin merges into that class
    // (under a longer name that keeps this one) when the mixin is applied.
    private record CompatMixin(String mod, String target, String handler) {
    }

    private static final List<CompatMixin> COMPAT_MIXINS = List.of(
            new CompatMixin("naturalist", "com.crispytwig.naturalist.world.entity.animal.duck.Duck", "barnyardromance$holdEggTimer"),
            new CompatMixin("naturalist", "com.crispytwig.naturalist.world.level.block.OstrichEggBlock", "barnyardromance$hatched"),
            new CompatMixin("naturalist", "com.crispytwig.naturalist.world.entity.projectile.throwableitemprojectile.ThrownDuckEgg", "barnyardromance$hatch"),
            //? if <1.20.5 {
            /*new CompatMixin("naturalist", "com.crispytwig.naturalist.world.entity.animal.ostrich.Ostrich", "barnyardromance$scaleSeat"),
            *///?}
            new CompatMixin("untitledduckmod", "net.untitledduckmod.common.entity.WaterfowlEntity", "barnyardromance$holdEggTimer"),
            new CompatMixin("untitledduckmod", "net.untitledduckmod.common.entity.WaterfowlEggEntity", "barnyardromance$hatch"),
            new CompatMixin("friendsandfoes", "com.faboslav.friendsandfoes.common.entity.MoobloomEntity", "barnyardromance$sameCow"),
            new CompatMixin("autumnity", "com.teamabnormals.autumnity.common.entity.animal.Turkey", "barnyardromance$holdEggTimer"),
            new CompatMixin("autumnity", "com.teamabnormals.autumnity.common.entity.projectile.ThrownTurkeyEgg", "barnyardromance$hatch"),
            new CompatMixin("environmental", "com.teamabnormals.environmental.common.entity.animal.Duck", "barnyardromance$holdEggTimer"),
            new CompatMixin("environmental", "com.teamabnormals.environmental.common.entity.projectile.ThrownDuckEgg", "barnyardromance$hatch"),
            new CompatMixin("environmental", "com.teamabnormals.environmental.core.other.EnvironmentalEvents", "barnyardromance$ownLitter")
    );

    // Every loaded mod's compat mixins are applied: each changed class carries the mixin's handler.
    public static void compatMixinsApply(GameTestHelper helper) {
        for (CompatMixin mixin : COMPAT_MIXINS) {
            if (!HearthServices.PLATFORM.isModLoaded(mixin.mod())) {
                continue;
            }
            Class<?> target;
            try {
                target = Class.forName(mixin.target(), true, FarmModsGameTests.class.getClassLoader());
            } catch (ClassNotFoundException e) {
                throw GameTestCompat.failure(helper, mixin.mod() + " is loaded but has no " + mixin.target());
            }
            boolean applied = Arrays.stream(target.getDeclaredMethods()).map(Method::getName)
                    .anyMatch(name -> name.contains(mixin.handler()));
            helper.assertTrue(applied, mixin.target() + " has no " + mixin.handler() + ": its compat mixin wasn't applied");
        }
        helper.succeed();
    }
}
