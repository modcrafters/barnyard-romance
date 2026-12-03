package net.modcrafters.minecraft.barnyardromance.herd;

import net.modcrafters.minecraft.hearthlib.platform.HearthServices;
import net.modcrafters.minecraft.barnyardromance.core.FeaturesRepository;
import net.modcrafters.minecraft.hearthlib.data.ItemData;
import net.modcrafters.minecraft.barnyardromance.rivalry.api.RivalryApi;
import net.modcrafters.minecraft.barnyardromance.core.Constants;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.familiarity.api.FamiliarityApi;
import net.modcrafters.minecraft.barnyardromance.core.platform.Services;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalSex;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.animal.Tracked;
import net.modcrafters.minecraft.barnyardromance.core.animal.Conversions;
import net.modcrafters.minecraft.barnyardromance.core.animal.Lineage;
import net.modcrafters.minecraft.barnyardromance.eggs.api.EggsApi;
import net.modcrafters.minecraft.barnyardromance.food.api.FoodApi;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

// The server side of herd books: registering, births, deaths, and keeping the records fresh.
public final class HerdBooks {
    // Loaded animals in a book are re-recorded once a minute, so a save never holds old values for long.
    public static final int REFRESH_TICKS = 1200;

    public enum RegisterResult {
        ADDED,
        ALREADY,
        NOT_FAMILIAR,
        NOT_TRACKED
    }

    private HerdBooks() {
    }

    public static RegisterResult register(ItemStack book, Animal animal) {
        if (!(animal.level() instanceof ServerLevel level)) {
            return RegisterResult.NOT_TRACKED;
        }
        // Membership comes first, so a member gone grumpy or decayed still opens its page.
        UUID existing = ItemData.get(book, HerdComponents.HERD_BOOK);
        if (existing != null && HerdBookData.get(level.getServer()).ledger().isMember(existing, animal.getUUID())) {
            return RegisterResult.ALREADY;
        }
        Optional<AnimalTraits> traits = Tracked.traits(animal);
        if (traits.isEmpty()) {
            return RegisterResult.NOT_TRACKED;
        }
        if (!FeaturesRepository.get(FamiliarityApi.class).isFamiliar(traits.get())) {
            return RegisterResult.NOT_FAMILIAR;
        }
        HerdBookData data = HerdBookData.get(level.getServer());
        UUID id = ItemData.get(book, HerdComponents.HERD_BOOK);
        if (id == null) {
            id = UUID.randomUUID();
            ItemData.set(book, HerdComponents.HERD_BOOK, id);
        }
        if (!data.ledger().register(id, node(animal, traits.get(), true))) {
            return RegisterResult.ALREADY;
        }
        HerdRecords.capture(animal, level.getGameTime()).ifPresent(record -> data.put(animal.getUUID(), record));
        data.setDirty();
        return RegisterResult.ADDED;
    }

    // focus is the animal whose page the book should open at: the one just added, or a member used again.
    public record Use(RegisterResult result, Optional<UUID> focus) {
    }

    public static Use use(ItemStack book, Animal animal) {
        RegisterResult result = register(book, animal);
        boolean focused = result == RegisterResult.ADDED || result == RegisterResult.ALREADY;
        return new Use(result, focused ? Optional.of(animal.getUUID()) : Optional.empty());
    }

    public static void born(Animal mother, List<Animal> young) {
        if (mother.level() instanceof ServerLevel level) {
            born(level, mother.getUUID(), young);
        }
    }

    // By the mother's id, for chicks hatching while she's away or after she has died.
    public static void born(ServerLevel level, UUID mother, List<Animal> young) {
        if (young.isEmpty()) {
            return;
        }
        HerdBookData data = HerdBookData.get(level.getServer());
        if (data.ledger().node(mother) == null) {
            return;
        }
        List<HerdLedger.Node> nodes = new ArrayList<>();
        for (Animal child : young) {
            Services.DATA.get(child).ifPresent(traits -> nodes.add(node(child, traits, FeaturesRepository.get(FamiliarityApi.class).isFamiliar(traits))));
        }
        if (data.ledger().born(mother, nodes).isEmpty()) {
            return;
        }
        long now = level.getGameTime();
        for (Animal child : young) {
            HerdRecords.capture(child, now).ifPresent(record -> data.put(child.getUUID(), record));
        }
        Animal loaded = find(level.getServer(), mother);
        if (loaded != null) {
            refresh(data, loaded, now);
        }
        data.setDirty();
    }

