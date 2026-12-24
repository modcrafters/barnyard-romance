package net.modcrafters.minecraft.barnyardromance.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.EntityList;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TextFormatting;
import net.modcrafters.minecraft.barnyardromance.eggs.api.EggOutlook;
import net.modcrafters.minecraft.barnyardromance.herd.HerdEntry;
import net.modcrafters.minecraft.barnyardromance.herd.api.Familiar;
import net.modcrafters.minecraft.barnyardromance.network.Channel;
import net.modcrafters.minecraft.barnyardromance.network.RemoveFromBookMessage;
import net.modcrafters.minecraft.barnyardromance.network.ShowBookMessage;
import net.modcrafters.minecraft.barnyardromance.shear.api.ShearState;
import net.modcrafters.minecraft.barnyardromance.stats.api.StatKind;
import net.modcrafters.minecraft.hearthlib.text.TextComponents;
import org.jspecify.annotations.Nullable;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

// The herd book on 1.12.2, the newer versions' HerdBookScreen without heads (as on 1.21.1): species bookmarks down the
// edges, a contents page per species, and a page per animal. The whole book comes from the server in one message
// (ShowBookMessage); paging happens here.
public class HerdBookGui extends GuiScreen {
    private static final ResourceLocation BOOK = new ResourceLocation("textures/gui/book.png");
    private static final int SIZE = 192;
    private static final int TEXT_X = 36;
    private static final int TEXT_Y = 30;
    private static final int TEXT_WIDTH = 114;
    private static final int LINE = 9;
    private static final int LINK_LINE = 10;
    private static final int BUTTONS_Y = 157;
    private static final int TEXT = 0xFF000000;
    private static final int MUTED = 0xFF6B4A2A;
    private static final int HEADER = 0xFF8A5A22;
    private static final int LINK = 0xFF1F4F8A;
    private static final int FEMALE = 0xFFC2457E;
    private static final int MALE = 0xFF2F6FB0;
    private static final int HUNGRY = 0xFFB5482F;
    private static final int FROZEN = 0xFF8A8A8A;
    private static final int TAB_TEXT = 0xFF4C1A0B;
    private static final int COVER_LEFT = 20;
    private static final int COVER_RIGHT = 166;
    private static final int TAB_TOP = 8;
    private static final int TAB_HEIGHT = 13;
    private static final int TAB_PITCH = 14;
    private static final int TAB_TUCK = 8;
    private static final int TAB_PADDING = 8;
    private static final int TAB_SELECTED = 4;
    private static final String FEMALE_MARK = "♀";
    private static final String MALE_MARK = "♂";
    private static final int ICON = 9;
    private static final int ANIMAL_TOP = 14;
    private static final int CARD_GAP = 1;
    private static final int RULE_GAP = 2;
    private static final int STATUS_LINE = 10;
    private static final int BAR_HEIGHT = 5;
    private static final int INK = 0xFF3B2614;
    private static final int RULE = 0xFFD9C7A0;
    private static final int BAR_EDGE = 0xFF8A6A48;
    private static final int BAR_EMPTY = 0xFFEFE3C6;
    private static final int NEXT_X = 46;
    private static final int RETURN_X = 25;
    private static final int RETURN_WIDTH = 19;
    private static final int RETURN_HEIGHT = 13;
    private static final int REMOVE_WIDTH = 11;
    private static final int REMOVE_HEIGHT = 12;
    private static final int TOOLTIP_WIDTH = 170;
    // Vanilla's icons.png: the heart container and full heart, and the hunger bar's drumsticks.
    private static final int HEART_U = 16;
    private static final int HEART_FULL_U = 52;
    private static final int FOOD_V = 27;
    private static final int FOOD_FULL_U = 52;
    private static final int FOOD_HALF_U = 61;

    // A tooltip's first line is in white; any more lines are grey details.
    private static final class Hit {
        final int x0;
        final int y0;
        final int x1;
        final int y1;
        final @Nullable Runnable action;
        final List<String> tooltip;

        Hit(int x0, int y0, int x1, int y1, @Nullable Runnable action, List<String> tooltip) {
            this.x0 = x0;
            this.y0 = y0;
            this.x1 = x1;
            this.y1 = y1;
            this.action = action;
            this.tooltip = tooltip;
        }

        boolean contains(int x, int y) {
            return x >= x0 && x < x1 && y >= y0 && y < y1;
        }
    }

    private static final class TabBox {
        final String species;
        final String label;
        final HerdBookLayout.Side side;
        final int column;
        final int x0;
        final int x1;
        final int shown0;
        final int shown1;
        final int y;

        TabBox(String species, String label, HerdBookLayout.Side side, int column, int x0, int x1, int shown0, int shown1, int y) {
            this.species = species;
            this.label = label;
            this.side = side;
            this.column = column;
            this.x0 = x0;
            this.x1 = x1;
            this.shown0 = shown0;
            this.shown1 = shown1;
            this.y = y;
        }

        boolean contains(int x, int y) {
            return x >= shown0 && x < shown1 && y >= this.y && y < this.y + TAB_HEIGHT;
        }
    }

