package dev.matswuuu.simulator.storage;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CdnPurgeUrlsTest {

    private static final String CONFIG = "https://storage.c7x.dev/bedwars/config.json";
    private static final String ICONS = "https://storage.c7x.dev/bedwars/icons/";

    @Test
    void eachArgumentIsOneUrl() {
        assertEquals(List.of(CONFIG, ICONS), CdnPurgeUrls.parse(CONFIG, ICONS));
    }

    @Test
    void oneArgumentMaySeparateUrlsByCommasSpacesAndNewlines() {
        assertEquals(List.of(CONFIG, ICONS), CdnPurgeUrls.parse(CONFIG + "," + ICONS));
        assertEquals(List.of(CONFIG, ICONS), CdnPurgeUrls.parse(" " + CONFIG + " ,\n" + ICONS + "\n"));
    }

    @Test
    void duplicatesAreDroppedKeepingFirstOrder() {
        assertEquals(List.of(ICONS, CONFIG), CdnPurgeUrls.parse(ICONS, CONFIG, ICONS));
    }

    @Test
    void folderTrailingSlashIsKept() {
        assertEquals(List.of(ICONS), CdnPurgeUrls.parse(ICONS));
    }

    @Test
    void blankArgumentsYieldNoUrls() {
        assertTrue(CdnPurgeUrls.parse().isEmpty());
        assertTrue(CdnPurgeUrls.parse("", " ,\n").isEmpty());
    }

    @Test
    void relativePathIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> CdnPurgeUrls.parse("bedwars/icons/"));
    }

    @Test
    void nonHttpSchemeIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> CdnPurgeUrls.parse("ftp://storage.c7x.dev/bedwars/"));
    }

    @Test
    void malformedUrlIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> CdnPurgeUrls.parse("https://storage.c7x.dev/a|b"));
        assertThrows(IllegalArgumentException.class, () -> CdnPurgeUrls.parse("https://storage.c7x.dev/^"));
    }
}
