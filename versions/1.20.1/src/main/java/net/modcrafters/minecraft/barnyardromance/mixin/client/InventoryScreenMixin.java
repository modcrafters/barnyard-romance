package net.modcrafters.minecraft.barnyardromance.mixin.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.LivingEntity;
import net.modcrafters.minecraft.barnyardromance.core.animal.BodyScale;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 1.20.1 only: 1.21.1's inventory screens divide by the entity's scale, so a big horse still fits its own inventory
// screen. Done here, before the rotation, against EntityRenderDispatcherMixin's scale.
@Mixin(InventoryScreen.class)
public class InventoryScreenMixin {
    @Inject(
            method = "renderEntityInInventory",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;mulPose(Lorg/joml/Quaternionf;)V", ordinal = 0)
    )
    private static void barnyardromance$fitAtSize(GuiGraphics graphics, int x, int y, int size, Quaternionf pose, Quaternionf camera,
                                                  LivingEntity entity, CallbackInfo ci) {
        float scale = BodyScale.drawn(entity);
        if (scale != 1.0f) {
            graphics.pose().scale(1.0f / scale, 1.0f / scale, 1.0f / scale);
        }
    }
}
