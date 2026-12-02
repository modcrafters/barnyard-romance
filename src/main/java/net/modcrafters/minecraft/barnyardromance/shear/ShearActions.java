package net.modcrafters.minecraft.barnyardromance.shear;

import net.modcrafters.minecraft.barnyardromance.seasons.api.SeasonsApi;
import net.modcrafters.minecraft.barnyardromance.familiarity.api.Refusable;
import net.modcrafters.minecraft.hearthlib.util.ServerScoped;
import net.modcrafters.minecraft.barnyardromance.core.event.AnimalEvent;
import net.modcrafters.minecraft.barnyardromance.core.event.Events;
import net.modcrafters.minecraft.barnyardromance.core.FeaturesRepository;
import net.modcrafters.minecraft.barnyardromance.familiarity.api.FamiliarityApi;
import net.modcrafters.minecraft.hearthlib.util.GameDay;
import net.modcrafters.minecraft.barnyardromance.core.compat.VersionCompat;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.core.platform.Services;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalSex;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.animal.Conversions;
import net.modcrafters.minecraft.barnyardromance.core.animal.Tracked;
import net.modcrafters.minecraft.hearthlib.text.Text;
import net.modcrafters.minecraft.hearthlib.text.TextComponents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Shearable;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShearsItem;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

// Once-a-day shearing for sheep and any other tracked animal that can be sheared (see ShearRule): shears by hand and from dispensers both ask here.
public final class ShearActions {
    public static final Text ENOUGH = Text.of("message.barnyard_romance.shear.enough");
    public static final Text REFUSED = Text.of("message.barnyard_romance.refused.shear");
    public static final Text REFUSED_TODAY = Text.of("message.barnyard_romance.refused.today");

    private ShearActions() {
    }

    public static boolean shearedToday(Animal animal) {
        return tracked(animal).map(traits -> ShearRule.shearedToday(traits, animal.level().getOverworldClockTime())).orElse(false);
    }

    public static boolean refusedToday(Animal animal) {
        return tracked(animal).map(traits -> FeaturesRepository.get(FamiliarityApi.class).refusedOn(traits, Refusable.SHEARING, GameDay.of(animal.level().getOverworldClockTime()))).orElse(false);
    }

    // Sheared or refused today: no more shearing until midnight. Rolls nothing.
    public static boolean blocked(Animal animal) {
        return shearedToday(animal) || refusedToday(animal);
    }

    // Whether an animal's unfamiliarity keeps shears off it. A species switched off for shearing is left to vanilla.
    public static boolean denied(Animal animal) {
        return BarnyardConfig.current().shearingFor(AnimalSex.speciesId(animal))
                && FeaturesRepository.get(FamiliarityApi.class).deniesProducts(animal);
    }

    // For dispensers: blocked, or a sheep with wool that rolls a refusal now.
    public static boolean withholds(Animal animal) {
        if (blocked(animal)) {
            return true;
        }
        if (tracksShearing(animal) && readyForShearing(animal) && rollsRefusal(animal)) {
            refuseShearing(animal, null);
            return true;
        }
        return false;
    }

    // Shears on a sheep already sheared today, or one that won't be sheared: refused, and the player is told why. The
    // hand roll happens here only; NeoForge's shears check blocked afterwards, so one click never rolls twice.
    public static @Nullable InteractionResult refuses(Animal animal, Player player, ItemStack stack) {
        if (!(stack.getItem() instanceof ShearsItem) || animal.isBaby()) {
            return null;
        }
        if (shearedToday(animal) || refusedToday(animal)) {
            if (!animal.level().isClientSide()) {
                VersionCompat.sendOverlay(player, TextComponents.of(shearedToday(animal) ? ENOUGH : REFUSED_TODAY));
            }
            return InteractionResult.FAIL;
        }
        if (!animal.level().isClientSide() && tracksShearing(animal) && readyForShearing(animal) && rollsRefusal(animal)) {
            refuseShearing(animal, player);
            return InteractionResult.FAIL;
        }
        if (!animal.level().isClientSide()) {
            long tick = animal.level().getGameTime();
            // Only this tick's shearers are ever read, so older ones (shears used on a sheep that wasn't shorn) go.
            SHEARERS.values().removeIf(shearer -> shearer.tick() != tick);
            SHEARERS.put(animal.getUUID(), new Shearer(player.getUUID(), tick));
        }
        return null;
    }

