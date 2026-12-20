package net.modcrafters.minecraft.barnyardromance.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.RayTraceResult;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.modcrafters.minecraft.barnyardromance.core.Constants;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.api.Sex;
import net.modcrafters.minecraft.barnyardromance.core.animal.SizeClasses;
import net.modcrafters.minecraft.barnyardromance.core.animal.SizeRanges;
import net.modcrafters.minecraft.barnyardromance.core.config.SizeSettings;
import net.modcrafters.minecraft.barnyardromance.core.animal.Species;
import net.modcrafters.minecraft.barnyardromance.core.data.Tracked;
import net.modcrafters.minecraft.barnyardromance.familiarity.Familiarity;
import net.modcrafters.minecraft.barnyardromance.familiarity.FamiliarityState;
import net.modcrafters.minecraft.barnyardromance.stats.LiveSubject;
import net.modcrafters.minecraft.barnyardromance.stats.StatSheet;
import net.modcrafters.minecraft.barnyardromance.stats.api.AnimalFacts;
import net.modcrafters.minecraft.barnyardromance.stats.api.StatKind;
import net.modcrafters.minecraft.barnyardromance.stats.api.StatLine;
import net.modcrafters.minecraft.hearthlib.text.TextComponents;
import net.modcrafters.minecraft.hearthlib.world.WorldClock;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static net.modcrafters.minecraft.barnyardromance.familiarity.FamiliaritySlices.CARE;

// The card over the animal under the crosshair, as on the newer versions: a short card (portrait, familiarity, the
// day's feeding and health), or, while sneaking, the whole stat sheet. The card sits over the animal's head: the
// world's matrices are kept from the last world render to find that point on the screen.
public final class AnimalCards {
    private static final int GOLD = 0xFFE0B15A;
    private static final int GOLD_LIGHT = 0xFFFFE3A1;
    private static final int GOLD_DARK = 0xFF8A5A22;
    private static final int WOOD = 0xFF3C2415;
    private static final int GRAIN = 0xFF2A180E;
    private static final int TRACK = 0xFF140E09;
    private static final int NAME = 0xFFFFE08A;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int FEMALE = 0xFFF27BB0;
    private static final int MALE = 0xFF7EB6F2;
    private static final int FAMILIAR = 0xFFE07A6A;
    private static final int FEED = 0xFF8FCB6B;
    private static final int NOTE = 0xFFC9B38A;
    private static final String FEMALE_MARK = "♀";
    private static final String MALE_MARK = "♂";
    private static final String[] TRUST_HEART = {
            ".##.##.",
            "#######",
            ".#####.",
            "..###..",
            "...#..."
    };
    private static final String[] FEED_MARK = {
            "#..#..#",
            ".#.#.#.",
            "..#.#..",
            "...#...",
            "...#...",
            "..###.."
    };

    private static final FloatBuffer MODELVIEW = BufferUtils.createFloatBuffer(16);
    private static final FloatBuffer PROJECTION = BufferUtils.createFloatBuffer(16);
    private static boolean captured;

    private AnimalCards() {
    }

    // At the end of the world render the matrices are the camera's, with the camera at the origin.
    @SubscribeEvent
    public static void worldRendered(RenderWorldLastEvent event) {
        MODELVIEW.clear();
        PROJECTION.clear();
        GlStateManager.getFloat(GL11.GL_MODELVIEW_MATRIX, MODELVIEW);
        GlStateManager.getFloat(GL11.GL_PROJECTION_MATRIX, PROJECTION);
        captured = true;
    }

