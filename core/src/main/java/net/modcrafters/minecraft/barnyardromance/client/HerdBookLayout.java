package net.modcrafters.minecraft.barnyardromance.client;

import net.modcrafters.minecraft.hearthlib.util.Jdk;
import net.modcrafters.minecraft.barnyardromance.core.text.Names;
import net.modcrafters.minecraft.hearthlib.text.Text;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Predicate;

// How the herd book is laid out: species bookmarks, contents pages grouped Females, Males, Kids, and the order
// the arrows step through. Names come in already translated, so this has no Minecraft types and is unit tested.
public final class HerdBookLayout {
    public static final int LINES = 14;
    // How many bookmarks fit down one edge of the book.
    public static final int TABS_PER_SIDE = 12;
    public static final int TAB_LETTERS = 10;

    public static final class Row {
        private final UUID id;
        private final String species;
        private final String speciesName;
        private final String name;
        private final boolean female;
        private final boolean kid;
        private final boolean alive;

        public Row(UUID id, String species, String speciesName, String name, boolean female, boolean kid,
                boolean alive) {
            this.id = id;
            this.species = species;
            this.speciesName = speciesName;
            this.name = name;
            this.female = female;
            this.kid = kid;
            this.alive = alive;
        }

        public UUID id() {
            return id;
        }

        public String species() {
            return species;
        }

        public String speciesName() {
            return speciesName;
        }

        public String name() {
            return name;
        }

        public boolean female() {
            return female;
        }

        public boolean kid() {
            return kid;
        }

        public boolean alive() {
            return alive;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (!(o instanceof Row)) {
                return false;
            }
            Row other = (Row) o;
            return Objects.equals(id, other.id)
                    && Objects.equals(species, other.species)
                    && Objects.equals(speciesName, other.speciesName)
                    && Objects.equals(name, other.name)
                    && female == other.female
                    && kid == other.kid
                    && alive == other.alive;
        }

        @Override
        public int hashCode() {
            return Objects.hash(id, species, speciesName, name, female, kid, alive);
        }

        @Override
        public String toString() {
            return "Row[id=" + id + ", species=" + species + ", speciesName=" + speciesName + ", name=" + name
                    + ", female=" + female + ", kid=" + kid + ", alive=" + alive + "]";
        }
    }

    public enum Group {
        FEMALES,
        MALES,
        KIDS
    }

    // A Header or an Animal.
    public interface Line {
    }

    public static final class Header implements Line {
        private final Group group;

        public Header(Group group) {
            this.group = group;
        }

        public Group group() {
            return group;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (!(o instanceof Header)) {
                return false;
            }
            Header other = (Header) o;
            return Objects.equals(group, other.group);
        }

        @Override
        public int hashCode() {
            return Objects.hash(group);
        }

        @Override
        public String toString() {
            return "Header[group=" + group + "]";
        }
    }

    public static final class Animal implements Line {
        private final UUID id;

        public Animal(UUID id) {
            this.id = id;
        }

        public UUID id() {
            return id;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (!(o instanceof Animal)) {
                return false;
            }
            Animal other = (Animal) o;
            return Objects.equals(id, other.id);
        }

        @Override
        public int hashCode() {
            return Objects.hash(id);
        }

        @Override
        public String toString() {
            return "Animal[id=" + id + "]";
        }
    }

    public enum Side {
        LEFT,
        RIGHT
    }

    // Where a bookmark sits: its side, the column counted out from the cover, and the row from the top.
    public static final class Tab {
        private final String species;
        private final Side side;
        private final int column;
        private final int row;

        public Tab(String species, Side side, int column, int row) {
            this.species = species;
            this.side = side;
            this.column = column;
            this.row = row;
        }

        public String species() {
            return species;
        }

        public Side side() {
            return side;
        }

        public int column() {
            return column;
        }

        public int row() {
            return row;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (!(o instanceof Tab)) {
                return false;
            }
            Tab other = (Tab) o;
            return Objects.equals(species, other.species)
                    && Objects.equals(side, other.side)
                    && column == other.column
                    && row == other.row;
        }

        @Override
        public int hashCode() {
            return Objects.hash(species, side, column, row);
        }

