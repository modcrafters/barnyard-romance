package net.modcrafters.minecraft.barnyardromance.compat;

import net.modcrafters.minecraft.barnyardromance.compat.autumnity.AutumnityMixinPlugin;
import net.modcrafters.minecraft.barnyardromance.compat.environmental.EnvironmentalMixinPlugin;
import net.modcrafters.minecraft.barnyardromance.compat.friendsandfoes.FriendsAndFoesMixinPlugin;
import net.modcrafters.minecraft.barnyardromance.compat.geckolib.GeckoLibMixinPlugin;
import net.modcrafters.minecraft.barnyardromance.compat.naturalist.NaturalistMixinPlugin;
import net.modcrafters.minecraft.barnyardromance.compat.untitledduckmod.UntitledDuckModMixinPlugin;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

// Each mod's compat mixins are listed only when a class file of that mod is there.
class CompatMixinPluginsTest {
    private static final String NATURALIST_DUCK = "com/crispytwig/naturalist/world/entity/animal/duck/Duck.class";

    @Test
    void naturalistsDuckBringsItsTimerAndHatchMixins() {
        assertEquals(Set.of("DuckEggTimerMixin", "OstrichHatchMixin"),
                Set.copyOf(new NaturalistMixinPlugin().mixinsFor(NATURALIST_DUCK::equals)));
        assertEquals(Set.of("ThrownEggMixin"), Set.copyOf(new NaturalistMixinPlugin().mixinsFor(
                "com/crispytwig/naturalist/world/entity/projectile/throwableitemprojectile/ThrownDuckEgg.class"::equals)));
    }

    @Test
    void untitledDuckModMixinsComeWithItsWaterfowlClass() {
        assertEquals(Set.of("EggTimerMixin", "ThrownEggMixin"), Set.copyOf(new UntitledDuckModMixinPlugin().mixinsFor(
                "net/untitledduckmod/common/entity/WaterfowlEntity.class"::equals)));
    }

    @Test
    void autumnityAndEnvironmentalMixinsComeWithTheirAnimalClasses() {
        assertEquals(Set.of("TurkeyEggTimerMixin"), Set.copyOf(new AutumnityMixinPlugin().mixinsFor(
                "com/teamabnormals/autumnity/common/entity/animal/Turkey.class"::equals)));
        assertEquals(Set.of("ThrownEggMixin"), Set.copyOf(new AutumnityMixinPlugin().mixinsFor(
                "com/teamabnormals/autumnity/common/entity/projectile/ThrownTurkeyEgg.class"::equals)));
        assertEquals(Set.of("DuckEggTimerMixin"), Set.copyOf(new EnvironmentalMixinPlugin().mixinsFor(
                "com/teamabnormals/environmental/common/entity/animal/Duck.class"::equals)));
        assertEquals(Set.of("ThrownEggMixin"), Set.copyOf(new EnvironmentalMixinPlugin().mixinsFor(
                "com/teamabnormals/environmental/common/entity/projectile/ThrownDuckEgg.class"::equals)));
        assertEquals(Set.of("LitterMixin"), Set.copyOf(new EnvironmentalMixinPlugin().mixinsFor(
                "com/teamabnormals/environmental/core/other/EnvironmentalEvents.class"::equals)));
    }

    @Test
    void theMoobloomMixinComesWithItsEntityClass() {
        assertEquals(Set.of("MoobloomConversionMixin"), Set.copyOf(new FriendsAndFoesMixinPlugin().mixinsFor(
                "com/faboslav/friendsandfoes/common/entity/MoobloomEntity.class"::equals)));
    }

    @Test
    void withNoModThereNoPluginListsAnything() {
        for (var plugin : List.of(new NaturalistMixinPlugin(), new UntitledDuckModMixinPlugin(), new FriendsAndFoesMixinPlugin(),
                new AutumnityMixinPlugin(), new EnvironmentalMixinPlugin(), new GeckoLibMixinPlugin())) {
            assertEquals(List.of(), plugin.mixinsFor(probe -> false), plugin.getClass().getSimpleName());
            assertEquals(List.of(), plugin.getMixins(), plugin.getClass().getSimpleName());
        }
    }

    //? if <1.20.5 {
    /*@Test
    void naturalistsOstrichSeatComesWithTheOstrich() {
        assertEquals(Set.of("OstrichSeatMixin"), Set.copyOf(new NaturalistMixinPlugin().mixinsFor(
                "com/crispytwig/naturalist/world/entity/animal/ostrich/Ostrich.class"::equals)));
    }

    // GeckoLib's renderer is client code: a dedicated server has GeckoLib's class but none of Minecraft's client ones.
    @Test
    void geckoLibMixinsComeOnlyOnAClientWithGeckoLib() {
        String geckoLib = "software/bernie/geckolib/renderer/GeoEntityRenderer.class";
        String client = "net/minecraft/client/Minecraft.class";
        assertEquals(Set.of("LeashMixin", "UpsideDownMixin"),
                Set.copyOf(new GeckoLibMixinPlugin().mixinsFor(probe -> probe.equals(geckoLib) || probe.equals(client))));
        assertEquals(Set.of(), Set.copyOf(new GeckoLibMixinPlugin().mixinsFor(geckoLib::equals)));
    }
    *///?} else {
    @Test
    void geckoLibHasNoMixinsAfter1_20_1() {
        assertEquals(List.of(), new GeckoLibMixinPlugin().mixinsFor(probe -> true));
    }
    //?}
}
