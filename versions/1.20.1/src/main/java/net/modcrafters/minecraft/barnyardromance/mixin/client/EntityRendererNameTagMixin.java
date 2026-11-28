package net.modcrafters.minecraft.barnyardromance.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.modcrafters.minecraft.barnyardromance.core.animal.BodyScale;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 1.20.1 only: the name tag goes at the sized hitbox's height + 0.5, which EntityRenderDispatcherMixin's scale would
// lift and enlarge a second time. Undone inside the tag's own push, so it sits and reads as on 1.21.1.
@Mixin(EntityRenderer.class)
public class EntityRendererNameTagMixin {
    @Inject(
            method = "renderNameTag",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", shift = At.Shift.AFTER, ordinal = 0)
    )
    private void barnyardromance$tagAtWorldSize(Entity entity, Component name, PoseStack poseStack, MultiBufferSource buffers, int light,
                                                CallbackInfo ci) {
        float scale = entity instanceof LivingEntity living ? BodyScale.drawn(living) : 1.0f;
        if (scale != 1.0f) {
            poseStack.scale(1.0f / scale, 1.0f / scale, 1.0f / scale);
        }
    }
}
