package net.modcrafters.minecraft.barnyardromance.seasons;

import net.minecraft.server.level.ServerLevel;
import net.modcrafters.minecraft.barnyardromance.core.AnimalPhase;
import net.modcrafters.minecraft.barnyardromance.core.event.AnimalEvent;
import net.modcrafters.minecraft.barnyardromance.core.Feature;
import net.modcrafters.minecraft.barnyardromance.core.FeatureRegistrar;
import net.modcrafters.minecraft.barnyardromance.core.animal.Constitution;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.seasons.api.SeasonsApi;
import net.modcrafters.minecraft.hearthlib.warmth.LightWarmth;
import net.modcrafters.minecraft.hearthlib.warmth.Warmth;

// What the year does to animals when a seasons mod is installed (see SeasonSettings); without one it does nothing.
public final class SeasonsFeature implements Feature {
    @Override
    public String name() {
        return "seasons";
    }

    @Override
    public void register(FeatureRegistrar registrar) {
        registrar.provide(SeasonsApi.class, new SeasonsApiImpl());
        registrar.slice(SeasonSlices.SEASONS);
        // The only writer of an animal's constitution for now (Frail, Hardy); pregnancy, Vigour and health read it.
        registrar.slice(Constitution.SLICE);
        // A lambda, so SeasonItems (and its item) load only once the registries are open.
        registrar.content(sink -> SeasonItems.register(sink));
        // Near a light is warm, as bright as the config says.
        Warmth.install(new LightWarmth(() -> BarnyardConfig.current().seasons().warmLight()));
        registrar.hook(AnimalPhase.SERVER_AI_STEP, "seasons.condition", SeasonCondition::tick);
        registrar.listen(AnimalEvent.Born.class, event -> {
            if (event.mother().level() instanceof ServerLevel level) {
                event.young().forEach(young -> SeasonBirths.born(young, level));
            }
        });
        registrar.listen(AnimalEvent.Hatched.class, event -> SeasonBirths.born(event.chick(), event.level()));
        registrar.hook(AnimalPhase.AGE_BOUNDARY, "seasons.grow_up", (animal, level) -> SeasonGrowUp.ageBoundary(animal));
    }
}