    // Who the shearing that follows on this tick belongs to. Shears let through here shear the sheep a moment later on
    // the same tick; a dispenser's shearing finds no shearer, or only one from an earlier tick.
    private record Shearer(UUID player, long tick) {
    }

    private static final Map<UUID, Shearer> SHEARERS = ServerScoped.track(new HashMap<>());

    // A refused shearing keeps the wool and costs no familiarity, but the sheep can't be sheared again until midnight.
    public static void refuseShearing(Animal animal, @Nullable Player player) {
        long today = GameDay.of(animal.level().getOverworldClockTime());
        FamiliarityApi familiarityApi = FeaturesRepository.get(FamiliarityApi.class);
        tracked(animal).ifPresent(traits -> Services.DATA.set(animal, familiarityApi.withRefusedOn(traits, Refusable.SHEARING, today)));
        if (player != null) {
            VersionCompat.sendOverlay(player, TextComponents.of(REFUSED));
        }
        familiarityApi.showRefusal(animal);
    }

    private static boolean rollsRefusal(Animal animal) {
        FamiliarityApi familiarityApi = FeaturesRepository.get(FamiliarityApi.class);
        return familiarityApi.settle(animal)
                .map(traits -> familiarityApi.refuses(traits, animal.getRandom().nextDouble()))
                .orElse(false);
    }

    // Counts the shearing for the once-a-day rule, and takes its familiarity cost.
    public static void recordShearing(Animal animal) {
        if (tracksShearing(animal)) {
            record(animal, animal.getUUID());
        }
    }

    // After a shearing that may have turned the animal into another (a mooshroom into a cow): counts it on whichever
    // animal is there now. Nothing is counted for a conversion that carried no record.
    public static void recordAfterShear(Animal animal) {
        if (!tracksShearing(animal)) {
            return;
        }
        if (animal.isRemoved()) {
            Conversions.successor(animal).ifPresent(successor -> record(successor, animal.getUUID()));
        } else {
            recordShearing(animal);
        }
    }

    // The end of a player's right click on a tracked animal that isn't a sheep (those count themselves in
    // SheepShearMixin). wasReady is whether it could be sheared before the click: counts it when it could and the
    // click used that up, or the animal turned into another.
    public static void recordAfterInteract(Animal animal, boolean wasReady, InteractionResult result) {
        if (!wasReady || !result.consumesAction() || animal.level().isClientSide()) {
            return;
        }
        if (animal.isRemoved() || !readyForShearing(animal)) {
            recordAfterShear(animal);
        }
    }

    private static void record(Animal animal, UUID shearerKey) {
        Shearer shearer = SHEARERS.remove(shearerKey);
        UUID player = shearer != null && shearer.tick() == animal.level().getGameTime() ? shearer.player() : null;
        Tracked.traits(animal).ifPresent(traits -> {
            Services.DATA.set(animal, traits.with(ShearSlices.LAST_SHEARED, animal.level().getOverworldClockTime()));
            // Shorn in the cold in winter, it's Chilled.
            FeaturesRepository.get(SeasonsApi.class).afterShearing(animal);
            FamiliarityApi familiarityApi = FeaturesRepository.get(FamiliarityApi.class);
            familiarityApi.spendFamiliarity(animal, BarnyardConfig.current().tuning().familiarityShearingCost());
            if (familiarityApi.isFamiliar(traits)) {
                Events.post(new AnimalEvent.Sheared(animal, player));
            }
        });
    }

    public static boolean readyForShearing(Animal animal) {
        return animal instanceof Shearable shearable && shearable.readyForShearing();
    }

    // Shearable, tracked, and its species not switched off for shearing.
    public static boolean tracksShearing(Animal animal) {
        return animal instanceof Shearable
                && BarnyardConfig.current().shearingFor(AnimalSex.speciesId(animal))
                && Tracked.traits(animal).isPresent();
    }

    private static Optional<AnimalTraits> tracked(Animal animal) {
        return tracksShearing(animal) ? Tracked.traits(animal) : Optional.empty();
    }
}
