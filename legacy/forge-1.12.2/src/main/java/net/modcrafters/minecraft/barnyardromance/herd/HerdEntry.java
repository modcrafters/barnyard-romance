package net.modcrafters.minecraft.barnyardromance.herd;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import net.modcrafters.minecraft.barnyardromance.eggs.api.EggOutlook;
import net.modcrafters.minecraft.barnyardromance.herd.api.Familiar;
import net.modcrafters.minecraft.barnyardromance.shear.api.ShearState;
import net.modcrafters.minecraft.barnyardromance.stats.api.StatKind;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

// One animal as the herd book shows it, worked out on the server when the book is opened, as the newer versions'
// HerdEntry. pregnancyPercent is -1 when not pregnant; milkReady is whether
// she has milk left; eggs is what a hen lays tomorrow (null for everything else) and
// eggTip says why. tracked is false for a living animal whose species isn't tracked now. The page's lines are text
// components, sent as JSON.
public final class HerdEntry {
    // How the animal was fed today. By hand wins over a feeding block.
    public enum Fed {
        NOT_FED,
        FEEDER,
        HAND
    }

    public static final class Line {
        private final StatKind kind;
        private final ITextComponent text;
        private final float fill;

        public Line(StatKind kind, ITextComponent text, float fill) {
            this.kind = kind;
            this.text = text;
            this.fill = fill;
        }

        public StatKind kind() {
            return kind;
        }

        public ITextComponent text() {
            return text;
        }

        public float fill() {
            return fill;
        }
    }

    private final UUID id;
    private final String species;
    private final String name;
    private final boolean female;
    private final boolean kid;
    private final boolean alive;
    private final boolean tracked;
    private final Familiar familiar;
    private final Fed fed;
    private final int pregnancyPercent;
    private final boolean milkReady;
    private final ShearState shear;
    private final EggOutlook.@Nullable Kind eggs;
    private final ITextComponent eggTip;
    private final @Nullable UUID mother;
    private final @Nullable UUID father;
    private final List<Line> lines;

    public HerdEntry(UUID id, String species, String name, boolean female, boolean kid, boolean alive, boolean tracked, Familiar familiar,
                     Fed fed, int pregnancyPercent, boolean milkReady, ShearState shear, EggOutlook.@Nullable Kind eggs,
                     ITextComponent eggTip, @Nullable UUID mother, @Nullable UUID father, List<Line> lines) {
        this.id = id;
        this.species = species;
        this.name = name;
        this.female = female;
        this.kid = kid;
        this.alive = alive;
        this.tracked = tracked;
        this.familiar = familiar;
        this.fed = fed;
        this.pregnancyPercent = pregnancyPercent;
        this.milkReady = milkReady;
        this.shear = shear;
        this.eggs = eggs;
        this.eggTip = eggTip;
        this.mother = mother;
        this.father = father;
        this.lines = Collections.unmodifiableList(new ArrayList<>(lines));
    }

    public NBTTagCompound write() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setUniqueId("id", id);
        tag.setString("species", species);
        tag.setString("name", name);
        tag.setBoolean("female", female);
        tag.setBoolean("kid", kid);
        tag.setBoolean("alive", alive);
        tag.setBoolean("tracked", tracked);
        tag.setInteger("familiar", familiar.ordinal());
        tag.setInteger("fed", fed.ordinal());
        tag.setInteger("pregnancy", pregnancyPercent);
        tag.setBoolean("milk", milkReady);
        tag.setInteger("shear", shear.ordinal());
        tag.setInteger("eggs", eggs == null ? -1 : eggs.ordinal());
        tag.setString("eggTip", ITextComponent.Serializer.componentToJson(eggTip));
        if (mother != null) {
            tag.setUniqueId("mother", mother);
        }
        if (father != null) {
            tag.setUniqueId("father", father);
        }
        NBTTagList list = new NBTTagList();
        for (Line line : lines) {
            NBTTagCompound saved = new NBTTagCompound();
            saved.setInteger("kind", line.kind().ordinal());
            saved.setString("text", ITextComponent.Serializer.componentToJson(line.text()));
            saved.setFloat("fill", line.fill());
            list.appendTag(saved);
        }
        tag.setTag("lines", list);
        return tag;
    }

    public static HerdEntry read(NBTTagCompound tag) {
        List<Line> lines = new ArrayList<>();
        NBTTagList list = tag.getTagList("lines", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound saved = list.getCompoundTagAt(i);
            lines.add(new Line(pick(StatKind.values(), saved.getInteger("kind")), text(saved.getString("text")), saved.getFloat("fill")));
        }
        int eggs = tag.getInteger("eggs");
        return new HerdEntry(
                tag.getUniqueId("id"),
                tag.getString("species"),
                tag.getString("name"),
                tag.getBoolean("female"),
                tag.getBoolean("kid"),
                tag.getBoolean("alive"),
                tag.getBoolean("tracked"),
                pick(Familiar.values(), tag.getInteger("familiar")),
                pick(Fed.values(), tag.getInteger("fed")),
                tag.getInteger("pregnancy"),
                tag.getBoolean("milk"),
                pick(ShearState.values(), tag.getInteger("shear")),
                eggs < 0 || eggs >= EggOutlook.Kind.values().length ? null : EggOutlook.Kind.values()[eggs],
                text(tag.getString("eggTip")),
                tag.hasUniqueId("mother") ? tag.getUniqueId("mother") : null,
                tag.hasUniqueId("father") ? tag.getUniqueId("father") : null,
                lines);
    }

    private static <T> T pick(T[] values, int ordinal) {
        return values[Math.max(0, Math.min(values.length - 1, ordinal))];
    }

    private static ITextComponent text(String json) {
        try {
            ITextComponent text = ITextComponent.Serializer.jsonToComponent(json);
            return text == null ? new TextComponentString("") : text;
        } catch (RuntimeException bad) {
            return new TextComponentString("");
        }
    }

    public UUID id() {
        return id;
    }

    public String species() {
        return species;
    }

    public String name() {
        return name;
    }

    public boolean female() {
        return female;
    }

    public boolean kid() {
        return kid;
    }

    public boolean alive() {
        return alive;
    }

    public boolean tracked() {
        return tracked;
    }

    public Familiar familiar() {
        return familiar;
    }

    public Fed fed() {
        return fed;
    }

    public int pregnancyPercent() {
        return pregnancyPercent;
    }

    public boolean milkReady() {
        return milkReady;
    }

    public ShearState shear() {
        return shear;
    }

    public EggOutlook.@Nullable Kind eggs() {
        return eggs;
    }

    public ITextComponent eggTip() {
        return eggTip;
    }

    public @Nullable UUID mother() {
        return mother;
    }

    public @Nullable UUID father() {
        return father;
    }

    public List<Line> lines() {
        return lines;
    }
}
