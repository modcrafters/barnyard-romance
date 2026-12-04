package net.modcrafters.minecraft.barnyardromance.client;

import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.modcrafters.minecraft.barnyardromance.core.Constants;
import net.modcrafters.minecraft.barnyardromance.eggs.NestingBoxContainer;
import net.modcrafters.minecraft.barnyardromance.eggs.NestingBoxLayout;
import net.modcrafters.minecraft.barnyardromance.eggs.NestingBoxTile;
import net.modcrafters.minecraft.barnyardromance.eggs.WildEggs;

// The nesting box window, as the newer versions' NestingBoxScreen. Each nest is a straw bowl: the back of the bowl is in
// the background, the egg is drawn over it, and the front rim goes over the egg, so the egg sits in the straw. A
// fertilized egg's countdown is written under its nest.
public class NestingBoxGui extends GuiContainer {
    private static final ResourceLocation BACKGROUND = new ResourceLocation(Constants.MOD_ID, "textures/gui/container/nesting_box.png");
    private static final ResourceLocation NEST_FRONT = new ResourceLocation(Constants.MOD_ID, "textures/gui/sprites/nesting_box/nest_front.png");
    private static final ResourceLocation HEN = new ResourceLocation(Constants.MOD_ID, "textures/gui/sprites/nesting_box/hen.png");
    private static final int TEXT = 0x404040;
    private static final int COUNT = 0xFFFFFF;

    private final NestingBoxContainer box;
    private final InventoryPlayer inventory;

    public NestingBoxGui(InventoryPlayer inventory, NestingBoxTile tile) {
        this(new NestingBoxContainer(inventory, tile), inventory);
    }

    private NestingBoxGui(NestingBoxContainer box, InventoryPlayer inventory) {
        super(box);
        this.box = box;
        this.inventory = inventory;
        this.xSize = NestingBoxLayout.WIDTH;
        this.ySize = NestingBoxLayout.HEIGHT;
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
        drawModalRectWithCustomSizedTexture(guiLeft, guiTop, 0.0F, 0.0F, xSize, ySize, 256.0F, 256.0F);
    }

    // Drawn after the items, and in front of them: the sitting hen, the nests' front rims, then the counts the rims
    // cover and the countdowns.
    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        fontRenderer.drawString(I18n.format("container.barnyard_romance.nesting_box"), 8, 6, TEXT);
        fontRenderer.drawString(inventory.getDisplayName().getUnformattedText(), 8, NestingBoxLayout.INVENTORY_LABEL_Y, TEXT);
        GlStateManager.disableDepth();
        GlStateManager.enableBlend();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        for (int index = 0; index < NestingBoxTile.SLOTS; index++) {
            Slot slot = box.getSlot(index);
            if (index == box.sittingSlot()) {
                mc.getTextureManager().bindTexture(HEN);
                drawModalRectWithCustomSizedTexture(slot.xPos, slot.yPos, 0.0F, 0.0F, 16, 16, 16.0F, 16.0F);
            }
            mc.getTextureManager().bindTexture(NEST_FRONT);
            drawModalRectWithCustomSizedTexture(slot.xPos, slot.yPos, 0.0F, 0.0F, 16, 16, 16.0F, 16.0F);
        }
        for (int index = 0; index < NestingBoxTile.SLOTS; index++) {
            Slot slot = box.getSlot(index);
            ItemStack stack = slot.getStack();
            if (stack.getCount() > 1) {
                String count = Integer.toString(stack.getCount());
                fontRenderer.drawStringWithShadow(count, slot.xPos + 17 - fontRenderer.getStringWidth(count), slot.yPos + 9, COUNT);
            }
            WildEggs.remainingTicks(stack).ifPresent(ticks -> {
                String timer = NestingBoxLayout.timer(ticks);
                fontRenderer.drawString(timer, slot.xPos + 8 - fontRenderer.getStringWidth(timer) / 2, slot.yPos + 19, TEXT);
            });
        }
        GlStateManager.enableDepth();
    }
}
