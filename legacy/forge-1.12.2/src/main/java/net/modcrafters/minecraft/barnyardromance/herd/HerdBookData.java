package net.modcrafters.minecraft.barnyardromance.herd;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.world.World;
import net.minecraft.world.storage.MapStorage;
import net.minecraft.world.storage.WorldSavedData;
import net.modcrafters.minecraft.barnyardromance.core.Constants;
import org.jspecify.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

// Every herd book's list and the records of the animals in them, saved once per world (on the overworld), as the
// newer versions' HerdBookData.
public final class HerdBookData extends WorldSavedData {
    public static final String NAME = Constants.MOD_ID + "_herd_books";

    private HerdLedger ledger = new HerdLedger();
    private final Map<UUID, HerdRecord> records = new LinkedHashMap<>();

    // WorldSavedData is made by reflection with its name.
    public HerdBookData(String name) {
        super(name);
    }

    public static HerdBookData get(World world) {
        World overworld = world.getMinecraftServer() == null ? world : world.getMinecraftServer().getWorld(0);
        MapStorage storage = overworld.getMapStorage();
        HerdBookData data = (HerdBookData) storage.getOrLoadData(HerdBookData.class, NAME);
        if (data == null) {
            data = new HerdBookData(NAME);
            storage.setData(NAME, data);
        }
        return data;
    }

    public HerdLedger ledger() {
        return ledger;
    }

    public @Nullable HerdRecord record(UUID animal) {
        return records.get(animal);
    }

    public void put(UUID animal, HerdRecord record) {
        records.put(animal, record);
        markDirty();
    }

    // Drops the records of animals that no book holds any more.
    public void forgetOrphans() {
        Set<UUID> orphans = ledger.orphans();
        if (orphans.isEmpty()) {
            return;
        }
        orphans.forEach(records::remove);
        ledger.forget(orphans);
        markDirty();
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        Map<UUID, Set<UUID>> books = new LinkedHashMap<>();
        NBTTagList bookList = tag.getTagList("books", 10);
        for (int i = 0; i < bookList.tagCount(); i++) {
            NBTTagCompound book = bookList.getCompoundTagAt(i);
            UUID id = uuid(book.getString("id"));
            if (id == null) {
                continue;
            }
            Set<UUID> members = new LinkedHashSet<>();
            NBTTagList memberList = book.getTagList("members", 8);
            for (int j = 0; j < memberList.tagCount(); j++) {
                UUID member = uuid(memberList.getStringTagAt(j));
                if (member != null) {
                    members.add(member);
                }
            }
            books.put(id, members);
        }
        Map<UUID, HerdLedger.Node> nodes = new LinkedHashMap<>();
        records.clear();
        NBTTagList animals = tag.getTagList("animals", 10);
        for (int i = 0; i < animals.tagCount(); i++) {
            NBTTagCompound animal = animals.getCompoundTagAt(i);
            UUID id = uuid(animal.getString("id"));
            HerdRecord record = HerdRecord.read(animal.getCompoundTag("record"));
            if (id == null || record == null) {
                Constants.LOG.warn("Skipped a herd book record that couldn't be read");
                continue;
            }
            nodes.put(id, new HerdLedger.Node(id, uuid(animal.getString("motherId")), uuid(animal.getString("fatherId")),
                    animal.getBoolean("alive"), animal.getBoolean("everFamiliar")));
            records.put(id, record);
        }
        ledger = HerdLedger.of(books, nodes);
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        NBTTagList bookList = new NBTTagList();
        ledger.books().forEach((id, members) -> {
            NBTTagCompound book = new NBTTagCompound();
            book.setString("id", id.toString());
            NBTTagList memberList = new NBTTagList();
            members.forEach(member -> memberList.appendTag(new NBTTagString(member.toString())));
            book.setTag("members", memberList);
            bookList.appendTag(book);
        });
        tag.setTag("books", bookList);
        NBTTagList animals = new NBTTagList();
        ledger.nodes().forEach((id, node) -> {
            HerdRecord record = records.get(id);
            if (record == null) {
                return;
            }
            NBTTagCompound animal = new NBTTagCompound();
            animal.setString("id", id.toString());
            if (node.mother() != null) {
                animal.setString("motherId", node.mother().toString());
            }
            if (node.father() != null) {
                animal.setString("fatherId", node.father().toString());
            }
            animal.setBoolean("alive", node.alive());
            animal.setBoolean("everFamiliar", node.everFamiliar());
            animal.setTag("record", record.write());
            animals.appendTag(animal);
        });
        tag.setTag("animals", animals);
        return tag;
    }

    private static @Nullable UUID uuid(String text) {
        if (text == null || text.isEmpty()) {
            return null;
        }
        try {
            return UUID.fromString(text);
        } catch (IllegalArgumentException bad) {
            return null;
        }
    }
}
