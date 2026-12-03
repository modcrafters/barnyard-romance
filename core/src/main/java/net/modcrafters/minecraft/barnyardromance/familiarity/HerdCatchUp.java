package net.modcrafters.minecraft.barnyardromance.familiarity;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Predicate;

// Spreads a feeder's food over the days a herd missed, earliest day first, so a short store keeps the early days
// fed and the late days go hungry.
public final class HerdCatchUp {
    private HerdCatchUp() {
    }

    public static final class Member {
        private final UUID id;
        private final long fromDay;

        public Member(UUID id, long fromDay) {
            this.id = id;
            this.fromDay = fromDay;
        }

        public UUID id() {
            return id;
        }

        public long fromDay() {
            return fromDay;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (!(o instanceof Member)) {
                return false;
            }
            Member other = (Member) o;
            return Objects.equals(id, other.id) && fromDay == other.fromDay;
        }

        @Override
        public int hashCode() {
            return Objects.hash(id, fromDay);
        }

        @Override
        public String toString() {
            return "Member[id=" + id + ", fromDay=" + fromDay + "]";
        }
    }

    // Entry i lists who ate on day (earliest fromDay + i), for every day before today.
    public static List<List<UUID>> eaters(List<Member> members, long today, int food, Predicate<UUID> eats) {
        List<List<UUID>> days = new ArrayList<>();
        if (members.isEmpty()) {
            return days;
        }
        long first = Long.MAX_VALUE;
        for (Member member : members) {
            first = Math.min(first, member.fromDay());
        }
        int left = food;
        for (long day = first; day < today; day++) {
            List<UUID> fed = new ArrayList<>();
            for (Member member : members) {
                if (left <= 0) {
                    break;
                }
                if (day >= member.fromDay() && eats.test(member.id())) {
                    fed.add(member.id());
                    left--;
                }
            }
            days.add(fed);
        }
        return days;
    }
}
