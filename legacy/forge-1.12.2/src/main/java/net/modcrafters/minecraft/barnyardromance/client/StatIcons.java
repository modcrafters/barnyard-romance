package net.modcrafters.minecraft.barnyardromance.client;

import net.minecraft.util.ResourceLocation;
import net.modcrafters.minecraft.barnyardromance.stats.api.StatKind;
import org.jspecify.annotations.Nullable;

// The icon and bar colour for each kind of stat line, shared by the herd book and the sneak card, as on the newer
// versions.
public final class StatIcons {
    public static final int FAMILIAR_BAR = 0xFFD6523A;
    public static final int PREGNANT_BAR = 0xFFE07096;
    public static final int FERTILE_BAR = 0xFF78A840;
    public static final int GROWTH_BAR = 0xFF5B8FC4;
    public static final int WEIGHT_BAR = 0xFFB08A4A;
    public static final int VIGOUR_BAR = 0xFFE0A030;

    static final ResourceLocation EGG = Sprites.of("herd_book/egg");
    static final ResourceLocation PREGNANT = Sprites.of("herd_book/pregnant");

    private StatIcons() {
    }

    public static @Nullable ResourceLocation of(StatKind kind) {
        switch (kind) {
            case FAMILIARITY:
                return Sprites.of("inspector/heart");
            case FED:
            case NOT_FED:
                return Sprites.of("inspector/wheat");
            case GROWTH:
                return Sprites.of("inspector/hourglass");
            case WEIGHT:
                return Sprites.of("inspector/weight");
            case HEALTH:
                return Sprites.of("inspector/gold_heart");
            case BREEDING:
                return Sprites.of("inspector/breeding");
            case FERTILITY:
                return Sprites.of("inspector/fertility");
            case VIGOUR:
                return Sprites.of("inspector/vigour");
            case MILK:
                return Sprites.of("herd_book/milk");
            case SHEAR:
                return Sprites.of("herd_book/shears");
            case EGGS:
                return EGG;
            case PREGNANT:
                return PREGNANT;
            default:
                return null;
        }
    }

    // Whether lines of this kind carry a bar, as the stat line's fill describes.
    public static boolean hasBar(StatKind kind) {
        switch (kind) {
            case FAMILIARITY:
            case GROWTH:
            case WEIGHT:
            case HEALTH:
            case FERTILITY:
            case VIGOUR:
            case PREGNANT:
                return true;
            default:
                return false;
        }
    }

    public static int barColor(StatKind kind) {
        switch (kind) {
            case PREGNANT:
                return PREGNANT_BAR;
            case FAMILIARITY:
            case HEALTH:
                return FAMILIAR_BAR;
            case GROWTH:
                return GROWTH_BAR;
            case WEIGHT:
                return WEIGHT_BAR;
            case VIGOUR:
                return VIGOUR_BAR;
            default:
                return FERTILE_BAR;
        }
    }
}
