package net.modcrafters.minecraft.barnyardromance.core.platform;

import net.modcrafters.minecraft.barnyardromance.core.data.EntityDataService;
import net.modcrafters.minecraft.hearthlib.platform.HearthServices;

// The mod's own loader services. The loader basics and networking are Hearth Lib's (HearthServices).
public final class Services {
    public static final BarnyardPlatform BARNYARD = HearthServices.load(BarnyardPlatform.class);
    public static final EntityDataService DATA = HearthServices.load(EntityDataService.class);

    private Services() {
    }
}
