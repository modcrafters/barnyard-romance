package net.modcrafters.minecraft.hearthlib.compat;

import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

// A mixin config's plugin that lists the mixins targeting another mod's classes only when that mod is there. Mixin warns
// about a missing target even when it's marked @Pseudo, and a player without the mod shouldn't see that on every start.
// This runs too early to ask the loader which mods are installed, so each mixin names one class file of its mod to look
// for instead. It never loads a game or mod class. The config itself lists no mixins; this adds them.
public abstract class ProbedMixinPlugin implements IMixinConfigPlugin {
    private static final String CLIENT = "net/minecraft/client/Minecraft.class";

    // Each mixin, by its name in the config's package, and the class file of its mod that must be there.
    protected abstract Map<String, String> probes();

    // Mixins into client code, listed only where Minecraft's client is: a dedicated server can have the mod's class
    // without the client classes it builds on.
    protected Set<String> clientOnly() {
        return Set.of();
    }

    // The mixins whose probe class file is present, by present.test on the file's path.
    public final List<String> mixinsFor(Predicate<String> present) {
        Set<String> clientOnly = clientOnly();
        List<String> mixins = new ArrayList<>();
        probes().forEach((mixin, probe) -> {
            if (present.test(probe) && (!clientOnly.contains(mixin) || present.test(CLIENT))) {
                mixins.add(mixin);
            }
        });
        return mixins;
    }

    @Override
    public List<String> getMixins() {
        ClassLoader loader = getClass().getClassLoader();
        return mixinsFor(probe -> loader.getResource(probe) != null);
    }

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return true;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }
}
