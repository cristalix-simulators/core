package dev.matswuuu.simulator.event;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EventDataRegistrationTest {

    @Test
    @DisplayName("the first registration of a player is accepted")
    void firstRegistrationIsAccepted() {
        // given
        EventData eventData = new EventData(null);

        // when / then
        assertTrue(eventData.registerOnce(UUID.randomUUID()));
    }

    @Test
    @DisplayName("re-registering for the same event is rejected so progress cannot be farmed")
    void repeatedRegistrationIsRejected() {
        // given
        EventData eventData = new EventData(null);
        UUID playerId = UUID.randomUUID();
        eventData.registerOnce(playerId);

        // when / then
        assertFalse(eventData.registerOnce(playerId));
        assertFalse(eventData.registerOnce(playerId));
    }

    @Test
    @DisplayName("a different player is still accepted after another player registered")
    void differentPlayerIsAccepted() {
        // given
        EventData eventData = new EventData(null);
        eventData.registerOnce(UUID.randomUUID());

        // when / then
        assertTrue(eventData.registerOnce(UUID.randomUUID()));
    }

}