    // The animal's record moves to the animal it was turned into, and is re-recorded as that animal.
    public static void converted(Animal from, Animal to) {
        if (!(to.level() instanceof ServerLevel level)) {
            return;
        }
        HerdBookData data = HerdBookData.get(level.getServer());
        if (data.ledger().node(from.getUUID()) == null) {
            return;
        }
        data.rename(from.getUUID(), to.getUUID());
        refresh(data, to, level.getGameTime());
    }

    // Killed and discarded animals (deaths) are dead to the book; an animal that was converted is its successor now,
    // and any other way of leaving just refreshes the record. A chunk unload arrives before the entity has
    // a removal reason, so a missing reason is an unload.
    public static void leftLevel(Animal animal, Entity.@Nullable RemovalReason reason) {
        if (!(animal.level() instanceof ServerLevel level) || Conversions.converted(animal.getUUID())) {
            return;
        }
        HerdBookData data = HerdBookData.get(level.getServer());
        if (data.ledger().node(animal.getUUID()) == null) {
            return;
        }
        long now = level.getGameTime();
        refresh(data, animal, now);
        // A hen going into a nesting box leaves the world for a while but hasn't died.
        if (reason != null && reason.shouldDestroy() && !FeaturesRepository.get(EggsApi.class).isInNest(animal.getUUID())) {
            HerdRecord record = data.record(animal.getUUID());
            if (record != null) {
                DeathCause cause = FeaturesRepository.get(RivalryApi.class).killedByRival(animal) ? DeathCause.RIVAL : DeathCause.NONE;
                data.put(animal.getUUID(), record.died(now, level.getOverworldClockTime(), cause));
            }
            data.ledger().died(animal.getUUID());
            data.forgetOrphans();
        }
        data.setDirty();
    }

    // Each loaded member is refreshed once a minute on its own tick, so a big herd's refresh (a laying hen's rooster
    // and nesting box searches most of all) is spread over the minute instead of landing in one tick.
    public static void tick(MinecraftServer server, int tickCount) {
        int now = Math.floorMod(tickCount, REFRESH_TICKS);
        HerdBookData data = HerdBookData.get(server);
        List<UUID> due = new ArrayList<>();
        for (HerdLedger.Node node : data.ledger().nodes().values()) {
            if (node.alive() && refreshSlot(node.id()) == now) {
                due.add(node.id());
            }
        }
        for (UUID id : due) {
            Animal animal = find(server, id);
            if (animal != null) {
                refresh(data, animal, animal.level().getGameTime());
            }
        }
    }

    public static int refreshSlot(UUID id) {
        return Math.floorMod(id.hashCode(), REFRESH_TICKS);
    }

    // Also run when the world saves, so a force-loaded animal's record is never a minute behind the save.
    public static void refreshLoaded(MinecraftServer server) {
        HerdBookData data = HerdBookData.get(server);
        for (HerdLedger.Node node : List.copyOf(data.ledger().nodes().values())) {
            if (!node.alive()) {
                continue;
            }
            Animal animal = find(server, node.id());
            if (animal != null) {
                refresh(data, animal, animal.level().getGameTime());
            }
        }
    }

    // Sends the whole book to the player and opens it: loaded members are recorded first, so they show as they are now.
    public static void show(ServerPlayer player, ItemStack book) {
        show(player, book, true);
    }

    // open is false for a reply, which only refreshes a book the player still has open.
    public static void show(ServerPlayer player, ItemStack book, boolean open) {
        show(player, book, open, Optional.empty());
    }