    @SubscribeEvent
    public static void overlay(RenderGameOverlayEvent.Post event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL) {
            return;
        }
        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft.player == null || minecraft.world == null || minecraft.currentScreen != null || minecraft.gameSettings.hideGUI) {
            return;
        }
        RayTraceResult hit = minecraft.objectMouseOver;
        if (hit == null || hit.typeOfHit != RayTraceResult.Type.ENTITY || !(hit.entityHit instanceof EntityAnimal)) {
            return;
        }
        EntityAnimal animal = (EntityAnimal) hit.entityHit;
        try {
            draw(minecraft, animal, event.getResolution(), event.getPartialTicks());
        } catch (RuntimeException exception) {
            Constants.LOG.warn("Failed to draw the card for a {}", Species.id(animal), exception);
        }
    }

    private static void draw(Minecraft minecraft, EntityAnimal animal, ScaledResolution screen, float partialTicks) {
        Optional<AnimalTraits> traits = Tracked.traits(animal);
        if (!traits.isPresent()) {
            return;
        }
        int width = screen.getScaledWidth();
        int height = screen.getScaledHeight();
        ScreenPoint anchor = anchor(minecraft, animal, partialTicks, width, height);
        SizeSettings size = SizeRanges.rangeOf(traits.get(), Species.id(animal));
        GlStateManager.pushMatrix();
        GlStateManager.translate(0.0F, 0.0F, 300.0F);
        try {
            if (minecraft.gameSettings.keyBindSneak.isKeyDown()) {
                Optional<AnimalFacts> facts = LiveSubject.facts(animal);
                if (facts.isPresent()) {
                    statCard(minecraft.fontRenderer, animal, traits.get(), StatSheet.lines(facts.get()), size, anchor, width, height);
                    return;
                }
            }
            herdCard(minecraft, animal, traits.get(), size, anchor, width, height);
        } finally {
            GlStateManager.popMatrix();
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        }
    }

    // Over the animal's head, or by the crosshair when that point is off the screen or nothing was captured yet.
    private static ScreenPoint anchor(Minecraft minecraft, EntityAnimal animal, float partialTicks, int width, int height) {
        ScreenPoint crosshair = new ScreenPoint(width / 2 + 8, height / 2 + 8);
        Entity viewer = minecraft.getRenderViewEntity();
        if (!captured || viewer == null) {
            return crosshair;
        }
        double cameraX = viewer.lastTickPosX + (viewer.posX - viewer.lastTickPosX) * partialTicks;
        double cameraY = viewer.lastTickPosY + (viewer.posY - viewer.lastTickPosY) * partialTicks;
        double cameraZ = viewer.lastTickPosZ + (viewer.posZ - viewer.lastTickPosZ) * partialTicks;
        double x = animal.lastTickPosX + (animal.posX - animal.lastTickPosX) * partialTicks - cameraX;
        double y = animal.lastTickPosY + (animal.posY - animal.lastTickPosY) * partialTicks + animal.height + 0.3 - cameraY;
        double z = animal.lastTickPosZ + (animal.posZ - animal.lastTickPosZ) * partialTicks - cameraZ;
        float[] eye = transform(MODELVIEW, new float[]{(float) x, (float) y, (float) z, 1.0F});
        float[] clip = transform(PROJECTION, eye);
        return ClipProjection.toScreen(clip[0], clip[1], clip[3], width, height).orElse(crosshair);
    }

    // OpenGL keeps matrices column by column.
    private static float[] transform(FloatBuffer matrix, float[] vector) {
        float[] out = new float[4];
        for (int row = 0; row < 4; row++) {
            float sum = 0.0F;
            for (int column = 0; column < 4; column++) {
                sum += matrix.get(column * 4 + row) * vector[column];
            }
            out[row] = sum;
        }
        return out;
    }

    private static void herdCard(Minecraft minecraft, EntityAnimal animal, AnimalTraits traits, SizeSettings size, ScreenPoint anchor,
                                 int screenWidth, int screenHeight) {
        FontRenderer font = minecraft.fontRenderer;
        String sign = traits.sex() == Sex.FEMALE ? FEMALE_MARK : MALE_MARK;
        String letter = SizeClasses.of(traits.sex(), traits.scale(), size).name();
        String name = animal.getName();
        int titleWidth = font.getStringWidth(sign) + 3 + font.getStringWidth(letter) + 4 + font.getStringWidth(name);
        int barRow = 8 + 3 + HerdCardLayout.BAR_WIDTH;
        int heartCount = HerdCardLayout.hearts(animal.getMaxHealth());
        int heartRow = Math.min(heartCount, HerdCardLayout.HEARTS_PER_ROW) * HerdCardLayout.HEART_STEP + 1;
        int rows = HerdCardLayout.heartRows(heartCount);
        int cardWidth = HerdCardLayout.width(titleWidth, barRow, heartRow);
        int cardHeight = HerdCardLayout.height(rows);
        ScreenPoint origin = TooltipPlacement.place(anchor.x(), anchor.y(), cardWidth, cardHeight, screenWidth, screenHeight);
        int x = origin.x();
        int y = origin.y();
        frame(x, y, cardWidth, cardHeight);
        portrait(animal, x + HerdCardLayout.PAD, y + HerdCardLayout.PAD);
        int textX = HerdCardLayout.textX(x);
        int textY = y + HerdCardLayout.PAD;
        font.drawStringWithShadow(sign, textX, textY, traits.sex() == Sex.FEMALE ? FEMALE : MALE);
        int letterX = textX + font.getStringWidth(sign) + 3;
        font.drawStringWithShadow(letter, letterX, textY, NAME);
        font.drawStringWithShadow(name, letterX + font.getStringWidth(letter) + 4, textY, WHITE);
        int rowY = textY + 12;
        FamiliarityState care = traits.get(CARE);
        mark(textX, rowY + 1, TRUST_HEART, FAMILIAR);
        bar(textX + 11, rowY + 2, HerdCardLayout.BAR_WIDTH, 6, care.familiarity(), FAMILIAR);
        rowY += 12;
        mark(textX, rowY, FEED_MARK, FEED);
        bar(textX + 11, rowY + 1, HerdCardLayout.BAR_WIDTH, 6, Familiarity.feedReady(care.lastFedTick(), WorldClock.overworld(animal.world)), FEED);
        int heartsY = y + cardHeight - HerdCardLayout.PAD - rows * 10;
        hearts(x + HerdCardLayout.PAD, heartsY, animal.getHealth(), animal.getMaxHealth());
    }

    private static final class Row {
        final StatKind kind;
        final String text;
        final double fill;
        final boolean bar;
        final int width;

        Row(StatKind kind, String text, double fill, boolean bar, int width) {
            this.kind = kind;
            this.text = text;
            this.fill = fill;
            this.bar = bar;
            this.width = width;
        }
    }

    // The short card grown into the whole stat sheet: one row per line, with its icon, its words and, for the kinds
    // that have one, a bar.
    private static void statCard(FontRenderer font, EntityAnimal animal, AnimalTraits traits, List<StatLine> lines, SizeSettings size,
                                 ScreenPoint anchor, int screenWidth, int screenHeight) {
        String sign = traits.sex() == Sex.FEMALE ? FEMALE_MARK : MALE_MARK;
        String letter = SizeClasses.of(traits.sex(), traits.scale(), size).name();
        String name = fit(font, animal.getName(), StatCardLayout.nameBudget(font.getStringWidth(sign), font.getStringWidth(letter)));
        int titleWidth = font.getStringWidth(sign) + StatCardLayout.GAP + font.getStringWidth(letter) + StatCardLayout.TITLE_GAP
                + font.getStringWidth(name);
        String subtitle = null;
        List<Row> rows = new ArrayList<>();
        for (StatLine line : lines) {
            String words = TextComponents.of(line.text()).getFormattedText();
            if (line.kind() == StatKind.SIZE) {
                subtitle = fit(font, words, StatCardLayout.MAX_WIDTH - StatCardLayout.PAD * 2);
                continue;
            }
            boolean bar = StatIcons.hasBar(line.kind());
            String shown = fit(font, words, StatCardLayout.textBudget(bar));
            int width = StatCardLayout.ICON + StatCardLayout.GAP + font.getStringWidth(shown) + (bar ? StatCardLayout.GAP + StatCardLayout.BAR : 0);
            rows.add(new Row(line.kind(), shown, line.fill(), bar, width));
        }
        List<Integer> widths = new ArrayList<>();
        for (Row row : rows) {
            widths.add(row.width);
        }
        if (subtitle != null) {
            widths.add(font.getStringWidth(subtitle));
        }
        int cardWidth = StatCardLayout.width(titleWidth, widths);
        int cardHeight = StatCardLayout.height(rows.size() + (subtitle == null ? 0 : 1));
        ScreenPoint origin = TooltipPlacement.place(anchor.x(), anchor.y(), cardWidth, cardHeight, screenWidth, screenHeight);
        int x = origin.x();
        int y = origin.y();
        frame(x, y, cardWidth, cardHeight);
        int left = x + StatCardLayout.PAD;
        int right = x + cardWidth - StatCardLayout.PAD;
        int rowY = y + StatCardLayout.PAD;
        font.drawStringWithShadow(sign, left, rowY, traits.sex() == Sex.FEMALE ? FEMALE : MALE);
        int letterX = left + font.getStringWidth(sign) + StatCardLayout.GAP;
        font.drawStringWithShadow(letter, letterX, rowY, NAME);
        font.drawStringWithShadow(name, letterX + font.getStringWidth(letter) + StatCardLayout.TITLE_GAP, rowY, WHITE);
        rowY += StatCardLayout.TITLE;
        if (subtitle != null) {
            font.drawStringWithShadow(subtitle, left, rowY, NAME);
            rowY += StatCardLayout.LINE;
        }
        for (Row row : rows) {
            ResourceLocation icon = StatIcons.of(row.kind);
            if (icon != null) {
                Sprites.draw(icon, left, rowY - 1, StatCardLayout.ICON, StatCardLayout.ICON);
            }
            int color = row.kind == StatKind.NOTE || row.kind == StatKind.DETAIL ? NOTE : WHITE;
            font.drawStringWithShadow(row.text, left + StatCardLayout.ICON + StatCardLayout.GAP, rowY, color);
            if (row.bar) {
                bar(right - StatCardLayout.BAR, rowY + 1, StatCardLayout.BAR, 6, row.fill, StatIcons.barColor(row.kind));
            }
            rowY += StatCardLayout.LINE;
        }
    }

    private static void hearts(int x, int y, float health, float maxHealth) {
        int count = HerdCardLayout.hearts(maxHealth);
        for (int i = 0; i < count; i++) {
            int hx = x + (i % HerdCardLayout.HEARTS_PER_ROW) * HerdCardLayout.HEART_STEP;
            int hy = y + (i / HerdCardLayout.HEARTS_PER_ROW) * 10;
            Sprites.icon(16, 0, hx, hy);
            float remaining = health - i * 2.0F;
            if (remaining >= 2.0F) {
                Sprites.icon(52, 0, hx, hy);
            } else if (remaining >= 1.0F) {
                Sprites.icon(61, 0, hx, hy);
            }
        }
    }

    private static void frame(int x, int y, int width, int height) {
        Gui.drawRect(x, y, x + width, y + height, GOLD_DARK);
        Gui.drawRect(x + 1, y + 1, x + width - 1, y + height - 1, GOLD);
        Gui.drawRect(x + 2, y + 2, x + width - 2, y + 3, GOLD_LIGHT);
        Gui.drawRect(x + 2, y + 2, x + 3, y + height - 2, GOLD_LIGHT);
        Gui.drawRect(x + 3, y + 3, x + width - 3, y + height - 3, WOOD);
        for (int row = y + 6; row < y + height - 4; row += 4) {
            Gui.drawRect(x + 4, row, x + width - 4, row + 1, GRAIN);
        }
    }

    private static void portrait(EntityAnimal animal, int x, int y) {
        int size = HerdCardLayout.PORTRAIT;
        Gui.drawRect(x, y, x + size, y + size, GOLD_DARK);
        Gui.drawRect(x + 1, y + 1, x + size - 1, y + size - 1, GOLD);
        Gui.drawRect(x + 2, y + 2, x + size - 2, y + size - 2, 0xFF1A100A);
        float body = Math.max(Math.max(animal.height, animal.width), 0.5F);
        int scale = Math.max(6, Math.round((size - 6) / body));
        ScaledResolution screen = new ScaledResolution(Minecraft.getMinecraft());
        int factor = screen.getScaleFactor();
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor((x + 2) * factor, (screen.getScaledHeight() - (y + size - 2)) * factor, (size - 4) * factor, (size - 4) * factor);
        try {
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            GuiInventory.drawEntityOnScreen(x + size / 2, y + size - 4, scale, -40.0F, -10.0F, animal);
        } catch (RuntimeException ignored) {
            // A modded renderer that cannot draw in a GUI leaves the empty frame.
        } finally {
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
            GlStateManager.disableLighting();
            GlStateManager.enableBlend();
        }
    }

    private static void bar(int x, int y, int width, int height, double fill, int color) {
        Gui.drawRect(x, y, x + width, y + height, TRACK);
        int filled = (int) Math.round(Math.max(0.0, Math.min(1.0, fill)) * (width - 2));
        if (filled > 0) {
            Gui.drawRect(x + 1, y + 1, x + 1 + filled, y + height - 1, color);
        }
    }

    private static void mark(int x, int y, String[] rows, int color) {
        for (int row = 0; row < rows.length; row++) {
            String line = rows[row];
            for (int column = 0; column < line.length(); column++) {
                if (line.charAt(column) == '#') {
                    Gui.drawRect(x + column, y + row, x + column + 1, y + row + 1, color);
                }
            }
        }
    }

    private static String fit(FontRenderer font, String text, int width) {
        if (font.getStringWidth(text) <= width) {
            return text;
        }
        return font.trimStringToWidth(text, Math.max(0, width - font.getStringWidth("…"))) + "…";
    }
}
