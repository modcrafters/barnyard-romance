package net.modcrafters.minecraft.barnyardromance.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.LevelReader;
import net.modcrafters.minecraft.barnyardromance.core.animal.BodyScale;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

// 1.20.1 only: its renderers never scale a body by its size (1.21.1's do it for the scale attribute), so each
// renderer's drawing is scaled here, from the feet, around the one call every entity's renderer goes through. That
// covers vanilla's renderers, GeckoLib's and any other mod's. Fire and the debug hitbox come after it, drawn from the
// real hitbox, which is already sized. The name tag, lead and upside-down flip, which a renderer places in world terms,
// undo it (EntityRendererNameTagMixin, MobRendererLeashMixin, LivingEntityRendererMixin).
@Mixin(EntityRenderDispatcher.class)
public class EntityRenderDispatcherMixin {
    @WrapOperation(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/entity/EntityRenderer;render(Lnet/minecraft/world/entity/Entity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"
            )
    )
    private void barnyardromance$drawAtSize(EntityRenderer<Entity> renderer, Entity entity, float yaw, float partialTick, PoseStack poseStack,
                                            MultiBufferSource buffers, int light, Operation<Void> original) {
        float scale = entity instanceof LivingEntity living ? BodyScale.drawn(living) : 1.0f;
        if (scale == 1.0f) {
            original.call(renderer, entity, yaw, partialTick, poseStack, buffers, light);
            return;
        }
        poseStack.pushPose();
        try {
            poseStack.scale(scale, scale, scale);
            original.call(renderer, entity, yaw, partialTick, poseStack, buffers, light);
        } finally {
            poseStack.popPose();
        }
    }

    @ModifyArg(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/entity/EntityRenderDispatcher;renderShadow(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/world/entity/Entity;FFLnet/minecraft/world/level/LevelReader;F)V"
            ),
            index = 6
    )
    private float barnyardromance$shadowAtSize(PoseStack poseStack, MultiBufferSource buffers, Entity entity, float strength, float partialTick,
                                               LevelReader level, float radius) {
        return entity instanceof LivingEntity living ? Math.min(radius * BodyScale.drawn(living), 32.0f) : radius;
    }
}
