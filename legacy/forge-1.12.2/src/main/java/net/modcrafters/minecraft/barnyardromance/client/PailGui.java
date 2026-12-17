package net.modcrafters.minecraft.barnyardromance.client;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.modcrafters.minecraft.barnyardromance.pail.PailContainer;
import net.modcrafters.minecraft.barnyardromance.pail.PailItem;
import net.modcrafters.minecraft.barnyardromance.pail.PailLayout;

// The pail window, as the newer versions' PailScreen: what the pail holds, the bucket slot and the Pour out button above
// the player's inventory. It is cut from vanilla's chest: its title bar, stretched to make room, one slot frame from its
// rows, and its inventory part.
public class PailGui extends GuiContainer {
    private static final ResourceLocation BACKGROUND = new ResourceLocation("textures/gui/container/generic_54.png");
    // The chest texture's title bar; the plain rows inside it that stretch it; its first slot frame; where its
    // inventory part starts.
    private static final int TITLE_BAR = 17;
    private static final int PLAIN_V = 4;
    private static final int PLAIN_ROWS = 13;
    private static final int SLOT_U = 7;
    private static final int SLOT_V = 17;
    private static final int INVENTORY_V = 126;
    private static final int TEXT = 0x404040;

    private final PailContainer pail;
    private GuiButton pourOut;

    public PailGui(PailContainer pail) {
        super(pail);
        this.pail = pail;
        this.xSize = PailLayout.WIDTH;
        this.ySize = PailLayout.HEIGHT;
    }

    @Override
    public void initGui() {
        super.initGui();
        pourOut = addButton(new GuiButton(PailContainer.POUR_OUT, guiLeft + PailLayout.BUTTON_X, guiTop + PailLayout.BUTTON_Y,
                PailLayout.BUTTON_WIDTH, PailLayout.BUTTON_HEIGHT, I18n.format("gui.barnyard_romance.pail.pour_out")));
        updateButton();
    }

    // Nothing to pour from an empty pail.
    @Override
    public void updateScreen() {
        super.updateScreen();
        updateButton();
    }

    private void updateButton() {
        pourOut.enabled = !PailItem.contents(pail.pail()).isEmpty();
    }

    // The client empties its copy straight away, as the server will.
    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == PailContainer.POUR_OUT && pail.enchantItem(mc.player, PailContainer.POUR_OUT)) {
            mc.playerController.sendEnchantPacket(pail.windowId, PailContainer.POUR_OUT);
        }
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
        drawTexturedModalRect(guiLeft, guiTop, 0, 0, xSize, TITLE_BAR);
        for (int y = TITLE_BAR; y < PailLayout.TOP; y += PLAIN_ROWS) {
            drawTexturedModalRect(guiLeft, guiTop + y, 0, PLAIN_V, xSize, Math.min(PLAIN_ROWS, PailLayout.TOP - y));
        }
        drawTexturedModalRect(guiLeft + PailLayout.SLOT_X - 1, guiTop + PailLayout.SLOT_Y - 1, SLOT_U, SLOT_V, 18, 18);
        drawTexturedModalRect(guiLeft, guiTop + PailLayout.TOP, 0, INVENTORY_V, xSize, 96);
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        ItemStack held = pail.pail();
        if (!(held.getItem() instanceof PailItem)) {
            return;
        }
        fontRenderer.drawString(held.getDisplayName(), 8, 6, TEXT);
        fontRenderer.drawString(((PailItem) held.getItem()).contentsLine(held), 8, PailLayout.LINE_Y, TEXT);
        fontRenderer.drawString(mc.player.inventory.getDisplayName().getUnformattedText(), 8, PailLayout.TOP + 3, TEXT);
    }
}