    private @Nullable UUID book;
    private Map<UUID, HerdEntry> entries = Collections.emptyMap();
    private List<HerdBookLayout.Row> rows = Collections.emptyList();
    private Map<UUID, String> names = Collections.emptyMap();
    private Map<String, String> bookmarkNames = Collections.emptyMap();
    private String species = "";
    private int page;
    private @Nullable UUID animal;
    private int leaf;
    private boolean removeArmed;
    private final List<Hit> hits = new ArrayList<>();
    private final PageWheel wheel = new PageWheel();
    private @Nullable PageButton backButton;
    private @Nullable PageButton forwardButton;

    public HerdBookGui(ShowBookMessage message) {
        update(message);
    }

    // A new copy of the book from the server: keep the page if it still exists.
    public void update(ShowBookMessage message) {
        this.book = message.book();
        Map<UUID, HerdEntry> byId = new LinkedHashMap<>();
        message.entries().forEach(entry -> byId.put(entry.id(), entry));
        this.entries = byId;
        Map<UUID, String> resolved = new LinkedHashMap<>();
        for (HerdEntry entry : message.entries()) {
            HerdEntry mother = entry.mother() == null ? null : byId.get(entry.mother());
            String motherName = mother == null ? "" : mother.name();
            resolved.put(entry.id(), TextComponents.of(HerdBookLayout.displayName(entry.name(), speciesName(entry.species()), motherName))
                    .getUnformattedText());
        }
        this.names = resolved;
        List<HerdBookLayout.Row> built = new ArrayList<>();
        for (HerdEntry entry : message.entries()) {
            built.add(new HerdBookLayout.Row(entry.id(), entry.species(), speciesName(entry.species()), resolved.get(entry.id()),
                    entry.female(), entry.kid(), entry.alive()));
        }
        this.rows = built;
        this.bookmarkNames = HerdBookLayout.speciesNames(this.rows);
        this.removeArmed = false;
        if (this.animal != null && !this.entries.containsKey(this.animal)) {
            this.animal = null;
        }
        List<String> bookmarks = HerdBookLayout.bookmarks(this.rows);
        if (!bookmarks.contains(this.species)) {
            this.species = bookmarks.isEmpty() ? "" : bookmarks.get(0);
            this.page = 0;
        }
        this.page = Math.min(this.page, Math.max(0, contents().size() - 1));
        HerdEntry shown = this.animal == null ? null : this.entries.get(this.animal);
        if (shown != null && this.fontRenderer != null) {
            this.leaf = Math.min(this.leaf, leaves(shown).size() - 1);
        }
        if (message.focus() != null) {
            showAnimal(message.focus());
        }
        updateButtons();
    }

    public @Nullable UUID shownAnimal() {
        return this.animal;
    }

    public void showAnimal(UUID id) {
        HerdEntry entry = this.entries.get(id);
        if (entry == null) {
            return;
        }
        this.animal = id;
        this.leaf = 0;
        this.species = entry.species();
        this.removeArmed = false;
        updateButtons();
    }

    public void showContents(String species, int page) {
        this.animal = null;
        this.species = species;
        this.page = page;
        this.removeArmed = false;
        updateButtons();
    }

    // The first click on the remove button asks "Sure?", the second removes.
    private void pressRemove() {
        if (this.animal == null || this.book == null) {
            return;
        }
        if (!this.removeArmed) {
            this.removeArmed = true;
            return;
        }
        Channel.INSTANCE.sendToServer(new RemoveFromBookMessage(this.book, this.animal));
        this.removeArmed = false;
    }

    @Override
    public void initGui() {
        this.buttonList.clear();
        this.backButton = addButton(new PageButton(0, left() + TEXT_X, BUTTONS_Y + top(), false));
        this.forwardButton = addButton(new PageButton(1, left() + TEXT_X + NEXT_X, BUTTONS_Y + top(), true));
        updateButtons();
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button == this.backButton) {
            back();
        } else if (button == this.forwardButton) {
            forward();
        }
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    private void back() {
        if (this.animal != null) {
            int before = HerdBookLayout.previousLeaf(this.leaf);
            if (before >= 0) {
                this.leaf = before;
                updateButtons();
                return;
            }
            UUID previous = HerdBookLayout.previous(HerdBookLayout.order(contents()), this.animal);
            if (previous != null) {
                showAnimal(previous);
            }
        } else if (this.page > 0) {
            this.page--;
            updateButtons();
        }
    }

    private void forward() {
        HerdEntry shown = this.animal == null ? null : this.entries.get(this.animal);
        if (shown != null) {
            int after = HerdBookLayout.nextLeaf(this.leaf, leaves(shown).size());
            if (after >= 0) {
                this.leaf = after;
                updateButtons();
                return;
            }
        }
        if (this.animal != null) {
            UUID next = HerdBookLayout.next(HerdBookLayout.order(contents()), this.animal);
            if (next != null) {
                showAnimal(next);
            }
        } else if (this.page < contents().size() - 1) {
            this.page++;
            updateButtons();
        }
    }

    private void updateButtons() {
        if (this.backButton == null || this.forwardButton == null || this.fontRenderer == null) {
            return;
        }
        if (this.animal != null) {
            List<UUID> order = HerdBookLayout.order(contents());
            boolean listed = order.contains(this.animal);
            HerdEntry shown = this.entries.get(this.animal);
            boolean moreLeaves = shown != null && HerdBookLayout.nextLeaf(this.leaf, leaves(shown).size()) >= 0;
            this.backButton.visible = this.leaf > 0 || listed && HerdBookLayout.previous(order, this.animal) != null;
            this.forwardButton.visible = moreLeaves || listed && HerdBookLayout.next(order, this.animal) != null;
        } else {
            this.backButton.visible = this.page > 0;
            this.forwardButton.visible = this.page < contents().size() - 1;
        }
    }

