package net.modcrafters.minecraft.barnyardromance;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

// The sources are compiled as UTF-8, as every JavaCompile in build.gradle is told: Java 8 reads them in the platform's
// encoding otherwise, and on Windows the herd book's and the card's ♀ and ♂ came out as "â™€" and "â™‚".
class SourceEncodingTest {
    @Test
    void theSexMarksAndTheEllipsisCompileAsOneCharacterEach() {
        assertEquals("\u2640", "♀");
        assertEquals("\u2642", "♂");
        assertEquals("\u2026", "…");
    }
}
