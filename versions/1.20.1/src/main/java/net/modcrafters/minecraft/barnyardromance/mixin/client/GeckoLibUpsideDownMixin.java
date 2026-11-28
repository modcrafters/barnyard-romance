package net.modcrafters.minecraft.barnyardromance.mixin.client;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.modcrafters.minecraft.barnyardromance.core.animal.BodyScale;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

// 1.20.1 only: GeckoLib lifts an upside-down (Dinnerbone or Grumm) animal by its sized hitbox's height, under
// EntityRenderDispatcherMixin's scale, which would lift it by its size twice. Divided back, as LivingEntityRendererMixin
// does for vanilla's. The translate is the only one in applyRotations. Registered and remapped as GeckoLibLeashMixin.
@Pseudo
@Mixin(targets = "software.bernie.geckolib.renderer.GeoEntityRenderer", remap = false)
public class GeckoLibUpsideDownMixin {
    @ModifyArg(
            method = "applyRotations",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V", remap = true),
            index = 1,
            require = 0
    )
    private float barnyardromance$flipAtSize(float lift, @Local(argsOnly = true) Entity entity) {
        return entity instanceof LivingEntity living ? lift / BodyScale.drawn(living) : lift;
    }
}
