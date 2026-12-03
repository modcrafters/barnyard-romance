package net.modcrafters.minecraft.barnyardromance.core;

import net.minecraft.world.item.ItemStack;
import net.modcrafters.minecraft.barnyardromance.core.config.MilkEntry;
import net.modcrafters.minecraft.barnyardromance.core.config.MilkResult;
import net.modcrafters.minecraft.barnyardromance.core.config.SpeciesDefaults;
import net.modcrafters.minecraft.hearthlib.data.AttachmentKey;
import net.modcrafters.minecraft.barnyardromance.core.event.AnimalEvent;
import net.modcrafters.minecraft.barnyardromance.core.registry.BarnyardRegistrations;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalSlice;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

// What a feature hands over while it registers. Registration closes once every feature has registered; a call after
// that throws.
public interface FeatureRegistrar {
    // The interface other features call this one through, and its implementation. One provider per interface.
    <T> void provide(Class<T> api, T implementation);

    // The feature's own fields in the animal record, saved and synced with it. Each slice has its own name and fields.
    void slice(AnimalSlice<?> slice);

    // Data the feature keeps on an animal, saved and synced to clients. Each id is used once.
    void attachment(AttachmentKey<?> key);

    // A step run on every animal in the phase, at the place AnimalTicks gives its name; each name is registered once.
    void hook(AnimalPhase phase, String name, AnimalHook hook);

    // Runs when the event is posted, after the listeners of features registered earlier.
    <E extends AnimalEvent> void listen(Class<E> event, Consumer<? super E> listener);

    // The feature's blocks, items, components and the like, put into Minecraft's registries at start-up. A content
    // supplier may class-init the feature's block and item holders, so content is only ever walked from registration.
    void content(Consumer<BarnyardRegistrations.Sink> content);

    // Stacks the creative tab shows under a name its order list uses (see BarnyardTab); the name must be in TabEntries.
    void tabEntry(String name, Supplier<List<ItemStack>> stacks);

    // Species the mod tracks by default, on top of the vanilla farm, working and pet animals.
    void trackedByDefault(String... speciesIds);

    // What the species' built-in milk entries become for one animal, when an entry's item id can't say. Once per species;
    // never used for a milk list from the config.
    void milkResult(String speciesId, MilkResult result);

    // What other mods' species get without a config entry (see SpeciesDefaults). Once per species.
    void species(SpeciesDefaults... defaults);

    // Milk entries another species gets on top of its own built-in ones, after them, in the order they're registered:
    // a mod's bucket that also milks vanilla's cows, say.
    void extraMilk(String speciesId, MilkEntry... entries);
}
