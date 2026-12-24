package net.modcrafters.minecraft.barnyardromance.compat.naturalist.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.animal.Animal;
import net.modcrafters.minecraft.barnyardromance.core.animal.BodyScale;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

// 1.20.1 only: Naturalist 2.0.9's ostrich seats its rider at a fixed 1.55, so a big ostrich's rider would sink into it.
// NaturalistMixinPlugin only registers this when Naturalist is there, and require = 0 means a Naturalist that changes
// the method loses this hook instead of crashing the game. The selector isn't remapped (remap = false), so it names
// getPassengersRidingOffset both ways (m_6048_ in a real game).
@Pseudo
@Mixin(targets = "com.crispytwig.naturalist.world.entity.animal.ostrich.Ostrich", remap = false)
public class OstrichSeatMixin {
    @ModifyReturnValue(method = {"getPassengersRidingOffset", "m_6048_"}, at = @At("RETURN"), require = 0)
    private double barnyardromance$scaleSeat(double seat) {
        return (Object) this instanceof Animal ostrich ? seat * BodyScale.get(ostrich) : seat;
    }
}
