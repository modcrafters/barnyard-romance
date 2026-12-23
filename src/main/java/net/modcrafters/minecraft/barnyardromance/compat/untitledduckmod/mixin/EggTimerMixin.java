package net.modcrafters.minecraft.barnyardromance.compat.untitledduckmod.mixin;

import net.modcrafters.minecraft.hearthlib.util.ModFields;
import net.modcrafters.minecraft.barnyardromance.eggs.EggLaying;
import net.minecraft.world.entity.animal.Animal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Untitled Duck Mod's ducks and geese drop an egg on their own timer, males too. WaterfowlEntity (the mod's base class
// of DuckEntity and GooseEntity, a TamableAnimal) declares aiStep, and its `protected int eggLayTime` counts down in
// it, then spawns getEggItem(). Those that lay by the mod's rules (EggLaying) never use it, so it is held off.
// Read from the jars of 1.21.1 (NeoForge) and 26.3 (NeoForge and Fabric): the class, aiStep and eggLayTime are the same
// in all three. DuckEntity and GooseEntity override aiStep too, but call super.aiStep() first, so this reaches them.
// UntitledDuckModMixinPlugin only registers this when the mod is there, and require = 0 means a future version that
// renames the method loses this hook instead of crashing the game.
// On Forge 1.20.1 the mod's classes run with Minecraft's SRG names in a real game (Mojang's in the dev runs), and this
// @Pseudo mixin's selectors aren't remapped, so that build names the method both ways: aiStep is m_8107_ there.
@Pseudo
@Mixin(targets = "net.untitledduckmod.common.entity.WaterfowlEntity", remap = false)
public class EggTimerMixin {
    //? if >=1.20.5 {
    @Inject(method = "aiStep", at = @At("HEAD"), require = 0)
    //?} else
    //@Inject(method = {"aiStep", "m_8107_"}, at = @At("HEAD"), require = 0)
    private void barnyardromance$holdEggTimer(CallbackInfo callback) {
        Animal self = (Animal) (Object) this;
        if (!self.level().isClientSide() && EggLaying.laysEggs(self)) {
            ModFields.holdInt(self, "eggLayTime", 6000);
        }
    }
}
