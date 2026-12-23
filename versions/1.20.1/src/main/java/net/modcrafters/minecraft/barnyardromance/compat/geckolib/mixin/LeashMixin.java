package net.modcrafters.minecraft.barnyardromance.compat.geckolib.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.modcrafters.minecraft.barnyardromance.core.animal.BodyScale;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 1.20.1 only: GeckoLib's entity renderer (the Untitled Duck Mod's ducks) draws its own leads, in world terms, under
// EntityRenderDispatcherMixin's scale; undone inside the lead's own push, as MobRendererLeashMixin does for vanilla's.
// GeckoLibMixinPlugin only registers this on a client with GeckoLib, and require = 0 means a GeckoLib that changes the
// method loses this hook instead of crashing the game. GeckoLib's own names aren't obfuscated; the PoseStack call is
// Minecraft's, so the refmap remaps it (remap = true on its @At).
@Pseudo
@Mixin(targets = "software.bernie.geckolib.renderer.GeoEntityRenderer", remap = false)
public class LeashMixin {
    @Inject(
            // GeckoLib's own renderLeash keeps its name in a real game; vanilla's private one of the same name is m_115461_,
            // named too so SrgMixinNamesTest sees both ways covered.
            method = {"renderLeash", "m_115461_"},
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", shift = At.Shift.AFTER, ordinal = 0,
                    remap = true),
            require = 0
    )
    private void barnyardromance$leashAtWorldSize(Mob mob, float partialTick, PoseStack poseStack, MultiBufferSource buffers, Entity holder,
                                                  CallbackInfo ci) {
        float scale = BodyScale.drawn(mob);
        if (scale != 1.0f) {
            poseStack.scale(1.0f / scale, 1.0f / scale, 1.0f / scale);
        }
    }
}