    private List<List<HerdBookLayout.Line>> contents() {
        return HerdBookLayout.contents(this.rows, this.species);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        drawBookmarkTabs(mouseX, mouseY);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        this.mc.getTextureManager().bindTexture(BOOK);
        drawTexturedModalRect(left(), top(), 0, 0, SIZE, SIZE);
        updateButtons();
        super.drawScreen(mouseX, mouseY, partialTicks);
        drawBook(mouseX, mouseY);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        if (button == 0) {
            for (Hit hit : new ArrayList<>(this.hits)) {
                if (hit.action != null && hit.contains(mouseX, mouseY)) {
                    hit.action.run();
                    return;
                }
            }
        }
        super.mouseClicked(mouseX, mouseY, button);
    }

    // The wheel turns pages like the arrows: down for the next page or animal, up for the one before.
    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int scrolled = Mouse.getEventDWheel();
        if (scrolled == 0) {
            return;
        }
        int turns = this.wheel.scroll(scrolled / 120.0);
        for (int i = 0; i < turns; i++) {
            back();
        }
        for (int i = 0; i > turns; i--) {
            forward();
        }
    }

    // Page Up and Page Down turn pages too.
    @Override
    protected void keyTyped(char typed, int key) throws IOException {
        if (key == Keyboard.KEY_PRIOR) {
            back();
        } else if (key == Keyboard.KEY_NEXT) {
            forward();
        } else {
            super.keyTyped(typed, key);
        }
    }

    private void drawBook(int mouseX, int mouseY) {
        this.hits.clear();
        int x = left() + TEXT_X;
        int y = top() + TEXT_Y;
        drawBookmarks();
        if (this.entries.isEmpty() || this.species.isEmpty()) {
            List<String> lines = this.fontRenderer.listFormattedStringToWidth(I18n.format("gui.barnyard_romance.herd_book.empty"), TEXT_WIDTH);
            for (int i = 0; i < lines.size(); i++) {
                this.fontRenderer.drawString(lines.get(i), x, y + i * LINE, TEXT);
            }
        } else if (this.animal != null && this.entries.containsKey(this.animal)) {
            drawAnimal(this.entries.get(this.animal), x, mouseX, mouseY);
        } else {
            drawContents(x, y);
        }
        for (Hit hit : this.hits) {
            if (!hit.tooltip.isEmpty() && hit.contains(mouseX, mouseY)) {
                drawHoveringText(tooltipLines(hit.tooltip), mouseX, mouseY);
                GlStateManager.disableLighting();
                break;
            }
        }
    }

    // Each part wrapped to the tooltip's width, details in grey.
    private List<String> tooltipLines(List<String> parts) {
        List<String> lines = new ArrayList<>();
        for (int i = 0; i < parts.size(); i++) {
            for (String part : parts.get(i).split("\n")) {
                for (String wrapped : this.fontRenderer.listFormattedStringToWidth(part, TOOLTIP_WIDTH)) {
                    lines.add(i == 0 ? wrapped : TextFormatting.GRAY + wrapped);
                }
            }
        }
        return lines;
    }

    // Inner columns come last, so they are drawn over the columns standing out past them.
    private List<TabBox> tabBoxes() {
        List<HerdBookLayout.Tab> tabs = HerdBookLayout.tabs(HerdBookLayout.bookmarks(this.rows));
        List<Integer> columnStarts = new ArrayList<>(Collections.singletonList(0));
        for (HerdBookLayout.Tab tab : tabs) {
            if (tab.side() == HerdBookLayout.Side.RIGHT) {
                while (columnStarts.size() <= tab.column() + 1) {
                    columnStarts.add(columnStarts.get(columnStarts.size() - 1));
                }
                int end = columnStarts.get(tab.column()) + tabWidth(tab.species()) + TAB_SELECTED;
                columnStarts.set(tab.column() + 1, Math.max(columnStarts.get(tab.column() + 1), end));
            }
        }
        List<TabBox> boxes = new ArrayList<>();
        for (HerdBookLayout.Tab tab : tabs) {
            String label = HerdBookLayout.tabLabel(bookmarkName(tab.species()));
            int shown = tab.side() == HerdBookLayout.Side.RIGHT ? columnStarts.get(tab.column()) : 0;
            int out = shown + tabWidth(tab.species()) + (tab.species().equals(this.species) ? TAB_SELECTED : 0);
            int y = top() + TAB_TOP + tab.row() * TAB_PITCH;
            if (tab.side() == HerdBookLayout.Side.LEFT) {
                int edge = left() + COVER_LEFT;
                boxes.add(new TabBox(tab.species(), label, tab.side(), tab.column(), edge - out, edge + TAB_TUCK, edge - out, edge - shown, y));
            } else {
                int edge = left() + COVER_RIGHT;
                boxes.add(new TabBox(tab.species(), label, tab.side(), tab.column(), edge - TAB_TUCK, edge + out, edge + shown, edge + out, y));
            }
        }
        boxes.sort(Comparator.comparingInt((TabBox box) -> box.column).reversed());
        return boxes;
    }

    private int tabWidth(String species) {
        return this.fontRenderer.getStringWidth(HerdBookLayout.tabLabel(bookmarkName(species))) + TAB_PADDING;
    }

    private @Nullable TabBox hoveredTab(List<TabBox> boxes, int mouseX, int mouseY) {
        for (int i = boxes.size() - 1; i >= 0; i--) {
            if (boxes.get(i).contains(mouseX, mouseY)) {
                return boxes.get(i);
            }
        }
        return null;
    }

    // Drawn before the book, so the cover hides the tucked-in ends.
    private void drawBookmarkTabs(int mouseX, int mouseY) {
        List<TabBox> boxes = tabBoxes();
        TabBox hovered = hoveredTab(boxes, mouseX, mouseY);
        for (TabBox box : boxes) {
            String state = box.species.equals(this.species) ? "bookmark_selected" : box == hovered ? "bookmark_highlighted" : "bookmark";
            String side = box.side == HerdBookLayout.Side.LEFT ? "_left" : "_right";
            boolean left = box.side == HerdBookLayout.Side.LEFT;
            Sprites.drawStretched(Sprites.of("herd_book/" + state + side), box.x0, box.y, box.x1 - box.x0, TAB_HEIGHT, left ? 3 : 1, left ? 1 : 3);
        }
    }

    private void drawBookmarks() {
        List<TabBox> boxes = tabBoxes();
        // Hits are checked first to last, so the tabs drawn on top go first.
        for (int i = boxes.size() - 1; i >= 0; i--) {
            TabBox box = boxes.get(i);
            String name = bookmarkName(box.species);
            int textX = (box.shown0 + box.shown1 - this.fontRenderer.getStringWidth(box.label) + 1) / 2;
            this.fontRenderer.drawString(box.label, textX, box.y + 3, box.species.equals(this.species) ? TEXT : TAB_TEXT);
            String species = box.species;
            this.hits.add(new Hit(box.shown0, box.y, box.shown1, box.y + TAB_HEIGHT, () -> showContents(species, 0),
                    Collections.singletonList(name)));
        }
    }

    private void drawContents(int x, int y) {
        List<List<HerdBookLayout.Line>> pages = contents();
        page(bookmarkName(this.species), pages.size());
        List<HerdBookLayout.Line> lines = pages.get(Math.min(this.page, pages.size() - 1));
        int lineY = y;
        for (HerdBookLayout.Line line : lines) {
            if (line instanceof HerdBookLayout.Header) {
                HerdBookLayout.Group group = ((HerdBookLayout.Header) line).group();
                String key = group == HerdBookLayout.Group.FEMALES ? "gui.barnyard_romance.herd_book.females"
                        : group == HerdBookLayout.Group.MALES ? "gui.barnyard_romance.herd_book.males" : "gui.barnyard_romance.herd_book.kids";
                this.fontRenderer.drawString(I18n.format(key), x, lineY, HEADER);
            } else if (line instanceof HerdBookLayout.Animal) {
                HerdEntry entry = this.entries.get(((HerdBookLayout.Animal) line).id());
                if (entry != null) {
                    drawRow(entry, x, lineY);
                }
            }
            lineY += LINE;
        }
    }

    private void drawRow(HerdEntry entry, int x, int y) {
        this.fontRenderer.drawString(entry.female() ? FEMALE_MARK : MALE_MARK, x, y, entry.female() ? FEMALE : MALE);
        int nameX = x + 8;
        int iconsX = drawIcons(entry, x + TEXT_WIDTH, y);
        String name = fit(this.names.get(entry.id()), iconsX - 2 - nameX);
        this.fontRenderer.drawString(name, nameX, y, TEXT);
        this.hits.add(new Hit(nameX, y - 1, nameX + this.fontRenderer.getStringWidth(name), y + LINE - 1, () -> showAnimal(entry.id()),
                Collections.<String>emptyList()));
    }

    // Draws the status icons right-aligned to right and returns where they start.
    private int drawIcons(HerdEntry entry, int right, int y) {
        int x = right;
        if (!entry.tracked()) {
            x -= this.fontRenderer.getStringWidth("-");
            this.fontRenderer.drawString("-", x, y, FROZEN);
            this.hits.add(new Hit(x, y, x + 6, y + 8, null, tip("gui.barnyard_romance.herd_book.not_tracked")));
            return x;
        }
        if (entry.familiar() != Familiar.FAMILIAR) {
            x -= this.fontRenderer.getStringWidth("?");
            this.fontRenderer.drawString("?", x, y, FROZEN);
            this.hits.add(new Hit(x, y, x + 6, y + 8, null, tip(entry.familiar() == Familiar.NOT_YET
                    ? "gui.barnyard_romance.herd_book.not_familiar" : "gui.barnyard_romance.herd_book.no_longer_familiar")));
            return x;
        }
        if (entry.pregnancyPercent() >= 0) {
            x -= ICON;
            pregnancyHeart(entry.pregnancyPercent(), x, y - 1);
            this.hits.add(new Hit(x, y - 1, x + ICON, y + 8, null,
                    Collections.singletonList(I18n.format("gui.barnyard_romance.herd_book.pregnant_icon", entry.pregnancyPercent()))));
            x -= 1;
        } else if (entry.milkReady()) {
            x -= ICON;
            Sprites.draw(StatIcons.of(StatKind.MILK), x, y - 1, ICON, ICON);
            this.hits.add(new Hit(x, y - 1, x + ICON, y + 8, null, tip("gui.barnyard_romance.herd_book.milk_icon")));
            x -= 1;
        }
        if (entry.eggs() != null) {
            x -= ICON;
            Sprites.draw(eggIcon(entry.eggs()), x, y - 1, ICON, ICON);
            this.hits.add(new Hit(x, y - 1, x + ICON, y + 8, null, Collections.singletonList(entry.eggTip().getFormattedText())));
            x -= 1;
        }
        if (entry.shear() != ShearState.NONE) {
            x -= ICON;
            Sprites.draw(shearIcon(entry), x, y - 1, ICON, ICON);
            this.hits.add(new Hit(x, y - 1, x + ICON, y + 8, null, Collections.singletonList(shearTip(entry))));
            x -= 1;
        }
        x -= ICON;
        drawFood(entry.fed(), x, y - 1);
        this.hits.add(new Hit(x - 1, y - 1, x + 10, y + 8, null, tip(fedKey(entry.fed()))));
        return x;
    }

    // Like the hunger bar: the dark outline always, then a whole drumstick when fed by hand, half when only a
    // feeding block fed it.
    private static void drawFood(HerdEntry.Fed fed, int x, int y) {
        Sprites.icon(16, FOOD_V, x, y);
        if (fed == HerdEntry.Fed.HAND) {
            Sprites.icon(FOOD_FULL_U, FOOD_V, x, y);
        } else if (fed == HerdEntry.Fed.FEEDER) {
            Sprites.icon(FOOD_HALF_U, FOOD_V, x, y);
        }
    }

    private static String fedKey(HerdEntry.Fed fed) {
        return fed == HerdEntry.Fed.NOT_FED ? "gui.barnyard_romance.herd_book.not_fed_today" : "gui.barnyard_romance.herd_book.fed_today";
    }

    private void drawAnimal(HerdEntry entry, int x, int mouseX, int mouseY) {
        List<Integer> leaves = leaves(entry);
        this.leaf = Math.max(0, Math.min(this.leaf, leaves.size() - 1));
        int y = top() + ANIMAL_TOP;
        int right = x + TEXT_WIDTH;
        int counterWidth = 0;
        if (leaves.size() > 1) {
            String counter = I18n.format("gui.barnyard_romance.herd_book.page", this.leaf + 1, leaves.size());
            counterWidth = this.fontRenderer.getStringWidth(counter) + 4;
            this.fontRenderer.drawString(counter, right - counterWidth + 4, y + 2, MUTED);
        }
        int from = 0;
        for (int i = 0; i < this.leaf; i++) {
            from += leaves.get(i);
        }
        List<HerdBookLayout.Folded<HerdEntry.Line>> status = statusLines(entry);
        this.fontRenderer.drawString(entry.female() ? FEMALE_MARK : MALE_MARK, x, y + 2, entry.female() ? FEMALE : MALE);
        this.fontRenderer.drawString(fit(this.names.get(entry.id()), right - counterWidth - x - 8), x + 8, y + 2, entry.alive() ? INK : MUTED);
        int subtitleY = y + 12;
        if (this.leaf == 0) {
            for (HerdEntry.Line line : entry.lines()) {
                if (line.kind() == StatKind.SIZE) {
                    for (String part : this.fontRenderer.listFormattedStringToWidth(line.text().getFormattedText(), right - x)) {
                        this.fontRenderer.drawString(part, x, subtitleY, MUTED);
                        subtitleY += LINE;
                    }
                }
            }
        }
        y = subtitleY - 1 + CARD_GAP;
        Gui.drawRect(x, y, right, y + 1, RULE);
        y += RULE_GAP;
        int end = Math.min(status.size(), from + leaves.get(this.leaf));
        for (HerdBookLayout.Folded<HerdEntry.Line> row : status.subList(Math.min(from, end), end)) {
            y += drawPageLine(entry, row, x, y);
        }
        if (this.leaf == leaves.size() - 1) {
            drawFamily(entry, x, y + 2);
        }
        drawAnimalButtons(entry, mouseX, mouseY);
    }

    // The rows under the card's rule: everything but the size, which is its subtitle. Details go in their row's tooltip.
    private static List<HerdBookLayout.Folded<HerdEntry.Line>> statusLines(HerdEntry entry) {
        List<HerdEntry.Line> lines = new ArrayList<>();
        for (HerdEntry.Line line : entry.lines()) {
            if (line.kind() != StatKind.SIZE) {
                lines.add(line);
            }
        }
        return HerdBookLayout.foldDetails(lines, line -> line.kind() == StatKind.DETAIL);
    }

    private List<Integer> leaves(HerdEntry entry) {
        int subtitle = 0;
        for (HerdEntry.Line line : entry.lines()) {
            if (line.kind() == StatKind.SIZE) {
                subtitle += this.fontRenderer.listFormattedStringToWidth(line.text().getFormattedText(), TEXT_WIDTH).size() * LINE;
            }
        }
        int cardBottom = ANIMAL_TOP + 12 + subtitle - 1 + CARD_GAP + RULE_GAP;
        int firstSpace = BUTTONS_Y - cardBottom;
        int space = BUTTONS_Y - (ANIMAL_TOP + 12 + 1 + RULE_GAP);
        int familyHeight = HerdBookLayout.familyHeight(!youngOf(entry).isEmpty(), false, STATUS_LINE, ICON, LINK_LINE);
        List<Integer> heights = new ArrayList<>();
        for (HerdBookLayout.Folded<HerdEntry.Line> row : statusLines(entry)) {
            heights.add(lineHeight(row.line()));
        }
        return HerdBookLayout.leaves(heights, firstSpace, space, familyHeight);
    }

    private List<HerdEntry> youngOf(HerdEntry entry) {
        List<HerdEntry> young = new ArrayList<>();
        for (HerdEntry other : this.entries.values()) {
            if (entry.id().equals(other.mother()) || entry.id().equals(other.father())) {
                young.add(other);
            }
        }
        young.sort(Comparator.comparing((HerdEntry child) -> this.names.get(child.id())).thenComparing(HerdEntry::id));
        return young;
    }

    private void drawFamily(HerdEntry entry, int x, int y) {
        int right = x + TEXT_WIDTH;
        String family = I18n.format("gui.barnyard_romance.herd_book.family");
        this.fontRenderer.drawString(family, x, y, HEADER);
        Gui.drawRect(x + this.fontRenderer.getStringWidth(family) + 3, y + 4, right, y + 5, RULE);
        y += STATUS_LINE + 1;
        String mother = I18n.format("gui.barnyard_romance.herd_book.mother");
        String father = I18n.format("gui.barnyard_romance.herd_book.father");
        String youngLabel = I18n.format("gui.barnyard_romance.herd_book.young");
        int valueX = x + Math.max(this.fontRenderer.getStringWidth(mother),
                Math.max(this.fontRenderer.getStringWidth(father), this.fontRenderer.getStringWidth(youngLabel))) + 4;
        drawParent(mother, entry.mother(), x, valueX, y);
        y += STATUS_LINE;
        drawParent(father, entry.father(), x, valueX, y);
        y += STATUS_LINE;
        List<HerdEntry> young = youngOf(entry);
        if (!young.isEmpty()) {
            this.fontRenderer.drawString(youngLabel, x, y, MUTED);
            drawYoungNames(young, x, y + LINK_LINE);
        }
    }

    private int lineHeight(HerdEntry.Line line) {
        if (isBarLine(line.kind())) {
            return STATUS_LINE;
        }
        int parts = this.fontRenderer.listFormattedStringToWidth(line.text().getFormattedText(), TEXT_WIDTH - ICON - 3).size();
        return (Math.max(1, parts) - 1) * LINE + STATUS_LINE;
    }

    private static boolean isBarLine(StatKind kind) {
        switch (kind) {
            case PREGNANT:
            case FAMILIARITY:
            case FERTILITY:
            case GROWTH:
            case WEIGHT:
            case HEALTH:
            case VIGOUR:
                return true;
            default:
                return false;
        }
    }

    // Draws one status row and returns the height it took. Hovering it shows its details; a bar's tooltip leads with
    // its words.
    private int drawPageLine(HerdEntry entry, HerdBookLayout.Folded<HerdEntry.Line> row, int x, int y) {
        HerdEntry.Line line = row.line();
        List<String> details = new ArrayList<>();
        for (HerdEntry.Line detail : row.details()) {
            details.add(detail.text().getFormattedText());
        }
        int iconY = y - 1;
        switch (line.kind()) {
            case FED:
                drawFood(entry.fed() == HerdEntry.Fed.FEEDER ? HerdEntry.Fed.FEEDER : HerdEntry.Fed.HAND, x, iconY);
                break;
            case NOT_FED:
                Sprites.icon(16, FOOD_V, x, iconY);
                break;
            case PREGNANT:
                pregnancyHeart(Math.round(line.fill() * 100.0F), x, iconY);
                break;
            case FAMILIARITY:
                Sprites.icon(HEART_U, 0, x, iconY);
                Sprites.icon(HEART_FULL_U, 0, x, iconY);
                break;
            case EGGS:
                Sprites.draw(entry.eggs() == null ? StatIcons.EGG : eggIcon(entry.eggs()), x, iconY, ICON, ICON);
                break;
            case MILK:
                Sprites.draw(entry.milkReady() ? StatIcons.of(StatKind.MILK) : Sprites.of("herd_book/milk_empty"), x, iconY, ICON, ICON);
                break;
            case SHEAR:
                Sprites.draw(shearIcon(entry), x, iconY, ICON, ICON);
                break;
            case GROWTH:
            case WEIGHT:
            case HEALTH:
            case BREEDING:
            case FERTILITY:
            case VIGOUR:
                ResourceLocation icon = StatIcons.of(line.kind());
                if (icon != null) {
                    Sprites.draw(icon, x, iconY, ICON, ICON);
                }
                break;
            default:
                break;
        }
        int textX = x + ICON + 3;
        int right = x + TEXT_WIDTH;
        String label = barLabel(line.kind());
        if (label != null) {
            this.fontRenderer.drawString(label, textX, y, INK);
            bar(textX + barLabelWidth() + 4, y + 1, right, line.fill(), StatIcons.barColor(line.kind()));
            List<String> tooltip = new ArrayList<>();
            tooltip.add(line.text().getFormattedText());
            tooltip.addAll(details);
            this.hits.add(new Hit(x, iconY, right, iconY + ICON, null, tooltip));
            return STATUS_LINE;
        }
        int lineY = y;
        boolean note = line.kind() == StatKind.NOTE || line.kind() == StatKind.DETAIL;
        for (String part : this.fontRenderer.listFormattedStringToWidth(line.text().getFormattedText(), right - textX)) {
            this.fontRenderer.drawString(part, textX, lineY, note ? MUTED : INK);
            lineY += LINE;
        }
        int height = lineHeight(line);
        if (!details.isEmpty()) {
            this.hits.add(new Hit(x, iconY, right, y + height - 1, null, details));
        }
        return height;
    }

    private static @Nullable String barLabel(StatKind kind) {
        switch (kind) {
            case PREGNANT:
                return I18n.format("gui.barnyard_romance.herd_book.pregnant_label");
            case FAMILIARITY:
                return I18n.format("gui.barnyard_romance.herd_book.familiar_label");
            case FERTILITY:
                return I18n.format("gui.barnyard_romance.herd_book.fertile_label");
            case GROWTH:
                return I18n.format("gui.barnyard_romance.inspector.growth");
            case WEIGHT:
                return I18n.format("gui.barnyard_romance.inspector.weight");
            case HEALTH:
                return I18n.format("gui.barnyard_romance.inspector.health");
            case VIGOUR:
                return I18n.format("gui.barnyard_romance.inspector.vigour");
            default:
                return null;
        }
    }

    // Every bar starts at the same place, past the longest label.
    private int barLabelWidth() {
        int width = 0;
        for (StatKind kind : Arrays.asList(StatKind.PREGNANT, StatKind.FAMILIARITY, StatKind.FERTILITY, StatKind.GROWTH, StatKind.WEIGHT,
                StatKind.HEALTH, StatKind.VIGOUR)) {
            width = Math.max(width, this.fontRenderer.getStringWidth(Objects.requireNonNull(barLabel(kind))));
        }
        return width;
    }

    // An ink-edged bar on the paper, filled from the left.
    private static void bar(int x0, int y, int x1, float fill, int color) {
        Gui.drawRect(x0, y, x1, y + BAR_HEIGHT, BAR_EDGE);
        Gui.drawRect(x0 + 1, y + 1, x1 - 1, y + BAR_HEIGHT - 1, BAR_EMPTY);
        int filled = Math.round(Math.max(0.0F, Math.min(1.0F, fill)) * (x1 - x0 - 2));
        if (filled > 0) {
            Gui.drawRect(x0 + 1, y + 1, x0 + 1 + filled, y + BAR_HEIGHT - 1, color);
        }
    }

    // A muted pink heart that brightens from the bottom as pregnancy progresses.
    private static void pregnancyHeart(int percent, int x, int y) {
        Sprites.draw(Sprites.of("herd_book/pregnant_base"), x, y, ICON, ICON);
        int filled = HerdBookLayout.filledRows(percent, ICON);
        if (filled > 0) {
            Sprites.drawBottom(StatIcons.PREGNANT, x, y, ICON, ICON, filled);
        }
    }

    // A link to a parent's page, or a faded "unknown" when the book doesn't know them.
    private void drawParent(String label, @Nullable UUID parent, int x, int valueX, int y) {
        this.fontRenderer.drawString(label, x, y, MUTED);
        if (parent != null && this.entries.containsKey(parent)) {
            link(fit(this.names.get(parent), x + TEXT_WIDTH - valueX), parent, valueX, y);
        } else {
            this.fontRenderer.drawString(I18n.format("gui.barnyard_romance.herd_book.unknown"), valueX, y, MUTED);
        }
    }

    // Young are listed by name, one per line.
    private void drawYoungNames(List<HerdEntry> young, int x, int y) {
        int linesLeft = Math.max(0, (top() + BUTTONS_Y - LINE - y) / LINK_LINE + 1);
        int shown = HerdBookLayout.youngShown(young.size(), linesLeft);
        for (HerdEntry child : young.subList(0, shown)) {
            link(fit(this.names.get(child.id()), TEXT_WIDTH - 8), child.id(), x + 8, y);
            y += LINK_LINE;
        }
        if (shown < young.size()) {
            this.fontRenderer.drawString(I18n.format("gui.barnyard_romance.herd_book.more", young.size() - shown), x + 8, y, MUTED);
        }
    }

    private void link(String name, UUID id, int x, int y) {
        HerdEntry target = this.entries.get(id);
        int color = target != null && target.alive() ? LINK : MUTED;
        this.fontRenderer.drawString(name, x, y, color);
        Gui.drawRect(x, y + 8, x + this.fontRenderer.getStringWidth(name), y + 9, color);
        this.hits.add(new Hit(x, y - 1, x + this.fontRenderer.getStringWidth(name), y + LINE, () -> showAnimal(id),
                Collections.<String>emptyList()));
    }

    // The return arrow between the page arrows goes back to the contents; the cross on the right removes the animal
    // from the book.
    private void drawAnimalButtons(HerdEntry entry, int mouseX, int mouseY) {
        int y = top() + BUTTONS_Y;
        int backX = left() + TEXT_X + RETURN_X;
        Hit back = new Hit(backX, y, backX + RETURN_WIDTH, y + RETURN_HEIGHT, () -> showContents(this.species, contentsPage(entry)),
                tip("gui.barnyard_romance.herd_book.back"));
        Sprites.draw(Sprites.of(back.contains(mouseX, mouseY) ? "herd_book/back_highlighted" : "herd_book/back"), backX, y, RETURN_WIDTH, RETURN_HEIGHT);
        this.hits.add(back);
        int removeX = left() + TEXT_X + TEXT_WIDTH - REMOVE_WIDTH;
        Hit remove = new Hit(removeX, y, removeX + REMOVE_WIDTH, y + REMOVE_HEIGHT, this::pressRemove, tip("gui.barnyard_romance.herd_book.remove"));
        boolean red = this.removeArmed || remove.contains(mouseX, mouseY);
        Sprites.draw(Sprites.of(red ? "herd_book/remove_highlighted" : "herd_book/remove"), removeX, y, REMOVE_WIDTH, REMOVE_HEIGHT);
        this.hits.add(remove);
        if (this.removeArmed) {
            String sure = I18n.format("gui.barnyard_romance.herd_book.sure");
            int sureX = removeX - 2 - this.fontRenderer.getStringWidth(sure);
            this.fontRenderer.drawString(sure, sureX, y + 3, HUNGRY);
            this.hits.add(new Hit(sureX, y, removeX, y + REMOVE_HEIGHT, this::pressRemove, tip("gui.barnyard_romance.herd_book.remove")));
        }
    }

    // A speckled egg for fertilized eggs tomorrow, a plain one for plain eggs, and a black one for none.
    private static ResourceLocation eggIcon(EggOutlook.Kind eggs) {
        switch (eggs) {
            case FERTILIZED:
                return Sprites.of("herd_book/egg_fertilized");
            case PLAIN:
                return StatIcons.EGG;
            default:
                return Sprites.of("herd_book/egg_none");
        }
    }

    private static ResourceLocation shearIcon(HerdEntry entry) {
        return entry.shear() == ShearState.READY ? StatIcons.of(StatKind.SHEAR) : Sprites.of("herd_book/shears_empty");
    }

    // The shear row's own words, so a mooshroom's icon says it turns it into a cow like its page does.
    private static String shearTip(HerdEntry entry) {
        for (HerdEntry.Line line : entry.lines()) {
            if (line.kind() == StatKind.SHEAR) {
                return line.text().getFormattedText();
            }
        }
        switch (entry.shear()) {
            case SHEARED_TODAY:
                return I18n.format("gui.barnyard_romance.herd_book.sheared_today");
            case REGROWING:
                return I18n.format("gui.barnyard_romance.herd_book.wool_regrowing");
            default:
                return I18n.format("gui.barnyard_romance.herd_book.shear_ready");
        }
    }

    private int contentsPage(HerdEntry entry) {
        return entry.alive() ? HerdBookLayout.pageOf(contents(), entry.id()) : 0;
    }

    // The title is cut short where it would run into the page number.
    private void page(String title, int pages) {
        int titleWidth = TEXT_WIDTH;
        if (pages > 1) {
            String number = I18n.format("gui.barnyard_romance.herd_book.page", this.page + 1, pages);
            this.fontRenderer.drawString(number, left() + TEXT_X + TEXT_WIDTH - this.fontRenderer.getStringWidth(number), top() + 16, MUTED);
            titleWidth -= this.fontRenderer.getStringWidth(number) + 4;
        }
        this.fontRenderer.drawString(fit(title, titleWidth), left() + TEXT_X, top() + 16, HEADER);
    }

    private static List<String> tip(String key) {
        return Collections.singletonList(I18n.format(key));
    }

    private String fit(@Nullable String text, int width) {
        String shown = text == null ? "" : text;
        if (this.fontRenderer.getStringWidth(shown) <= width) {
            return shown;
        }
        return this.fontRenderer.trimStringToWidth(shown, Math.max(0, width - this.fontRenderer.getStringWidth("…"))) + "…";
    }

    private String bookmarkName(String species) {
        return this.bookmarkNames.containsKey(species) ? this.bookmarkNames.get(species) : speciesName(species);
    }

    // An animal's species as 1.12.2 names it; its cat is the ocelot.
    public static String speciesName(String species) {
        String id = "minecraft:cat".equals(species) ? "minecraft:ocelot" : species;
        String name = EntityList.getTranslationName(new ResourceLocation(id));
        return name == null ? species : I18n.format("entity." + name + ".name");
    }

    private int left() {
        return (this.width - SIZE) / 2;
    }

    private int top() {
        return 2;
    }

    // The vanilla book's page arrows, from the book texture.
    private static final class PageButton extends GuiButton {
        private final boolean forward;

        PageButton(int id, int x, int y, boolean forward) {
            super(id, x, y, 23, 13, "");
            this.forward = forward;
        }

        @Override
        public void drawButton(Minecraft minecraft, int mouseX, int mouseY, float partialTicks) {
            if (!this.visible) {
                return;
            }
            boolean hovered = mouseX >= this.x && mouseY >= this.y && mouseX < this.x + this.width && mouseY < this.y + this.height;
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            minecraft.getTextureManager().bindTexture(BOOK);
            drawTexturedModalRect(this.x, this.y, hovered ? 23 : 0, this.forward ? 192 : 205, 23, 13);
        }
    }
}
