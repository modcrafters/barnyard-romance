package net.modcrafters.minecraft.barnyardromance.advancement;

import net.modcrafters.minecraft.hearthlib.util.Jdk;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

// Each player's births per breeding ladder, and the advancements waiting for a player who was offline when they
// earned them. CreditData saves it with the world.
public final class CreditLedger {
    // One advancement criterion to grant: the advancement's id and the criterion's name.
    public static final class Held {
        private final String advancement;
        private final String criterion;

        public Held(String advancement, String criterion) {
            this.advancement = advancement;
            this.criterion = criterion;
        }

        public String advancement() {
            return advancement;
        }

        public String criterion() {
            return criterion;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (!(o instanceof Held)) {
                return false;
            }
            Held other = (Held) o;
            return Objects.equals(advancement, other.advancement) && Objects.equals(criterion, other.criterion);
        }

        @Override
        public int hashCode() {
            return Objects.hash(advancement, criterion);
        }

        @Override
        public String toString() {
            return "Held[advancement=" + advancement + ", criterion=" + criterion + "]";
        }
    }

    private final Map<UUID, Map<String, Integer>> births = new LinkedHashMap<>();
    private final Map<UUID, List<Held>> held = new LinkedHashMap<>();

    public static CreditLedger of(Map<UUID, Map<String, Integer>> births, Map<UUID, List<Held>> held) {
        CreditLedger ledger = new CreditLedger();
        births.forEach((player, counts) -> ledger.births.put(player, new LinkedHashMap<>(counts)));
        held.forEach((player, grants) -> ledger.held.put(player, new ArrayList<>(grants)));
        return ledger;
    }

    public int addBirths(UUID player, String ladder, int count) {
        return births.computeIfAbsent(player, id -> new LinkedHashMap<>()).merge(ladder, count, Integer::sum);
    }

    public int births(UUID player, String ladder) {
        return births.getOrDefault(player, Collections.emptyMap()).getOrDefault(ladder, 0);
    }

    public void hold(UUID player, Held grant) {
        List<Held> grants = held.computeIfAbsent(player, id -> new ArrayList<>());
        if (!grants.contains(grant)) {
            grants.add(grant);
        }
    }

    public List<Held> held(UUID player) {
        return Jdk.copyOf(held.getOrDefault(player, Collections.emptyList()));
    }

    public List<Held> takeHeld(UUID player) {
        List<Held> grants = held.remove(player);
        return grants == null ? Collections.emptyList() : Jdk.copyOf(grants);
    }

    public Map<UUID, Map<String, Integer>> births() {
        Map<UUID, Map<String, Integer>> copy = new LinkedHashMap<>();
        births.forEach((player, counts) -> copy.put(player, Jdk.copyOfMap(counts)));
        return copy;
    }

    public Map<UUID, List<Held>> held() {
        Map<UUID, List<Held>> copy = new LinkedHashMap<>();
        held.forEach((player, grants) -> copy.put(player, Jdk.copyOf(grants)));
        return copy;
    }
}
