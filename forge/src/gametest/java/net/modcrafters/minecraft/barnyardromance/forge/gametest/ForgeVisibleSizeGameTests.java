package net.modcrafters.minecraft.barnyardromance.forge.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.modcrafters.minecraft.barnyardromance.api.Sex;
import net.modcrafters.minecraft.barnyardromance.core.AnimalTicks;
import net.modcrafters.minecraft.barnyardromance.core.Constants;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.animal.BodyScale;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.core.platform.Services;
import net.modcrafters.minecraft.barnyardromance.forge.data.AnimalDataSync;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

// 1.20.1 has no scale attribute, so the server keeps the size an animal's body takes in its own data (BodyScale), saved
// and sent to clients as the attribute is on newer versions. The server config's visibleSize switch sets it to 1.0.
@GameTestHolder(Constants.MOD_ID)
public final class ForgeVisibleSizeGameTests {
    private static final String PEN = Constants.MOD_ID + ":gametest/pen";
    private static final Vec3 MIDDLE = new Vec3(4.5, 2.0, 4.5);
    private static final double EPSILON = 1.0e-6;

    private static final Map<String, Consumer<GameTestHelper>> TESTS = new LinkedHashMap<>();

    static {
        TESTS.put("applied_size_is_stored_when_an_adult_joins", ForgeVisibleSizeGameTests::appliedSizeIsStoredWhenAnAdultJoins);
        TESTS.put("a_calf_is_stored_at_one", ForgeVisibleSizeGameTests::aCalfIsStoredAtOne);
        TESTS.put("with_visible_size_off_an_animal_goes_back_to_vanilla", ForgeVisibleSizeGameTests::withVisibleSizeOffAnAnimalGoesBackToVanilla);
        TESTS.put("applied_size_survives_save_and_load", ForgeVisibleSizeGameTests::appliedSizeSurvivesSaveAndLoad);
        TESTS.put("applied_size_syncs_to_tracking_player", ForgeVisibleSizeGameTests::appliedSizeSyncsToTrackingPlayer);
        TESTS.put("a_cow_loaded_from_a_save_takes_its_size_when_it_joins", ForgeVisibleSizeGameTests::aCowLoadedFromASaveTakesItsSizeWhenItJoins);
        TESTS.put("applying_synced_size_refreshes_the_hitbox", ForgeVisibleSizeGameTests::applyingSyncedSizeRefreshesTheHitbox);
        TESTS.put("with_visible_size_off_the_hitbox_is_vanilla", ForgeVisibleSizeGameTests::withVisibleSizeOffTheHitboxIsVanilla);
        TESTS.put("a_turtle_when_tracked_gets_its_size", ForgeVisibleSizeGameTests::aTurtleWhenTrackedGetsItsSize);
        TESTS.put("a_sized_cow_on_a_block_centre_sets_off", ForgeVisibleSizeGameTests::aSizedCowOnABlockCentreSetsOff);
    }

    private ForgeVisibleSizeGameTests() {
    }

    // One batch per test, as the other loaders' game tests run.
    @GameTestGenerator
    public static Collection<TestFunction> generated() {
        return TESTS.entrySet().stream()
                .map(test -> new TestFunction(test.getKey(), Constants.MOD_ID + "." + test.getKey(), PEN, 100, 0L, true, test.getValue()))
                .toList();
    }

    private static void appliedSizeIsStoredWhenAnAdultJoins(GameTestHelper helper) {
        Cow cow = sized(helper, 1.2);

        assertApplied(helper, cow, 1.2);
        helper.succeed();
    }

    // As on 1.21.1, a baby's body is vanilla's baby size until it grows up.
    private static void aCalfIsStoredAtOne(GameTestHelper helper) {
        Cow calf = helper.spawn(EntityType.COW, new BlockPos(3, 1, 4));
        calf.setAge(-24000);
        Services.DATA.set(calf, AnimalTraits.of(Sex.MALE, 1.2));
        AnimalTicks.joined(calf);

        assertApplied(helper, calf, 1.0);
        helper.succeed();
    }

    // A world whose animals were sized before the switch went off: each goes back to vanilla as it joins, and keeps its
    // rolled size for everything else.
    private static void withVisibleSizeOffAnAnimalGoesBackToVanilla(GameTestHelper helper) {
        Cow cow = sized(helper, 1.2);
        BarnyardConfig config = BarnyardConfig.current();
        try {
            BarnyardConfig.set(BarnyardConfig.parse("{\"visibleSize\": false}"));
            AnimalTicks.joined(cow);
        } finally {
            BarnyardConfig.set(config);
        }

        assertApplied(helper, cow, 1.0);
        double rolled = Services.DATA.get(cow).orElseThrow().scale();
        helper.assertTrue(Math.abs(rolled - 1.2) < EPSILON, "the cow's rolled size is " + rolled + ", not 1.2");
        helper.succeed();
    }

    private static void appliedSizeSurvivesSaveAndLoad(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Animal cow = EntityType.COW.create(level);
        BodyScale.set(cow, 1.2);

        CompoundTag tag = cow.saveWithoutId(new CompoundTag());
        Animal loaded = EntityType.COW.create(level);
        loaded.load(tag);

        assertApplied(helper, loaded, 1.2);
        helper.succeed();
    }