        @Override
        public String toString() {
            return "Tab[species=" + species + ", side=" + side + ", column=" + column + ", row=" + row + "]";
        }
    }

    // A row of an animal's page and the details under it, which show in its tooltip instead of on the page.
    public static final class Folded<T> {
        private final T line;
        private final List<T> details;

        public Folded(T line, List<T> details) {
            this.line = line;
            this.details = details;
        }

        public T line() {
            return line;
        }

        public List<T> details() {
            return details;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (!(o instanceof Folded)) {
                return false;
            }
            Folded<?> other = (Folded<?>) o;
            return Objects.equals(line, other.line) && Objects.equals(details, other.details);
        }

        @Override
        public int hashCode() {
            return Objects.hash(line, details);
        }

        @Override
        public String toString() {
            return "Folded[line=" + line + ", details=" + details + "]";
        }
    }

    private HerdBookLayout() {
    }

    // Each detail joins the row above it; one with no row above keeps a row of its own.
    public static <T> List<Folded<T>> foldDetails(List<T> lines, Predicate<T> isDetail) {
        List<Folded<T>> rows = new ArrayList<>();
        for (T line : lines) {
            if (isDetail.test(line) && !rows.isEmpty()) {
                Jdk.last(rows).details().add(line);
            } else {
                rows.add(new Folded<>(line, new ArrayList<>()));
            }
        }
        return rows;
    }

    // Species with at least one living animal, sorted by their translated names.
    public static List<String> bookmarks(List<Row> rows) {
        return Jdk.toList(rows.stream()
                .filter(Row::alive)
                .sorted(Comparator.comparing(Row::speciesName).thenComparing(Row::species))
                .map(Row::species)
                .distinct());
    }

    // Each species' shown name for its bookmark and page title. When two species in the book share a name, as ducks
    // from two mods do, each gets "@" and its mod's id after it.
    public static Map<String, String> speciesNames(List<Row> rows) {
        Map<String, String> names = new LinkedHashMap<>();
        rows.forEach(row -> names.putIfAbsent(row.species(), row.speciesName()));
        Map<String, Long> uses = new LinkedHashMap<>();
        names.values().forEach(name -> uses.merge(name, 1L, Long::sum));
        names.replaceAll((species, name) -> uses.get(name) > 1 ? name + " @" + Names.modId(species) : name);
        return names;
    }

    // How many rows of a `size`-high icon are colored in, counting up from the bottom, at `percent` done.
    public static int filledRows(int percent, int size) {
        return Jdk.clamp(Math.round(size * percent / 100.0F), 0, size);
    }

    // A bookmark shows its species' name whole up to 11 letters, else the first 10 and "…".
    public static String tabLabel(String name) {
        if (name.length() <= TAB_LETTERS + 1) {
            return name;
        }
        return Jdk.stripTrailing(name.substring(0, TAB_LETTERS)) + "…";
    }

    // Bookmarks go down the left edge, then down the right, then in more columns standing out on the right.
    public static List<Tab> tabs(List<String> bookmarks) {
        List<Tab> tabs = new ArrayList<>();
        for (int i = 0; i < bookmarks.size(); i++) {
            if (i < TABS_PER_SIDE) {
                tabs.add(new Tab(bookmarks.get(i), Side.LEFT, 0, i));
            } else {
                int right = i - TABS_PER_SIDE;
                tabs.add(new Tab(bookmarks.get(i), Side.RIGHT, right / TABS_PER_SIDE, right % TABS_PER_SIDE));
            }
        }
        return tabs;
    }

    // Young are listed one per line; when they don't all fit, the last line says how many more there are.
    public static int youngShown(int count, int linesLeft) {
        if (count <= linesLeft) {
            return count;
        }
        return Math.max(0, linesLeft - 1);
    }

