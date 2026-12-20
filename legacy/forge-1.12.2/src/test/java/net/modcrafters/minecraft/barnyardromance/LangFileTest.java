package net.modcrafters.minecraft.barnyardromance;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

// The .lang file the 1.12.2 jar has, made from the shared en_us.json, read as Forge reads it (#PARSE_ESCAPES makes it a
// Properties file) and looked up as 1.12.2 names an item: Item.getItemStackDisplayName translates the item's key, adds
// .name and translates again. A bare item.barnyard_romance.<name> entry spoils that: the herd book was "Herd Book.name".
class LangFileTest {
    private static final String LANG = "/assets/barnyard_romance/lang/en_us.lang";

    @Test
    void itemsAreNamedAs1122NamesThem() throws IOException {
        Properties lang = lang();

        assertEquals("Herd Book", name(lang, "item.barnyard_romance.herd_book"));
        assertEquals("Herd Stick", name(lang, "item.barnyard_romance.herd_stick"));
        assertEquals("Fertilized Egg", name(lang, "item.barnyard_romance.fertilized_egg"));
        assertEquals("Breeder's Mash", name(lang, "item.barnyard_romance.breeders_mash"));
        assertEquals("Golden Bran", name(lang, "item.barnyard_romance.golden_bran"));
        assertEquals("Dairy Mash", name(lang, "item.barnyard_romance.dairy_mash"));
        assertEquals("Bucket of Sheep Milk", name(lang, "item.barnyard_romance.sheep_milk_bucket"));
        assertEquals("Wooden Pail", name(lang, "item.barnyard_romance.wooden_pail"));
        assertEquals("Copper Pail", name(lang, "item.barnyard_romance.copper_pail"));
        assertEquals("Iron Pail", name(lang, "item.barnyard_romance.iron_pail"));
        assertEquals("Nesting Box", name(lang, "tile.barnyard_romance.nesting_box"));
    }

    @Test
    void noItemNameHasABareKey() throws IOException {
        Properties lang = lang();
        List<String> bare = new ArrayList<>();
        for (String key : lang.stringPropertyNames()) {
            if (key.endsWith(".name") && lang.containsKey(key.substring(0, key.length() - ".name".length()))) {
                bare.add(key.substring(0, key.length() - ".name".length()));
            }
        }
        assertEquals(new ArrayList<String>(), bare, "keys 1.12.2 translates before adding .name");
    }

    // Item.getUnlocalizedNameInefficiently, then getItemStackDisplayName; a missing key stays as it is.
    private static String name(Properties lang, String key) {
        String first = lang.getProperty(key, key);
        return lang.getProperty(first + ".name", first + ".name");
    }

    private static Properties lang() throws IOException {
        try (InputStream in = LangFileTest.class.getResourceAsStream(LANG)) {
            assertNotNull(in, LANG + " is missing");
            Properties lang = new Properties();
            lang.load(new InputStreamReader(in, StandardCharsets.UTF_8));
            return lang;
        }
    }
}
