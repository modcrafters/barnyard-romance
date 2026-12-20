package net.modcrafters.minecraft.barnyardromance.advancement;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.storage.MapStorage;
import net.minecraft.world.storage.WorldSavedData;
import net.modcrafters.minecraft.barnyardromance.core.Constants;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

// The advancement credit ledger, saved once per world, as the newer versions' CreditData.
public final class CreditData extends WorldSavedData {
    private static final String NAME = Constants.MOD_ID + "_advancement_credit";
    private CreditLedger ledger = new CreditLedger();

    // WorldSavedData is made by reflection with its name.
    public CreditData(String name) {
        super(name);
    }

    public static CreditData get(MinecraftServer server) {
        MapStorage storage = server.getWorld(0).getMapStorage();
        CreditData data = (CreditData) storage.getOrLoadData(CreditData.class, NAME);
        if (data == null) {
            data = new CreditData(NAME);
            storage.setData(NAME, data);
        }
        return data;
    }

    // Changes go through the ledger directly; callers mark the data dirty.
    public CreditLedger ledger() {
        return ledger;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        Map<UUID, Map<String, Integer>> births = new LinkedHashMap<>();
        Map<UUID, List<CreditLedger.Held>> held = new LinkedHashMap<>();
        NBTTagList players = tag.getTagList("players", 10);
        for (int i = 0; i < players.tagCount(); i++) {
            NBTTagCompound player = players.getCompoundTagAt(i);
            UUID id;
            try {
                id = UUID.fromString(player.getString("id"));
            } catch (IllegalArgumentException bad) {
                Constants.LOG.warn("Skipped a player's advancement credit that couldn't be read");
                continue;
            }
            NBTTagCompound counts = player.getCompoundTag("births");
            if (!counts.hasNoTags()) {
                Map<String, Integer> ladders = new LinkedHashMap<>();
                for (String ladder : counts.getKeySet()) {
                    ladders.put(ladder, counts.getInteger(ladder));
                }
                births.put(id, ladders);
            }
            NBTTagList grants = player.getTagList("held", 10);
            if (!grants.hasNoTags()) {
                List<CreditLedger.Held> waiting = new ArrayList<>();
                for (int j = 0; j < grants.tagCount(); j++) {
                    NBTTagCompound grant = grants.getCompoundTagAt(j);
                    waiting.add(new CreditLedger.Held(grant.getString("advancement"), grant.getString("criterion")));
                }
                held.put(id, waiting);
            }
        }
        ledger = CreditLedger.of(births, held);
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        Map<UUID, Map<String, Integer>> births = ledger.births();
        Map<UUID, List<CreditLedger.Held>> held = ledger.held();
        Set<UUID> ids = new LinkedHashSet<>(births.keySet());
        ids.addAll(held.keySet());
        NBTTagList players = new NBTTagList();
        for (UUID id : ids) {
            NBTTagCompound player = new NBTTagCompound();
            player.setString("id", id.toString());
            if (births.containsKey(id)) {
                NBTTagCompound counts = new NBTTagCompound();
                births.get(id).forEach(counts::setInteger);
                player.setTag("births", counts);
            }
            if (held.containsKey(id)) {
                NBTTagList grants = new NBTTagList();
                for (CreditLedger.Held grant : held.get(id)) {
                    NBTTagCompound entry = new NBTTagCompound();
                    entry.setString("advancement", grant.advancement());
                    entry.setString("criterion", grant.criterion());
                    grants.appendTag(entry);
                }
                player.setTag("held", grants);
            }
            players.appendTag(player);
        }
        tag.setTag("players", players);
        return tag;
    }
}
