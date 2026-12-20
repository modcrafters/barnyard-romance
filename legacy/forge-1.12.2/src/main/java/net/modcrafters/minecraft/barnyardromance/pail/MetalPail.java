package net.modcrafters.minecraft.barnyardromance.pail;

import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.JsonUtils;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.util.Constants.NBT;
import org.jspecify.annotations.Nullable;

import java.util.Locale;
import java.util.regex.Pattern;

// A metal pail's material and tint, as the newer versions' MetalPail: a barnyard_romance:pail_shaped recipe
// (PailRecipeFactory) names them with a copper or iron variant, which gives the item and so its size. A stack keeps
// them in its tag as Metal: {Material: "minecraft:lead", Tint: 4547960}, which a /give or another mod's recipe can set
// too. A pail without them (from the creative tab, or crafted before 1.12.2 had them) is its item's own name and tint.
public final class MetalPail {
    private static final String TAG = "Metal";
    private static final String MATERIAL = "Material";
    private static final String TINT = "Tint";
    private static final Pattern HEX_TINT = Pattern.compile("#[0-9a-fA-F]{6}");

    private final ResourceLocation material;
    private final int tint;
    private final String variant;

    private MetalPail(ResourceLocation material, int tint, String variant) {
        this.material = material;
        this.tint = tint;
        this.variant = variant;
    }

    // The recipe's "pail" object, with the newer versions' error messages.
    static MetalPail parse(JsonObject json) {
        ResourceLocation material = new ResourceLocation(JsonUtils.getString(json, "material"));
        if (material.getResourcePath().chars().noneMatch(Character::isLetterOrDigit)) {
            throw new JsonSyntaxException("Expected a material id such as lead or example:dark_steel");
        }
        String tint = JsonUtils.getString(json, "tint");
        if (!HEX_TINT.matcher(tint).matches()) {
            throw new JsonSyntaxException("Expected a pail tint in #RRGGBB format");
        }
        String variant = JsonUtils.getString(json, "variant");
        if (!variant.equals("copper") && !variant.equals("iron")) {
            throw new JsonSyntaxException("Expected a pail variant of copper or iron, not " + variant);
        }
        return new MetalPail(material, Integer.parseInt(tint.substring(1), 16), variant);
    }

    Item item() {
        return variant.equals("copper") ? PailContent.COPPER_PAIL : PailContent.IRON_PAIL;
    }

    // The stack's tag as JSON, for a recipe result's "nbt".
    JsonObject tagJson() {
        JsonObject metal = new JsonObject();
        metal.addProperty(MATERIAL, material.toString());
        metal.addProperty(TINT, tint);
        JsonObject tag = new JsonObject();
        tag.add(TAG, metal);
        return tag;
    }

    @Nullable
    public static ResourceLocation material(ItemStack stack) {
        NBTTagCompound metal = metal(stack);
        return metal == null || !metal.hasKey(MATERIAL, NBT.TAG_STRING) ? null : new ResourceLocation(metal.getString(MATERIAL));
    }

    public static int tint(ItemStack stack, int fallback) {
        NBTTagCompound metal = metal(stack);
        return metal == null || !metal.hasKey(TINT, NBT.TAG_ANY_NUMERIC) ? fallback : metal.getInteger(TINT) & 0xFFFFFF;
    }

    @Nullable
    private static NBTTagCompound metal(ItemStack stack) {
        NBTTagCompound tag = stack.getTagCompound();
        return tag == null || !tag.hasKey(TAG, NBT.TAG_COMPOUND) ? null : tag.getCompoundTag(TAG);
    }

    // "Lead Pail", by item.barnyard_romance.pail.named, as the newer versions name it. 1.12.2 names items where they're
    // asked for, on the server too, with the language it has.
    @SuppressWarnings("deprecation")
    static String name(ResourceLocation material) {
        String key = "item.barnyard_romance.pail.named";
        return net.minecraft.util.text.translation.I18n.canTranslate(key)
                ? net.minecraft.util.text.translation.I18n.translateToLocalFormatted(key, materialName(material))
                : materialName(material) + " Pail";
    }

    // The material's name, pail_material.barnyard_romance.<namespace>.<path>, or its path in title case: "lead" and
    // "dark_steel" are Lead and Dark Steel without a translation.
    @SuppressWarnings("deprecation")
    private static String materialName(ResourceLocation material) {
        String key = "pail_material.barnyard_romance." + material.getResourceDomain() + "." + material.getResourcePath();
        if (net.minecraft.util.text.translation.I18n.canTranslate(key)) {
            return net.minecraft.util.text.translation.I18n.translateToLocal(key);
        }
        StringBuilder title = new StringBuilder();
        for (String word : material.getResourcePath().split("[._/-]+")) {
            if (!word.isEmpty()) {
                title.append(title.length() == 0 ? "" : " ").append(word.substring(0, 1).toUpperCase(Locale.ROOT)).append(word.substring(1));
            }
        }
        return title.toString();
    }
}
