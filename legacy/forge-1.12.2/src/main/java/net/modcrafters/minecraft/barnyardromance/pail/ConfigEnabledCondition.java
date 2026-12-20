package net.modcrafters.minecraft.barnyardromance.pail;

import com.google.gson.JsonObject;
import net.minecraft.util.JsonUtils;
import net.minecraftforge.common.crafting.IConditionFactory;
import net.minecraftforge.common.crafting.JsonContext;
import net.modcrafters.minecraft.barnyardromance.core.Constants;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;

import java.util.function.BooleanSupplier;

// The recipe condition barnyard_romance:config_enabled, as the newer versions' ConfigEnabled: a recipe with
// {"key": "milkConversion"} loads only while that switch in the config is on. Recipes load at startup, so the
// condition follows the config from the next launch.
public final class ConfigEnabledCondition implements IConditionFactory {
    @Override
    public BooleanSupplier parse(JsonContext context, JsonObject json) {
        String key = JsonUtils.getString(json, "key");
        return () -> test(key);
    }

    public static boolean test(String key) {
        if ("milkConversion".equals(key)) {
            return BarnyardConfig.current().milkConversion();
        }
        Constants.LOG.warn("The recipe condition {}:config_enabled names an unknown config switch, {}; treating it as off", Constants.MOD_ID, key);
        return false;
    }
}
