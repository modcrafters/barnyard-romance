package net.modcrafters.minecraft.barnyardromance.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.modcrafters.minecraft.barnyardromance.core.animal.BodyScale;
import net.modcrafters.minecraft.barnyardromance.look.AnimalLooks;
import net.modcrafters.minecraft.barnyardromance.look.HornDraw;
import net.modcrafters.minecraft.barnyardromance.look.HornRenderer;
import net.modcrafters.minecraft.barnyardromance.look.ModelParts;
import net.modcrafters.minecraft.barnyardromance.look.VanillaHornHider;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 1.20.1's copy: render() draws the model straight away, so the belly, hiding and horns all happen inside it. Models
// draw with a colour as four floats there.
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin<T extends LivingEntity, M extends EntityModel<T>> {
    @Shadow
    protected M model;

    // Worked out once at the start of each render; only the render thread draws.
    @Unique
    private HornDraw barnyardromance$horns;

    @Inject(
            method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At("HEAD")
    )
    private void barnyardromance$workOutHorns(T entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light, CallbackInfo ci) {
        barnyardromance$horns = AnimalLooks.horns(entity);
    }

    // After the renderer's own scale, X is the animal's left-right axis, so this widens the body and not its length.
    @Inject(
            method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/entity/LivingEntityRenderer;scale(Lnet/minecraft/world/entity/LivingEntity;Lcom/mojang/blaze3d/vertex/PoseStack;F)V",
                    shift = At.Shift.AFTER
            )
    )
    private void barnyardromance$widenBelly(T entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light, CallbackInfo ci) {
        float belly = AnimalLooks.bellyWiden(entity);
        if (belly != 1.0f) {
            poseStack.scale(belly, 1.0f, 1.0f);
        }
    }

    // An upside-down (Dinnerbone or Grumm) animal is lifted by its sized hitbox's height, under EntityRenderDispatcherMixin's
    // scale, which would lift it by its size twice. Divided back, as 1.21.1 does.
    @ModifyArg(
            method = "setupRotations",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V"),
            index = 1
    )
    private float barnyardromance$flipAtSize(float lift, @Local(argsOnly = true) T entity) {
        return lift / BodyScale.drawn(entity);
    }

    @WrapOperation(
            method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/model/EntityModel;renderToBuffer(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;IIFFFF)V"
            )
    )
    private void barnyardromance$hideVanillaHorns(
            EntityModel<?> drawn,
            PoseStack poseStack,
            VertexConsumer buffer,
            int light,
            int overlay,
            float red,
            float green,
            float blue,
            float alpha,
            Operation<Void> original
    ) {
        HornDraw draw = barnyardromance$horns;
        if (draw == null) {
            original.call(drawn, poseStack, buffer, light, overlay, red, green, blue, alpha);
            return;
        }
        Runnable undo = VanillaHornHider.hide(path -> ModelParts.find(drawn, path), draw.horns().file().hide());
        try {
            original.call(drawn, poseStack, buffer, light, overlay, red, green, blue, alpha);
        } finally {
            undo.run();
        }
    }

    @Inject(
            method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;popPose()V")
    )
    private void barnyardromance$renderHorns(T entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light, CallbackInfo ci) {
        HornDraw draw = barnyardromance$horns;
        barnyardromance$horns = null;
        if (draw == null || draw.parts().isEmpty() || entity.isInvisible()) {
            return;
        }
        HornRenderer.render(draw, model, poseStack, buffers, light, LivingEntityRenderer.getOverlayCoords(entity, 0.0f));
    }
}