    // focus, when present, turns the open book to that animal's page.
    public static void show(ServerPlayer player, ItemStack book, boolean open, Optional<UUID> focus) {
        UUID id = ItemData.get(book, HerdComponents.HERD_BOOK);
        MinecraftServer server = player.level().getServer();
        List<HerdEntry> entries = id == null ? List.of() : entries(server, id, player.level().getGameTime());
        HearthServices.NETWORK.sendToPlayer(player, new HerdBookPayloads.ShowBook(Optional.ofNullable(id), entries, open, focus, menus(server, entries)));
    }

    // What each living species in the book eats, for its "not fed" tooltips.
    public static Map<String, List<String>> menus(MinecraftServer server, List<HerdEntry> entries) {
        Map<String, List<String>> menus = new LinkedHashMap<>();
        for (HerdEntry entry : entries) {
            if (entry.alive() && !menus.containsKey(entry.species())) {
                menus.put(entry.species(), FeaturesRepository.get(FoodApi.class).menu(server.overworld(), entry.species()));
            }
        }
        return menus;
    }

    public static List<HerdEntry> entries(MinecraftServer server, UUID book, long now) {
        HerdBookData data = HerdBookData.get(server);
        long clock = server.overworld().getOverworldClockTime();
        List<HerdEntry> entries = new ArrayList<>();
        for (UUID member : List.copyOf(data.ledger().members(book))) {
            Animal animal = find(server, member);
            if (animal != null) {
                refresh(data, animal, now);
            }
            HerdRecord record = data.record(member);
            HerdLedger.Node node = data.ledger().node(member);
            if (record != null && node != null) {
                entries.add(HerdStatus.entry(record, node, now, clock, animal != null));
            }
        }
        return entries;
    }

    // Only a player holding this book can take an animal out of it.
    public static boolean removeRequested(Player player, HerdBookPayloads.RemoveFromBook request) {
        return removeRequested(player, request, held -> {
            if (player instanceof ServerPlayer serverPlayer) {
                show(serverPlayer, held, false);
            }
        });
    }

    // The player holding the book gets it back whether or not the removal worked, so their page is never stale.
    public static boolean removeRequested(Player player, HerdBookPayloads.RemoveFromBook request, Consumer<ItemStack> reply) {
        ItemStack held = heldBook(player, request.book());
        if (held == null || !(player.level() instanceof ServerLevel level)) {
            return false;
        }
        HerdBookData data = HerdBookData.get(level.getServer());
        boolean removed = data.ledger().remove(request.book(), request.animal());
        if (removed) {
            data.forgetOrphans();
            data.setDirty();
        }
        reply.accept(held);
        return removed;
    }

    private static @Nullable ItemStack heldBook(Player player, UUID book) {
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            if (book.equals(ItemData.get(stack, HerdComponents.HERD_BOOK))) {
                return stack;
            }
        }
        return null;
    }

    // Whether any herd book lists the animal.
    public static boolean listed(MinecraftServer server, UUID animal) {
        return HerdBookData.get(server).ledger().listed(animal);
    }

    public static @Nullable Animal find(MinecraftServer server, UUID id) {
        for (ServerLevel level : server.getAllLevels()) {
            if (level.getEntity(id) instanceof Animal animal && animal.isAlive()) {
                return animal;
            }
        }
        return null;
    }

    // A member whose species has been switched off or excluded keeps the record it had.
    static void refresh(HerdBookData data, Animal animal, long now) {
        if (!BarnyardConfig.current().speciesEnabled(AnimalSex.speciesId(animal))) {
            return;
        }
        try {
            HerdRecords.capture(animal, now).ifPresent(fresh -> {
                data.put(animal.getUUID(), HerdRecords.refreshed(data.record(animal.getUUID()), fresh));
                data.ledger().familiar(animal.getUUID(), FeaturesRepository.get(FamiliarityApi.class).isFamiliar(fresh.traits()));
            });
        } catch (RuntimeException exception) {
            Constants.LOG.warn("Failed to record {} for the herd book", AnimalSex.speciesId(animal), exception);
        }
    }

    private static HerdLedger.Node node(Animal animal, AnimalTraits traits, boolean familiar) {
        Lineage lineage = traits.lineage();
        return new HerdLedger.Node(animal.getUUID(), lineage.mother(), lineage.father(), true, familiar);
    }
}
