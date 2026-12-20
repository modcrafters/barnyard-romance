package net.modcrafters.minecraft.barnyardromance.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.IResource;
import net.minecraft.util.ResourceLocation;
import net.modcrafters.minecraft.barnyardromance.core.Constants;

import java.io.DataInputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

// The newer versions' GUI sprites, drawn whole from their own PNGs (1.12.2 has no sprite atlas for the GUI), scaled to
// the size asked for. A sprite's size is read from its PNG once.
public final class Sprites {
    private static final Map<ResourceLocation, int[]> SIZES = new HashMap<>();
    public static final ResourceLocation ICONS = new ResourceLocation("textures/gui/icons.png");

    private Sprites() {
    }

    public static ResourceLocation of(String path) {
        return new ResourceLocation(Constants.MOD_ID, "textures/gui/sprites/" + path + ".png");
    }

    public static void draw(ResourceLocation sprite, int x, int y, int width, int height) {
        int[] size = size(sprite);
        bind(sprite);
        Gui.drawScaledCustomSizeModalRect(x, y, 0.0F, 0.0F, size[0], size[1], width, height, size[0], size[1]);
    }

    // The bottom rows of a sprite only, rows tall, as a bar filling from below.
    public static void drawBottom(ResourceLocation sprite, int x, int y, int width, int height, int rows) {
        int[] size = size(sprite);
        bind(sprite);
        float v = size[1] - rows * (size[1] / (float) height);
        Gui.drawScaledCustomSizeModalRect(x, y + height - rows, 0.0F, v, size[0], Math.round(rows * (size[1] / (float) height)), width, rows,
                size[0], size[1]);
    }

    // Stretched across: the left and right borders kept, the middle stretched, as the newer versions' nine-slice.
    public static void drawStretched(ResourceLocation sprite, int x, int y, int width, int height, int left, int right) {
        int[] size = size(sprite);
        bind(sprite);
        int middle = Math.max(0, width - left - right);
        Gui.drawScaledCustomSizeModalRect(x, y, 0.0F, 0.0F, left, size[1], left, height, size[0], size[1]);
        Gui.drawScaledCustomSizeModalRect(x + left, y, left, 0.0F, size[0] - left - right, size[1], middle, height, size[0], size[1]);
        Gui.drawScaledCustomSizeModalRect(x + left + middle, y, size[0] - right, 0.0F, right, size[1], right, height, size[0], size[1]);
    }

    // A 9x9 icon from vanilla's icons.png (hearts and hunger).
    public static void icon(int u, int v, int x, int y) {
        bind(ICONS);
        Gui.drawModalRectWithCustomSizedTexture(x, y, u, v, 9, 9, 256, 256);
    }

    private static void bind(ResourceLocation texture) {
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.enableBlend();
        Minecraft.getMinecraft().getTextureManager().bindTexture(texture);
    }

    private static int[] size(ResourceLocation sprite) {
        int[] known = SIZES.get(sprite);
        if (known != null) {
            return known;
        }
        int[] read = {16, 16};
        try (IResource resource = Minecraft.getMinecraft().getResourceManager().getResource(sprite);
             DataInputStream input = new DataInputStream(resource.getInputStream())) {
            input.skipBytes(16);
            read = new int[]{input.readInt(), input.readInt()};
        } catch (IOException missing) {
            Constants.LOG.warn("Couldn't read the size of {}", sprite);
        }
        SIZES.put(sprite, read);
        return read;
    }
}