    // How many status lines go on each leaf of one animal's entry. `heights` are the lines' heights in pixels (a wrapped
    // note is taller). The first leaf has `firstSpace` pixels from under its card down to the page arrows, later leaves
    // `space`. The family block, `familyHeight` pixels tall with the gap above it, goes under the last leaf's lines;
    // when it doesn't fit there it gets a leaf of its own, shown as a 0.
    public static List<Integer> leaves(List<Integer> heights, int firstSpace, int space, int familyHeight) {
        List<Integer> leaves = new ArrayList<>();
        int index = 0;
        int capacity = firstSpace;
        int used;
        do {
            int count = 0;
            used = 0;
            while (index < heights.size() && (count == 0 || used + heights.get(index) <= capacity)) {
                used += heights.get(index);
                count++;
                index++;
            }
            leaves.add(count);
            if (index < heights.size()) {
                capacity = space;
            }
        } while (index < heights.size());
        int lastCapacity = leaves.size() == 1 ? firstSpace : space;
        if (used + familyHeight > lastCapacity) {
            leaves.add(0);
        }
        return leaves;
    }

    // How tall the family block is at the foot of an entry, counting the gap above it: its header, the mother and
    // father, and the young (a row of heads, or names without heads, or nothing). Worked out from the same offsets the
    // screen draws at.
    public static int familyHeight(boolean hasYoung, boolean hasHeads, int statusLine, int icon, int linkLine) {
        int gap = 2;
        int fatherY = statusLine + 1 + statusLine;
        int bottom = fatherY + icon;
        if (hasYoung) {
            int youngY = fatherY + statusLine;
            bottom = hasHeads ? youngY - 1 + icon : youngY + linkLine + icon;
        }
        return gap + bottom;
    }

    // The leaf after this one, or -1 past the end.
    public static int nextLeaf(int leaf, int leafCount) {
        return leaf + 1 < leafCount ? leaf + 1 : -1;
    }

    // The leaf before this one, or -1 before the start.
    public static int previousLeaf(int leaf) {
        return leaf > 0 ? leaf - 1 : -1;
    }

    public static List<List<Line>> contents(List<Row> rows, String species) {
        List<Line> lines = new ArrayList<>();
        for (Group group : Group.values()) {
            List<Row> members = Jdk.toList(rows.stream()
                    .filter(row -> row.alive() && row.species().equals(species) && group(row) == group)
                    .sorted(Comparator.comparing(Row::name).thenComparing(Row::id)));
            if (members.isEmpty()) {
                continue;
            }
            lines.add(new Header(group));
            members.forEach(row -> lines.add(new Animal(row.id())));
        }
        List<List<Line>> pages = new ArrayList<>();
        List<Line> page = new ArrayList<>();
        for (Line line : lines) {
            // A header goes to the next page rather than end this one with nothing under it.
            boolean full = page.size() == LINES || line instanceof Header && page.size() == LINES - 1;
            if (full) {
                pages.add(page);
                page = new ArrayList<>();
            }
            page.add(line);
        }
        pages.add(page);
        return pages;
    }

    public static List<UUID> order(List<List<Line>> pages) {
        List<UUID> order = new ArrayList<>();
        for (List<Line> page : pages) {
            for (Line line : page) {
                if (line instanceof Animal) {
                    order.add(((Animal) line).id());
                }
            }
        }
        return order;
    }

    // The contents page an animal is listed on, or 0 when it isn't listed.
    public static int pageOf(List<List<Line>> pages, UUID id) {
        for (int i = 0; i < pages.size(); i++) {
            if (pages.get(i).contains(new Animal(id))) {
                return i;
            }
        }
        return 0;
    }

    public static @Nullable UUID previous(List<UUID> order, UUID current) {
        int index = order.indexOf(current);
        return index > 0 ? order.get(index - 1) : null;
    }

    public static @Nullable UUID next(List<UUID> order, UUID current) {
        int index = order.indexOf(current);
        return index >= 0 && index + 1 < order.size() ? order.get(index + 1) : null;
    }

    // A custom name, else "<mother>'s young" when the mother in the book has a name, else the species.
    public static Text displayName(String name, String speciesName, String motherName) {
        if (!name.isEmpty()) {
            return Text.plain(name);
        }
        if (!motherName.isEmpty()) {
            return Text.of("gui.barnyard_romance.herd_book.young_of", motherName);
        }
        return Text.plain(speciesName);
    }

    private static Group group(Row row) {
        if (row.kid()) {
            return Group.KIDS;
        }
        return row.female() ? Group.FEMALES : Group.MALES;
    }
}
