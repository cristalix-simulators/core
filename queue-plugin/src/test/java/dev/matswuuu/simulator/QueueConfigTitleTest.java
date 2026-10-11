package dev.matswuuu.simulator;

import dev.matswuuu.simulator.queue.config.QueueConfig;
import dev.matswuuu.simulator.queue.config.TitleProperties;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Covers {@link QueueConfig#resolveTitle(String)}, the one piece of the title pipeline that needs
 * no server API and so can be exercised for real rather than asserted on at the source level.
 *
 * <p>The invariant under test is that callers never have to null-check the result: every path
 * returns a {@link TitleProperties}, and the last-resort one is blank, which
 * {@code QueueTitleService} reads as "show no title".
 */
class QueueConfigTitleTest {

    private static final TitleProperties MAINTENANCE = new TitleProperties("Maintenance", "Back soon");
    private static final TitleProperties DEFAULT = new TitleProperties("Queue", "Please wait");

    @Test
    void configuredStatusResolvesToItsOwnTitle() {
        QueueConfig config = config(DEFAULT, Map.of("maintenance", MAINTENANCE));

        assertSame(MAINTENANCE, config.resolveTitle("maintenance"));
    }

    @Test
    void unconfiguredStatusFallsBackToTheDefaultKey() {
        QueueConfig config = config(DEFAULT, Map.of("maintenance", MAINTENANCE));

        assertSame(DEFAULT, config.resolveTitle("nobody-configured-this"));
    }

    @Test
    void absentStatusFallsBackToTheDefaultKey() {
        QueueConfig config = config(DEFAULT, Map.of("maintenance", MAINTENANCE));

        // A restart scheduled without a status still has to show something, and clear() resolves
        // through this same path.
        assertSame(DEFAULT, config.resolveTitle(null));
    }

    @Test
    void absentStatusStillResolvesWhenNoOtherTitlesExist() {
        QueueConfig config = config(DEFAULT, Map.of());

        assertSame(DEFAULT, config.resolveTitle(null));
    }

    @Test
    void statusWithoutADefaultKeyStillResolvesToANonNullTitle() {
        QueueConfig config = config(null, Map.of("maintenance", MAINTENANCE));

        TitleProperties resolved = config.resolveTitle("nobody-configured-this");

        assertNotNull(resolved, "resolveTitle must never return null, or every reader of"
                + " QueueState needs a null check");
        assertTrue(isBlank(resolved),
                () -> "With neither the status nor a 'default' key configured, the resolved title has"
                        + " to be blank so the queue shows nothing, but was " + resolved);
    }

    @Test
    void emptyTitleConfigStillResolvesToANonNullTitle() {
        QueueConfig config = config(null, Map.of());

        TitleProperties resolved = config.resolveTitle("maintenance");

        assertNotNull(resolved);
        assertTrue(isBlank(resolved));
    }

    /**
     * Builds a config whose {@code titles} map is {@code statusTitles} plus, when given, the
     * default title under {@link QueueConfig#DEFAULT_TITLE_KEY}. Passing a null default is how a
     * test asks for a config that has no fallback key at all.
     */
    private static QueueConfig config(TitleProperties defaultTitle, Map<String, TitleProperties> statusTitles) {
        Map<String, TitleProperties> titles = new LinkedHashMap<>(statusTitles);
        if (defaultTitle != null) {
            titles.put(QueueConfig.DEFAULT_TITLE_KEY, defaultTitle);
        }
        QueueConfig config = new QueueConfig();
        config.setTitles(titles);
        return config;
    }

    private static boolean isBlank(TitleProperties titleProperties) {
        return isBlank(titleProperties.getTitle()) && isBlank(titleProperties.getSubtitle());
    }

    private static boolean isBlank(String text) {
        return text == null || text.isBlank();
    }

}