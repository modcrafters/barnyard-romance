package net.modcrafters.minecraft.barnyardromance.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.modcrafters.minecraft.barnyardromance.core.animal.BodyScale;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 1.20.1 only: a lead runs to the fence or player in world terms, so EntityRenderDispatcherMixin's scale would send its
// far end past them. Undone inside the lead's own push. GeckoLib draws its own leads (compat.geckolib.mixin.LeashMixin).
@Mixin(MobRenderer.class)
public class MobRendererLeashMixin {
    @Inject(
            method = "renderLeash",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", shift = At.Shift.AFTER, ordinal = 0)
    )
    private void barnyardromance$leashAtWorldSize(Mob mob, float partialTick, PoseStack poseStack, MultiBufferSource buffers, Entity holder,
                                                  CallbackInfo ci) {
        float scale = BodyScale.drawn(mob);
        if (scale != 1.0f) {
            poseStack.scale(1.0f / scale, 1.0f / scale, 1.0f / scale);
        }
    }
}
