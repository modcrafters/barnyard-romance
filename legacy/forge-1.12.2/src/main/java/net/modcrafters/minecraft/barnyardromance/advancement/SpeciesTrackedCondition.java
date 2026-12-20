package net.modcrafters.minecraft.barnyardromance.advancement;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.util.JsonUtils;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.crafting.IConditionFactory;
import net.minecraftforge.common.crafting.JsonContext;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

// The load condition of the breeding ladders, barnyard_romance:species_tracked, as the newer versions' SpeciesTracked:
// a ladder loads when any species it lists is in the game and tracked. Advancements load with the world, so the
// condition follows the config from then, or from /reload.
public final class SpeciesTrackedCondition implements IConditionFactory {
    @Override
    public BooleanSupplier parse(JsonContext context, JsonObject json) {
        List<String> species = new ArrayList<>();
        for (JsonElement id : JsonUtils.getJsonArray(json, "species")) {
            species.add(id.getAsString());
        }
        return () -> test(species);
    }

    public static boolean test(List<String> species) {
        BarnyardConfig config = BarnyardConfig.current();
        return species.stream().anyMatch(id -> ForgeRegistries.ENTITIES.containsKey(new ResourceLocation(id)) && config.speciesEnabledIgnoringTags(id));
    }
}
