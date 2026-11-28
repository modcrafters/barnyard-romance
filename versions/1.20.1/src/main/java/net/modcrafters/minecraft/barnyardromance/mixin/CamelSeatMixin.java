package net.modcrafters.minecraft.barnyardromance.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.animal.camel.Camel;
import net.modcrafters.minecraft.barnyardromance.core.animal.BodyScale;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// 1.20.1 only: a camel seats its rider from its unsized dimensions (getDimensions, which Forge's size event doesn't
// reach), so a big camel's rider would sit at vanilla height. Scaled here as 1.21.1's scale attribute scales the seat.
@Mixin(Camel.class)
public class CamelSeatMixin {
    @ModifyReturnValue(method = "getPassengersRidingOffset", at = @At("RETURN"))
    private double barnyardromance$scaleSeat(double seat) {
        return seat * BodyScale.get((Camel) (Object) this);
    }
}
