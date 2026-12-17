package net.modcrafters.minecraft.barnyardromance.core.text;

import net.modcrafters.minecraft.hearthlib.text.Text;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;

// Every en_us.json entry is a format every version reads. A % starts %s, %1$s or %%, and nothing else: 1.12.2 shows a
// text whose format it can't read as its bare key (the herd sticks were "item.barnyard_romance.herd_stick.familiarity_up"
// for "Familiarity +10%"), where the newer versions show the text as written.
class LangFormatTest {
    // What remains of a value once every %s, %1$s and %% is taken out holds no %.
    private static final Pattern PLACEHOLDER = Pattern.compile("%(?:\\d+\\$)?[s%]");

    @Test
    void everyPercentSignIsAPlaceholderOrDoubled() {
        Set<String> bad = new TreeSet<>();
        for (Map.Entry<String, String> entry : English.lang().entrySet()) {
            if (PLACEHOLDER.matcher(entry.getValue()).replaceAll("").contains("%")) {
                bad.add(entry.getKey() + " = " + entry.getValue());
            }
        }
        assertEquals(Set.of(), bad, "en_us.json entries with a % that isn't %s, %1$s or %% (write a lone % as %%)");
    }

    @Test
    void aDoubledPercentSignShowsAsOne() {
        assertEquals("Familiarity +10%", English.of(Text.of("item.barnyard_romance.herd_stick.familiarity_up")));
    }
}
