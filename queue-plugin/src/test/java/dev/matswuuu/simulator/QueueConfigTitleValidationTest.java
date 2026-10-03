package dev.matswuuu.simulator;

import dev.matswuuu.simulator.queue.config.QueueConfig;
import dev.matswuuu.simulator.queue.config.TitleProperties;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Proves the {@code @NotBlank} pair on {@link TitleProperties} is actually enforced.
 *
 * <p>{@code QueueConfig.titles} is a {@code Map}, and Hibernate Validator does not descend into
 * map values unless the field carries {@code @Valid}. Without it these annotations are decorative -
 * the config loader would accept a half-written title, and {@code QueueTitleService} sends it
 * unchecked now that the blank checks are gone. So this asserts the cascade itself, not just the
 * annotations' presence.
 */
class QueueConfigTitleValidationTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void closeValidator() {
        if (factory != null) {
            factory.close();
        }
    }

    @Test
    void completeTitlesAreAccepted() {
        QueueConfig config = config(Map.of("maintenance", new TitleProperties("Maintenance", "Back soon")));

        assertTrue(violations(config).isEmpty(),
                () -> "A fully specified title was rejected: " + violations(config));
    }

    @Test
    void emptyTitlesMapIsAccepted() {
        // The default is an empty map, so a server that has not configured titles yet must load.
        QueueConfig config = config(Map.of());

        assertTrue(violations(config).isEmpty(),
                () -> "An empty titles map was rejected: " + violations(config));
    }

    @Test
    void titleMissingSubtitleIsRejected() {
        QueueConfig config = config(Map.of("maintenance", new TitleProperties("Maintenance", null)));

        assertEquals(Set.of("titles[maintenance].subtitle"), propertyPaths(config),
                () -> "The @NotBlank on subtitle is not being enforced: " + violations(config));
    }

    @Test
    void blankSubtitleIsRejected() {
        QueueConfig config = config(Map.of("maintenance", new TitleProperties("Maintenance", "   ")));

        assertEquals(Set.of("titles[maintenance].subtitle"), propertyPaths(config),
                () -> "A whitespace-only subtitle was accepted, so the player would see an empty"
                        + " line under the title: " + violations(config));
    }

    @Test
    void missingTitleIsRejected() {
        QueueConfig config = config(Map.of("maintenance", new TitleProperties(null, "Back soon")));

        assertEquals(Set.of("titles[maintenance].title"), propertyPaths(config),
                () -> "The @NotBlank on title is not being enforced: " + violations(config));
    }

    @Test
    void aFailingEntryDoesNotMaskTheRestOfTheConfig() {
        QueueConfig config = config(Map.of(
                "maintenance", new TitleProperties("Maintenance", null),
                "default", new TitleProperties("Queue", "Please wait")));

        assertEquals(Set.of("titles[maintenance].subtitle"), propertyPaths(config),
                () -> "Only the offending entry should be reported: " + violations(config));
    }

    private static QueueConfig config(Map<String, TitleProperties> titles) {
        QueueConfig config = new QueueConfig();
        // realmType is @NotBlank on QueueConfig itself and would otherwise be the only violation,
        // which is what these assertions are not looking at.
        config.setRealmType("queue");
        config.setTitles(titles);
        return config;
    }

    private static Set<String> propertyPaths(QueueConfig config) {
        return violations(config).stream()
                .map(violation -> violation.getPropertyPath().toString())
                .collect(Collectors.toSet());
    }

    private static Set<ConstraintViolation<QueueConfig>> violations(QueueConfig config) {
        return validator.validate(config);
    }

}