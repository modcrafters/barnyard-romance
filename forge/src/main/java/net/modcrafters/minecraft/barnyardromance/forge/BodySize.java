package net.modcrafters.minecraft.barnyardromance.forge;

import net.minecraft.world.entity.EntityDimensions;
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
        EntityDimensions size = event.getNewSize().scale(scale);
        event.setNewSize(new EntityDimensions(snapped(size.width), size.height, size.fixed), false);
        event.setNewEyeHeight(event.getNewEyeHeight() * scale);
    }

    // Forge 1.20.1's path following steps a mob on from a node when it's within width / 2 of (width + 1) / 2, both in
    // floats. On a block's centre the two are equal, and width + 1 rounding up left most scaled widths a hair over, so a
    // sized animal spawned or teleported to a centre never left its first node. Vanilla's widths have no bits past
    // width + 1's, and nor do widths in steps of 1/65536 of a block.
    static float snapped(float width) {
        return Math.round(width * 65536.0f) / 65536.0f;
    }
}
