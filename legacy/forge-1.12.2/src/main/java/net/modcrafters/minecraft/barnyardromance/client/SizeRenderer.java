package net.modcrafters.minecraft.barnyardromance.client;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.modcrafters.minecraft.barnyardromance.core.data.AnimalDataCapability;
import org.jspecify.annotations.Nullable;

// Draws a grown animal at its applied scale, standing on the same spot: 1.12.2 has no scale attribute, so the model is
// scaled around its feet for the length of its own render. Pre runs last, so a render another mod cancels is never
// scaled, and the matching Post undoes it.
public final class SizeRenderer {
    private static @Nullable EntityLivingBase scaled;

    private SizeRenderer() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void before(RenderLivingEvent.Pre<EntityLivingBase> event) {
        if (!(event.getEntity() instanceof EntityAnimal) || scaled != null) {
            return;
        }
        EntityAnimal animal = (EntityAnimal) event.getEntity();
        float scale = animal.isChild() ? 1.0F : (float) AnimalDataCapability.get(animal).appliedScale();
        if (scale == 1.0F) {
            return;
        }
        GlStateManager.pushMatrix();
        GlStateManager.translate(event.getX(), event.getY(), event.getZ());
        GlStateManager.scale(scale, scale, scale);
        GlStateManager.translate(-event.getX(), -event.getY(), -event.getZ());
        scaled = animal;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void after(RenderLivingEvent.Post<EntityLivingBase> event) {
        if (scaled != null && event.getEntity() == scaled) {
            GlStateManager.popMatrix();
            scaled = null;
        }
    }
}