    // The client never works sizes out from its own config: it gets the server's, as a synced value.
    private static void appliedSizeSyncsToTrackingPlayer(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 middle = helper.absoluteVec(MIDDLE);
        ServerPlayer player = ForgeDataGameTests.mockPlayer(level);
        player.moveTo(middle.x, middle.y, middle.z);
        level.getChunkSource().move(player);
        List<Packet<?>> sent = SentPackets.capture(player);
        Animal cow = EntityType.COW.create(level);
        try {
            cow.moveTo(middle.x, middle.y, middle.z);
            level.addFreshEntity(cow);
            sent.clear();

            BodyScale.set(cow, 1.2);

            Optional<Object> synced = ForgeDataGameTests.payloadsFor(sent, cow).stream()
                    .flatMap(payload -> payload.entries().stream())
                    .filter(entry -> entry.key() == BodyScale.APPLIED)
                    .findFirst()
                    .flatMap(entry -> entry.value().map(Object.class::cast));
            helper.assertTrue(synced.equals(Optional.of(1.2)), "setting the size sent " + synced + ", not 1.2");
            helper.succeed();
        } finally {
            SentPackets.stop(player);
            cow.discard();
            level.getServer().getPlayerList().remove(player);
        }
    }

    // Loading puts the stored size back but doesn't work the hitbox out again; joining does.
    private static void aCowLoadedFromASaveTakesItsSizeWhenItJoins(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        CompoundTag tag = sized(helper, 1.2).saveWithoutId(new CompoundTag());
        Animal loaded = EntityType.COW.create(level);
        loaded.load(tag);

        AnimalTicks.joined(loaded);

        assertWidth(helper, loaded, EntityType.COW.getDimensions().width * 1.2f);
        helper.succeed();
    }

    // What the client does with the server's size: the same hitbox as the server's, or a ridden animal is snapped back.
    private static void applyingSyncedSizeRefreshesTheHitbox(GameTestHelper helper) {
        Animal copy = EntityType.COW.create(helper.getLevel());
        AnimalDataSync.apply(new AnimalDataSync.Payload(copy.getId(),
                List.of(new AnimalDataSync.Entry<>(BodyScale.APPLIED, Optional.of(1.2)))), copy);

        assertWidth(helper, copy, EntityType.COW.getDimensions().width * 1.2f);
        helper.succeed();
    }

    private static void withVisibleSizeOffTheHitboxIsVanilla(GameTestHelper helper) {
        BarnyardConfig config = BarnyardConfig.current();
        Cow cow;
        try {
            BarnyardConfig.set(BarnyardConfig.parse("{\"visibleSize\": false}"));
            cow = sized(helper, 1.2);
        } finally {
            BarnyardConfig.set(config);
        }

        assertWidth(helper, cow, EntityType.COW.getDimensions().width);
        helper.succeed();
    }

    // A turtle has its own getScale(), so the size goes on after every override, in Forge's size event.
    private static void aTurtleWhenTrackedGetsItsSize(GameTestHelper helper) {
        BarnyardConfig config = BarnyardConfig.current();
        Animal turtle = helper.spawn(EntityType.TURTLE, new BlockPos(3, 1, 4));
        try {
            BarnyardConfig.set(BarnyardConfig.parse("{\"species\": {\"minecraft:turtle\": {\"enabled\": true}}}"));
            Services.DATA.set(turtle, AnimalTraits.of(Sex.MALE, 1.2));
            AnimalTicks.joined(turtle);
        } finally {
            BarnyardConfig.set(config);
        }

        assertWidth(helper, turtle, EntityType.TURTLE.getDimensions().width * 1.2f);
        helper.succeed();
    }

    // Forge 1.20.1's path following (its MC-94054 fix) steps a mob on from a node when it's within half its width of
    // the node's centre, worked out as (width + 1) / 2 in floats. For a mob on a block's centre the two are equal, and
    // for most widths float rounding put it a hair over, so a sized animal spawned or teleported to a centre never left
    // its first node. This size (a width of 0.9489154) was one that stuck.
    private static void aSizedCowOnABlockCentreSetsOff(GameTestHelper helper) {
        Cow cow = sized(helper, 1.0543505533551587);
        Vec3[] start = {null};
        helper.runAfterDelay(10, () -> {
            cow.teleportTo(Math.floor(cow.getX()) + 0.5, cow.getY(), Math.floor(cow.getZ()) + 0.5);
            start[0] = cow.position();
            cow.getNavigation().moveTo(cow.getX() + 3.0, cow.getY(), cow.getZ(), 1.0);
        });
        helper.runAfterDelay(70, () -> {
            double moved = cow.position().distanceTo(start[0]);
            helper.assertTrue(moved >= 1.0, "the cow only moved " + moved + " from " + start[0] + " (width " + cow.getBbWidth() + ")");
            helper.succeed();
        });
    }

    static Cow sized(GameTestHelper helper, double scale) {
        // On the pen's floor, which is a block up.
        Cow cow = helper.spawn(EntityType.COW, new BlockPos(3, 2, 4));
        Services.DATA.set(cow, AnimalTraits.of(Sex.MALE, scale));
        AnimalTicks.joined(cow);
        return cow;
    }

    private static void assertWidth(GameTestHelper helper, Animal animal, float expected) {
        helper.assertTrue(Math.abs(animal.getBbWidth() - expected) < 1.0e-4, "the width is " + animal.getBbWidth() + ", not " + expected);
    }

    private static void assertApplied(GameTestHelper helper, Animal animal, double expected) {
        double applied = BodyScale.get(animal);
        helper.assertTrue(Math.abs(applied - expected) < EPSILON, "the applied size is " + applied + ", not " + expected);
    }
}
