package net.modcrafters.minecraft.barnyardromance.core.animal;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
//? if >=1.20.5 {
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
//?} else {
/*import com.mojang.serialization.Codec;
import net.minecraft.network.codec.ByteBufCodecs;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.core.data.AttachmentKey;
import net.modcrafters.minecraft.barnyardromance.core.platform.Services;
*///?}

// The size an animal's body takes: the scale attribute from 1.20.5. 1.20.1 has no scale attribute, so there the server
// keeps the size in the animal's own data (APPLIED), saved and sent to clients as the attribute is, and the mod's own
// hooks size the hitbox (Forge's size event) and the drawing (the 1.20.1 client mixins) from it.
public final class BodyScale {
    //? if <1.20.5 {
    /*// What 1.21.1 would put in the scale attribute. Clients only ever read it: their own config may not be the server's.
    public static final AttachmentKey<Double> APPLIED = new AttachmentKey<>("applied_scale", Codec.DOUBLE, ByteBufCodecs.DOUBLE,
            () -> 1.0);
    *///?}

    private BodyScale() {
    }

    public static double get(Animal animal) {
        //? if >=1.20.5 {
        AttributeInstance attribute = animal.getAttribute(Attributes.SCALE);
        return attribute == null ? 1.0 : attribute.getBaseValue();
        //?} else
        //return Services.DATA.get(animal, APPLIED).orElse(1.0);
    }

    public static void set(Animal animal, double scale) {
        //? if >=1.20.5 {
        AttributeInstance attribute = animal.getAttribute(Attributes.SCALE);
        if (attribute != null) {
            attribute.setBaseValue(scale);
        }
        //?} else {
        /*Services.DATA.set(animal, APPLIED, BarnyardConfig.current().visibleSize() ? scale : 1.0);
        // Even when the value is the same: an animal loaded from a save has it, but its hitbox wasn't worked out from it.
        animal.refreshDimensions();
        *///?}
    }

    // The scale an entity is drawn at, which previews divide out to fit it in their frame. Vanilla's from 1.20.5; on 1.20.1
    // getScale() includes a baby's half size, which its models already draw, so it's the stored size there.
    public static float drawn(LivingEntity entity) {
        //? if >=1.20.5 {
        return entity.getScale();
        //?} else
        //return entity instanceof Animal animal ? (float) get(animal) : 1.0f;
    }
}
