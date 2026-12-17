package net.modcrafters.minecraft.barnyardromance.herd;

import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.EnumHand;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.modcrafters.minecraft.barnyardromance.core.Constants;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.animal.Lineage;
import net.modcrafters.minecraft.barnyardromance.core.animal.Species;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.core.data.AnimalStore;
import net.modcrafters.minecraft.barnyardromance.core.data.Tracked;
import net.modcrafters.minecraft.barnyardromance.eggs.EggLaying;
import net.modcrafters.minecraft.barnyardromance.eggs.EggSlices;
import net.modcrafters.minecraft.barnyardromance.eggs.api.RoosterNear;
import net.modcrafters.minecraft.barnyardromance.familiarity.Familiarity;
import net.modcrafters.minecraft.barnyardromance.familiarity.FamiliarityCare;
import net.modcrafters.minecraft.barnyardromance.milk.MilkActions;
import net.modcrafters.minecraft.barnyardromance.network.Channel;
import net.modcrafters.minecraft.barnyardromance.network.ShowBookMessage;
import net.modcrafters.minecraft.barnyardromance.shear.ShearActions;
import net.modcrafters.minecraft.hearthlib.world.WorldClock;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static net.modcrafters.minecraft.barnyardromance.familiarity.FamiliaritySlices.CARE;

