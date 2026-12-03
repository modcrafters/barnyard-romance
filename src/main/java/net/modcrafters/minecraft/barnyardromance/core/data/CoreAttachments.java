package net.modcrafters.minecraft.barnyardromance.core.data;

import net.modcrafters.minecraft.hearthlib.data.AttachmentKey;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraitCodecs;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
//? if <1.20.5
//import net.modcrafters.minecraft.barnyardromance.core.animal.BodyScale;
import net.modcrafters.minecraft.barnyardromance.api.Sex;

import java.util.List;

// The attachments core keeps on every animal; features declare their own (see FeatureRegistrar.attachment).
public final class CoreAttachments {
    public static final AttachmentKey<AnimalTraits> ANIMAL_TRAITS = new AttachmentKey<>("animal_traits",
            AnimalTraitCodecs.CODEC, AnimalTraitCodecs.STREAM_CODEC, () -> AnimalTraits.of(Sex.MALE, 1.0));
    //? if >=1.20.5 {
    public static final List<AttachmentKey<?>> ALL = List.of(ANIMAL_TRAITS);
    //?} else {
    /*// 1.20.1 keeps the body's size itself, having no scale attribute (see BodyScale).
    public static final List<AttachmentKey<?>> ALL = List.of(ANIMAL_TRAITS, BodyScale.APPLIED);
    *///?}

    private CoreAttachments() {
    }
}
