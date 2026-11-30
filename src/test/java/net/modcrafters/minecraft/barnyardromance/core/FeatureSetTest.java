package net.modcrafters.minecraft.barnyardromance.core;

import net.modcrafters.minecraft.barnyardromance.core.registry.TabEntries;
import com.mojang.serialization.Codec;
import net.minecraft.network.codec.ByteBufCodecs;
import net.modcrafters.minecraft.hearthlib.data.AttachmentKey;
import net.modcrafters.minecraft.barnyardromance.core.event.AnimalEvent;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalSlice;
import net.modcrafters.minecraft.barnyardromance.core.config.MilkEntry;
import net.modcrafters.minecraft.barnyardromance.core.config.SpeciesDefaults;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FeatureSetTest {
    interface GreetingApi {
        String greet();
    }

    record Ping(String note) implements AnimalEvent {
    }

    @Test
    void providedApiIsFound() {
        GreetingApi hello = () -> "hello";
        FeatureSet features = setOf(List.of(feature("greeter", registrar -> registrar.provide(GreetingApi.class, hello))));

        assertSame(hello, features.api(GreetingApi.class));
    }

    @Test
    void missingApiThrowsNamingTheInterface() {
        FeatureSet features = setOf(List.of(feature("quiet", registrar -> {
        })));

        IllegalStateException thrown = assertThrows(IllegalStateException.class, () -> features.api(GreetingApi.class));
        assertTrue(thrown.getMessage().contains(GreetingApi.class.getName()), thrown.getMessage());
    }

    @Test
    void secondProviderOfAnApiIsRejected() {
        List<Feature> features = List.of(
                feature("first", registrar -> registrar.provide(GreetingApi.class, () -> "hello")),
                feature("second", registrar -> registrar.provide(GreetingApi.class, () -> "hi")));

        IllegalStateException thrown = assertThrows(IllegalStateException.class, () -> setOf(features));
        assertTrue(thrown.getMessage().contains(GreetingApi.class.getName()), thrown.getMessage());
    }

    @Test
    void registeringAfterCloseThrows() {
        AtomicReference<FeatureRegistrar> kept = new AtomicReference<>();
        setOf(List.of(feature("late", kept::set)));

        IllegalStateException thrown = assertThrows(IllegalStateException.class,
                () -> kept.get().provide(GreetingApi.class, () -> "too late"));
        assertEquals("Feature registration is closed", thrown.getMessage());
        assertThrows(IllegalStateException.class, () -> kept.get().listen(Ping.class, ping -> {
        }));
        assertThrows(IllegalStateException.class, () -> kept.get().attachment(key("late")));
        assertThrows(IllegalStateException.class, () -> kept.get().content(sink -> {
        }));
        assertThrows(IllegalStateException.class, () -> kept.get().tabEntry("late", List::of));
        assertThrows(IllegalStateException.class, () -> kept.get().trackedByDefault("a:b"));
        assertThrows(IllegalStateException.class, () -> kept.get().slice(slice("late", "late")));
        assertThrows(IllegalStateException.class, () -> kept.get().hook(AnimalPhase.JOINED, "milk.joined", (animal, level) -> {
        }));
    }

    @Test
    void listenersRunInRegistrationOrder() {
        List<String> heard = new ArrayList<>();
        FeatureSet features = setOf(List.of(
                feature("first", registrar -> registrar.listen(Ping.class, ping -> heard.add("first " + ping.note()))),
                feature("second", registrar -> {
                    registrar.listen(Ping.class, ping -> heard.add("second " + ping.note()));
                    registrar.listen(Ping.class, ping -> heard.add("third " + ping.note()));
                })));

        Ping ping = new Ping("moo");
        features.listeners(Ping.class).forEach(listener -> listener.accept(ping));

        assertEquals(List.of("first moo", "second moo", "third moo"), heard);
    }

    @Test
    void twoAttachmentsWithTheSameIdAreRejected() {
        List<Feature> features = List.of(
                feature("first", registrar -> registrar.attachment(key("laying"))),
                feature("second", registrar -> registrar.attachment(key("laying"))));

        IllegalStateException thrown = assertThrows(IllegalStateException.class, () -> setOf(features));
        assertTrue(thrown.getMessage().contains("laying"), thrown.getMessage());
    }

    @Test
    void trackedByDefaultCollectsFeatureIds() {
        FeatureSet features = setOf(List.of(feature("mod", registrar -> registrar.trackedByDefault("a:b"))));

        assertTrue(features.trackedByDefault("a:b"));
        assertFalse(features.trackedByDefault("a:c"));
    }

    @Test
    void slicesAreKeptInRegistrationOrder() {
        AnimalSlice<Integer> care = slice("care", "familiarity");
        AnimalSlice<Integer> lactation = slice("lactation", "lactation");
        FeatureSet features = setOf(List.of(
                feature("familiarity", registrar -> registrar.slice(care)),
                feature("milk", registrar -> registrar.slice(lactation))));

        assertEquals(List.of(care, lactation), features.slices());
    }

    @Test
    void twoSlicesWithTheSameNameAreRejected() {
        List<Feature> features = List.of(
                feature("first", registrar -> registrar.slice(slice("care", "familiarity"))),
                feature("second", registrar -> registrar.slice(slice("care", "lastFedTick"))));

        IllegalStateException thrown = assertThrows(IllegalStateException.class, () -> setOf(features));
        assertTrue(thrown.getMessage().contains("care"), thrown.getMessage());
    }

    // Two slices saving the same field would quietly overwrite each other in every save.
    @Test
    void twoSlicesWithTheSameFieldAreRejected() {
        List<Feature> features = List.of(
                feature("first", registrar -> registrar.slice(slice("care", "hunger"))),
                feature("second", registrar -> registrar.slice(slice("appetite", "hunger"))));

        IllegalStateException thrown = assertThrows(IllegalStateException.class, () -> setOf(features));
        assertTrue(thrown.getMessage().contains("hunger"), thrown.getMessage());
    }

    @Test
    void aSliceWithACoreFieldIsRejected() {
        List<Feature> features = List.of(feature("first", registrar -> registrar.slice(slice("care", "scale"))));

        IllegalStateException thrown = assertThrows(IllegalStateException.class, () -> setOf(features));
        assertTrue(thrown.getMessage().contains("scale"), thrown.getMessage());
    }

    // A misspelt name would sit in the set and never show in the tab.
    @Test
    void aTabEntryTheTabDoesntShowIsRejected() {
        List<Feature> features = List.of(feature("herd", registrar -> registrar.tabEntry("herd_stiks", List::of)));

        IllegalStateException thrown = assertThrows(IllegalStateException.class, () -> setOf(features));
        assertEquals("Tab entry herd_stiks has no place in BarnyardTab", thrown.getMessage());
    }

    @Test
    void aTabEntryNobodyRegistersIsReported() {
        IllegalStateException thrown = assertThrows(IllegalStateException.class, () -> TabEntries.checkRegistered(Set.of()));
        assertEquals("Nobody registers tab entry herd_sticks", thrown.getMessage());
        TabEntries.checkRegistered(Set.copyOf(TabEntries.names()));
    }

    // Every set needs the tick hooks AnimalTicks places (see AnimalTicksTest); these tests are about everything else.
    @Test
    void aSpeciesGivenDefaultsTwiceIsRejectedNamingBothFeatures() {
        List<Feature> features = List.of(
                feature("first", registrar -> registrar.species(SpeciesDefaults.of("a:b"))),
                feature("second", registrar -> registrar.species(SpeciesDefaults.of("a:b").fighter())));

        IllegalStateException thrown = assertThrows(IllegalStateException.class, () -> setOf(features));
        assertTrue(thrown.getMessage().contains("a:b") && thrown.getMessage().contains("first")
                && thrown.getMessage().contains("second"), thrown.getMessage());
    }

    @Test
    void speciesDefaultsAreFoundByTheirId() {
        SpeciesDefaults duck = SpeciesDefaults.of("a:duck").fighter();
        FeatureSet features = setOf(List.of(feature("ducks", registrar -> registrar.species(duck))));

        assertEquals(Optional.of(duck), features.speciesDefaults("a:duck"));
        assertEquals(Optional.empty(), features.speciesDefaults("a:goose"));
    }

    @Test
    void extraMilkKeepsTheOrderItWasRegisteredIn() {
        MilkEntry first = new MilkEntry("a:bucket", "a:milk", null);
        MilkEntry second = new MilkEntry("b:bucket", "b:milk", null);
        FeatureSet features = setOf(List.of(
                feature("one", registrar -> registrar.extraMilk("minecraft:cow", first)),
                feature("two", registrar -> registrar.extraMilk("minecraft:cow", second))));

        assertEquals(List.of(first, second), features.extraMilk("minecraft:cow"));
        assertEquals(List.of(), features.extraMilk("minecraft:pig"));
    }

    @Test
    void speciesAndExtraMilkAfterCloseThrow() {
        AtomicReference<FeatureRegistrar> kept = new AtomicReference<>();
        setOf(List.of(feature("late", kept::set)));

        assertThrows(IllegalStateException.class, () -> kept.get().species(SpeciesDefaults.of("a:b")));
        assertThrows(IllegalStateException.class, () -> kept.get().extraMilk("a:b", new MilkEntry("a:bucket", "a:milk", null)));
    }

    private static FeatureSet setOf(List<Feature> features) {
        return FeatureSet.of(QuietTickHooks.with(features));
    }

    private static AnimalSlice<Integer> slice(String name, String field) {
        return new AnimalSlice<>(name, 0, Codec.INT.optionalFieldOf(field, 0), ByteBufCodecs.VAR_INT);
    }

    private static AttachmentKey<Integer> key(String id) {
        return new AttachmentKey<>(id, Codec.INT, ByteBufCodecs.VAR_INT, () -> 0);
    }

    private static Feature feature(String name, Consumer<FeatureRegistrar> register) {
        return new Feature() {
            @Override
            public String name() {
                return name;
            }

            @Override
            public void register(FeatureRegistrar registrar) {
                register.accept(registrar);
            }
        };
    }
}
