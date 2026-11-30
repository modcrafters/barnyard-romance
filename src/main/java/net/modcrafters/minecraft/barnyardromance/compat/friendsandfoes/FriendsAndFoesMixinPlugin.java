package net.modcrafters.minecraft.barnyardromance.compat.friendsandfoes;

import net.modcrafters.minecraft.hearthlib.compat.ProbedMixinPlugin;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.Map;

// Friends&Foes' mixin, listed only when its moobloom is there. After it's applied, MoobloomSwap records whether its swap
// of the mod's cow was woven in.
public final class FriendsAndFoesMixinPlugin extends ProbedMixinPlugin {
    @Override
    protected Map<String, String> probes() {
        return Map.of("MoobloomConversionMixin", "com/faboslav/friendsandfoes/common/entity/MoobloomEntity.class");
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        if (mixinClassName.endsWith(".MoobloomConversionMixin")) {
            MoobloomSwap.record(targetClass);
        }
    }
}
