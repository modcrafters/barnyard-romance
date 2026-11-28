package net.modcrafters.minecraft.barnyardromance.forge;

import net.minecraft.world.entity.animal.Animal;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityEvent;
import net.modcrafters.minecraft.barnyardromance.core.animal.BodyScale;

// 1.20.1 has no scale attribute, so an animal's hitbox and eye height take its stored size here, on both sides from the
// same synced value. Forge's size event comes after every getDimensions and eye height override, so it covers each
// pose, a turtle's own getScale(), and a cow's fixed eye height, which a getScale() hook would all miss. A lead ties on
// at a share of the eye height, so it moves with it.
public final class BodySize {
    private BodySize() {
    }

    public static void register() {
        MinecraftForge.EVENT_BUS.addListener(BodySize::onSize);
    }

    private static void onSize(EntityEvent.Size event) {
        if (!(event.getEntity() instanceof Animal animal)) {
            return;
        }
        // Before an animal's capabilities are gathered (the size worked out in its constructor) it has no stored size.
        float scale = (float) BodyScale.get(animal);
        if (scale == 1.0f) {
            return;
        }
        event.setNewSize(event.getNewSize().scale(scale), false);
        event.setNewEyeHeight(event.getNewEyeHeight() * scale);
    }
}