// The server side of herd books, as the newer versions' HerdBooks: registering, births, deaths, and keeping the
// records fresh.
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

    public static RegisterResult register(ItemStack book, EntityAnimal animal) {
        if (!(animal.world instanceof WorldServer)) {
            return RegisterResult.NOT_TRACKED;
        }
        HerdBookData data = HerdBookData.get(animal.world);
        // Membership comes first, so a member gone grumpy or decayed still opens its page.
        UUID existing = HerdBookItem.bookId(book);
        if (existing != null && data.ledger().isMember(existing, animal.getUniqueID())) {
            return RegisterResult.ALREADY;
        }
        Optional<AnimalTraits> traits = Tracked.traits(animal);
        if (!traits.isPresent()) {
            return RegisterResult.NOT_TRACKED;
        }
        if (!Familiarity.ready(traits.get().get(CARE).familiarity())) {
            return RegisterResult.NOT_FAMILIAR;
        }
        UUID id = existing;
        if (id == null) {
            id = UUID.randomUUID();
            HerdBookItem.setBookId(book, id);
        }
        if (!data.ledger().register(id, node(animal, traits.get(), true))) {
            return RegisterResult.ALREADY;
        }
        capture(animal, animal.world.getTotalWorldTime()).ifPresent(record -> data.put(animal.getUniqueID(), record));
        data.markDirty();
        return RegisterResult.ADDED;
    }

    // By the mother's id, for chicks hatching while she's away or after she has died.
    public static void born(World world, @Nullable UUID mother, List<? extends EntityAnimal> young) {
        if (mother == null || young.isEmpty() || !(world instanceof WorldServer)) {
            return;
        }
        try {
            HerdBookData data = HerdBookData.get(world);
            if (data.ledger().node(mother) == null) {
                return;
            }
            List<HerdLedger.Node> nodes = new ArrayList<>();
            for (EntityAnimal child : young) {
                AnimalStore.get(child).ifPresent(traits -> nodes.add(node(child, traits, Familiarity.ready(traits.get(CARE).familiarity()))));
            }
            if (data.ledger().born(mother, nodes).isEmpty()) {
                return;
            }
            long now = world.getTotalWorldTime();
            for (EntityAnimal child : young) {
                capture(child, now).ifPresent(record -> data.put(child.getUniqueID(), record));
            }
            EntityAnimal loaded = find(world.getMinecraftServer(), mother);
            if (loaded != null) {
                refresh(data, loaded, now);
            }
            data.markDirty();
        } catch (RuntimeException exception) {
            Constants.LOG.error("Failed to add young to the herd book", exception);
        }
    }

    // A death is recorded with its time. A dead animal stays in a book only while it's the parent of a living member
    // there; otherwise it leaves, record and all.
    public static void died(EntityAnimal animal, DeathCause cause) {
        if (!(animal.world instanceof WorldServer)) {
            return;
        }
        HerdBookData data = HerdBookData.get(animal.world);
        if (data.ledger().node(animal.getUniqueID()) == null) {
            return;
        }
        long now = animal.world.getTotalWorldTime();
        refresh(data, animal, now);
        HerdRecord record = data.record(animal.getUniqueID());
        if (record != null) {
            data.put(animal.getUniqueID(), record.died(now, WorldClock.overworld(animal.world), cause));
        }
        data.ledger().died(animal.getUniqueID());
        data.forgetOrphans();
        data.markDirty();
    }

    // Each loaded member is refreshed once a minute on its own tick, so a big herd's refresh is spread over the minute.
    public static void tick(MinecraftServer server, int tickCount) {
        int now = Math.floorMod(tickCount, REFRESH_TICKS);
        HerdBookData data = HerdBookData.get(server.getWorld(0));
        List<UUID> due = new ArrayList<>();
        for (HerdLedger.Node node : data.ledger().nodes().values()) {
            if (node.alive() && refreshSlot(node.id()) == now) {
                due.add(node.id());
            }
        }
        for (UUID id : due) {
            EntityAnimal animal = find(server, id);
            if (animal != null) {
                refresh(data, animal, animal.world.getTotalWorldTime());
            }
        }
    }

    public static int refreshSlot(UUID id) {
        return Math.floorMod(id.hashCode(), REFRESH_TICKS);
    }

    // Also run when the world saves, so a loaded animal's record is never a minute behind the save.
    public static void refreshLoaded(MinecraftServer server) {
        HerdBookData data = HerdBookData.get(server.getWorld(0));
        for (HerdLedger.Node node : new ArrayList<>(data.ledger().nodes().values())) {
            if (!node.alive()) {
                continue;
            }
            EntityAnimal animal = find(server, node.id());
            if (animal != null) {
                refresh(data, animal, animal.world.getTotalWorldTime());
            }
        }
    }

    // Sends the whole book to the player; open is false for a reply, which only refreshes a book they still have open,
    // and focus turns it to that animal's page.
    public static void show(EntityPlayerMP player, ItemStack book, boolean open, @Nullable UUID focus) {
        UUID id = HerdBookItem.bookId(book);
        List<HerdEntry> entries = id == null ? Collections.<HerdEntry>emptyList()
                : entries(player.mcServer, id, player.world.getTotalWorldTime());
        Channel.INSTANCE.sendTo(new ShowBookMessage(id, entries, open, focus), player);
    }

    public static List<HerdEntry> entries(MinecraftServer server, UUID book, long now) {
        WorldServer overworld = server.getWorld(0);
        HerdBookData data = HerdBookData.get(overworld);
        long clock = overworld.getWorldTime();
        List<HerdEntry> entries = new ArrayList<>();
        for (UUID member : new ArrayList<>(data.ledger().members(book))) {
            EntityAnimal animal = find(server, member);
            if (animal != null) {
                refresh(data, animal, now);
            }
            HerdRecord record = data.record(member);
            HerdLedger.Node node = data.ledger().node(member);
            if (record != null && node != null) {
                try {
                    entries.add(HerdStatus.entry(record, node, now, clock, animal != null));
                } catch (RuntimeException exception) {
                    Constants.LOG.warn("Failed to show {} in the herd book", record.species(), exception);
                }
            }
        }
        return entries;
    }

    // Only a player holding the book can take an animal out of it. The player gets the book back whether or not it
    // worked, so their page is never stale.
    public static boolean removeRequested(EntityPlayerMP player, UUID book, UUID animal) {
        ItemStack held = heldBook(player, book);
        if (held == null) {
            return false;
        }
        HerdBookData data = HerdBookData.get(player.world);
        boolean removed = data.ledger().remove(book, animal);
        if (removed) {
            data.forgetOrphans();
            data.markDirty();
        }
        show(player, held, false, null);
        return removed;
    }

    private static @Nullable ItemStack heldBook(EntityPlayer player, UUID book) {
        for (EnumHand hand : EnumHand.values()) {
            ItemStack stack = player.getHeldItem(hand);
            if (stack.getItem() instanceof HerdBookItem && book.equals(HerdBookItem.bookId(stack))) {
                return stack;
            }
        }
        return null;
    }

    public static @Nullable EntityAnimal find(@Nullable MinecraftServer server, UUID id) {
        if (server == null) {
            return null;
        }
        for (WorldServer world : server.worlds) {
            Entity entity = world.getEntityFromUuid(id);
            if (entity instanceof EntityAnimal && entity.isEntityAlive()) {
                return (EntityAnimal) entity;
            }
        }
        return null;
    }

    public static Optional<HerdRecord> capture(EntityAnimal animal, long now) {
        Optional<AnimalTraits> traits = AnimalStore.get(animal);
        if (!traits.isPresent()) {
            return Optional.empty();
        }
        boolean hen = EggLaying.isLayingHen(animal);
        return Optional.of(new HerdRecord(
                Species.id(animal),
                animal.hasCustomName() ? animal.getCustomNameTag() : "",
                traits.get(),
                AnimalStore.pregnancy(animal).orElse(null),
                animal.isChild(),
                now,
                -1L,
                -1L,
                FamiliarityCare.tamed(animal),
                FamiliarityCare.pet(animal),
                animal.getHealth(),
                animal.getMaxHealth(),
                traits.get().get(EggSlices.LAYING),
                hen ? EggLaying.roosterNear(animal) : RoosterNear.NONE,
                hen && EggLaying.boxWithRoomNear(animal),
                MilkActions.givesMilk(animal),
                ShearActions.tracksShearing(animal),
                ShearActions.readyForShearing(animal, new ItemStack(Items.SHEARS))));
    }

    // A member whose species has been switched off keeps the record it had. Below the familiarity threshold the book
    // keeps the old values and only takes the new familiarity.
    static void refresh(HerdBookData data, EntityAnimal animal, long now) {
        if (!BarnyardConfig.current().speciesEnabled(Species.id(animal))) {
            return;
        }
        try {
            Optional<HerdRecord> captured = capture(animal, now);
            if (!captured.isPresent()) {
                return;
            }
            HerdRecord fresh = captured.get();
            HerdRecord old = data.record(animal.getUniqueID());
            boolean familiar = Familiarity.ready(fresh.traits().get(CARE).familiarity());
            data.put(animal.getUniqueID(), old == null || familiar ? fresh : old.keptWith(fresh.traits(), fresh.tamed()));
            data.ledger().familiar(animal.getUniqueID(), familiar);
        } catch (RuntimeException exception) {
            Constants.LOG.warn("Failed to record {} for the herd book", Species.id(animal), exception);
        }
    }

    private static HerdLedger.Node node(EntityAnimal animal, AnimalTraits traits, boolean familiar) {
        Lineage lineage = traits.lineage();
        return new HerdLedger.Node(animal.getUniqueID(), lineage.mother(), lineage.father(), true, familiar);
    }
}
