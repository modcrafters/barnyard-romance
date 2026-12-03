package net.modcrafters.minecraft.barnyardromance.look;

import net.modcrafters.minecraft.hearthlib.util.Jdk;

import java.util.List;
import java.util.Objects;

// One assets/<ns>/barnyard_horns/*.json file. Mirrored parts are already expanded, so male and female are plain parts.
public final class HornFile {
    private final List<String> entities;
    private final List<HornAttach> attach;
    private final String texture;
    private final int textureWidth;
    private final int textureHeight;
    private final double femaleChance;
    private final List<HideRule> hide;
    private final List<HornPart> male;
    private final List<HornPart> female;

    public HornFile(List<String> entities, List<HornAttach> attach, String texture, int textureWidth, int textureHeight,
            double femaleChance, List<HideRule> hide, List<HornPart> male, List<HornPart> female) {
        entities = Jdk.copyOf(entities);
        attach = Jdk.copyOf(attach);
        hide = Jdk.copyOf(hide);
        male = Jdk.copyOf(male);
        female = Jdk.copyOf(female);
        this.entities = entities;
        this.attach = attach;
        this.texture = texture;
        this.textureWidth = textureWidth;
        this.textureHeight = textureHeight;
        this.femaleChance = femaleChance;
        this.hide = hide;
        this.male = male;
        this.female = female;
    }

    public List<String> entities() {
        return entities;
    }

    public List<HornAttach> attach() {
        return attach;
    }

    public String texture() {
        return texture;
    }

    public int textureWidth() {
        return textureWidth;
    }

    public int textureHeight() {
        return textureHeight;
    }

    public double femaleChance() {
        return femaleChance;
    }

    public List<HideRule> hide() {
        return hide;
    }

    public List<HornPart> male() {
        return male;
    }

    public List<HornPart> female() {
        return female;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof HornFile)) {
            return false;
        }
        HornFile other = (HornFile) o;
        return Objects.equals(entities, other.entities)
                && Objects.equals(attach, other.attach)
                && Objects.equals(texture, other.texture)
                && textureWidth == other.textureWidth
                && textureHeight == other.textureHeight
                && Double.compare(femaleChance, other.femaleChance) == 0
                && Objects.equals(hide, other.hide)
                && Objects.equals(male, other.male)
                && Objects.equals(female, other.female);
    }

    @Override
    public int hashCode() {
        return Objects.hash(entities, attach, texture, textureWidth, textureHeight, femaleChance, hide, male, female);
    }

    @Override
    public String toString() {
        return "HornFile[entities=" + entities + ", attach=" + attach + ", texture=" + texture + ", textureWidth=" + textureWidth + ", textureHeight=" + textureHeight + ", femaleChance=" + femaleChance + ", hide=" + hide + ", male=" + male + ", female=" + female + "]";
    }
}
