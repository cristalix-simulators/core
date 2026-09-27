package dev.matswuuu.simulator.chat.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalTime;
import java.util.LinkedHashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AbstractMessageTest {

    @Test
    @DisplayName("a time carrying seconds is normalised to the start of its minute")
    void timeWithSecondsIsNormalisedToTheMinute() {
        // given
        NotificationMessage message = new NotificationMessage();

        // when
        message.setTimes(new LinkedHashSet<>(Set.of(LocalTime.of(12, 0, 30))));

        // then
        assertEquals(Set.of(LocalTime.of(12, 0)), message.getTimes());
    }

    @Test
    @DisplayName("a time carrying milliseconds is normalised to the start of its minute")
    void timeWithMillisecondsIsNormalisedToTheMinute() {
        // given
        NotificationMessage message = new NotificationMessage();

        // when
        message.setTimes(new LinkedHashSet<>(Set.of(LocalTime.of(23, 59, 59, 999_000_000))));

        // then
        assertEquals(Set.of(LocalTime.of(23, 59)), message.getTimes());
    }

    @Test
    @DisplayName("normalising several times can collapse duplicates")
    void normalisingCanCollapseDuplicates() {
        // given
        NotificationMessage message = new NotificationMessage();

        // when
        message.setTimes(new LinkedHashSet<>(Set.of(
                LocalTime.of(12, 0), LocalTime.of(12, 0, 1), LocalTime.of(12, 0, 59))));

        // then
        assertEquals(Set.of(LocalTime.of(12, 0)), message.getTimes());
    }

    @Test
    @DisplayName("a null time set is left alone so validation can reject it")
    void nullTimeSetIsLeftAlone() {
        // given
        NotificationMessage message = new NotificationMessage();

        // when
        message.setTimes(null);

        // then
        assertNull(message.getTimes());
    }

    @Test
    @DisplayName("a message without an explicit time set defaults to a mutable empty set")
    void messageWithoutExplicitTimesDefaultsToMutableEmptySet() {
        // given / when / then
        assertTrue(new NotificationMessage().getTimes().isEmpty());
        assertDoesNotThrow(() -> new NotificationMessage().getTimes().add(LocalTime.NOON),
                "the default set must stay mutable so callers can add to it");
    }
}
