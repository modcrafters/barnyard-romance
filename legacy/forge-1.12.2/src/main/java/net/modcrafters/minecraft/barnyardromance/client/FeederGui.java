package net.modcrafters.minecraft.barnyardromance.client;

import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.util.ResourceLocation;
import net.modcrafters.minecraft.barnyardromance.feed.FeederContainer;
import net.modcrafters.minecraft.barnyardromance.feed.FeederTile;

// A feeding block's window, as the newer versions' FeederScreen: vanilla's one-row chest, stretched by a strip of its
// title bar under the row to make room for how long the food lasts.
public class FeederGui extends GuiContainer {
    private static final ResourceLocation BACKGROUND = new ResourceLocation("textures/gui/container/generic_54.png");
    // The chest texture's title bar and one row; a plain stretch of the title bar; where its inventory part starts.
    private static final int TOP = 17 + 18;
    private static final int PLAIN_V = 4;
    private static final int INVENTORY_V = 126;
    private static final int TEXT = 0x404040;
    private final FeederContainer feeder;
    private final FeederTile tile;
    private final InventoryPlayer inventory;

    public FeederGui(InventoryPlayer inventory, FeederTile tile) {
        this(new FeederContainer(inventory, tile), inventory, tile);
    }

    private FeederGui(FeederContainer feeder, InventoryPlayer inventory, FeederTile tile) {
        super(feeder);
        this.feeder = feeder;
        this.tile = tile;
        this.inventory = inventory;
        this.xSize = FeederContainer.WIDTH;
        this.ySize = FeederContainer.HEIGHT;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        super.drawScreen(mouseX, mouseY, partialTicks);
        renderHoveredToolTip(mouseX, mouseY);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        mc.getTextureManager().bindTexture(BACKGROUND);
        drawTexturedModalRect(guiLeft, guiTop, 0, 0, xSize, TOP);
        drawTexturedModalRect(guiLeft, guiTop + TOP, 0, PLAIN_V, xSize, FeederContainer.EXTRA);
        drawTexturedModalRect(guiLeft, guiTop + TOP + FeederContainer.EXTRA, 0, INVENTORY_V, xSize, 96);
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        fontRenderer.drawString(I18n.format(tile.getName()), 8, 6, TEXT);
        fontRenderer.drawString(line(), 8, FeederContainer.LINE_Y, TEXT);
        fontRenderer.drawString(inventory.getDisplayName().getUnformattedText(), 8, ySize - 96 + 2, TEXT);
    }

    private String line() {
        if (feeder.food() == 0) {
            return I18n.format("gui.barnyard_romance.feeder.empty");
        }
        return I18n.format("gui.barnyard_romance.feeder.days", feeder.days(), feeder.animals());
    }
}
