package dev.matswuuu.simulator.quest.payload;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import org.junit.jupiter.api.Test;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QuestMenuPayloadTest {

    private static final Gson GSON = new GsonBuilder().create();

    private static QuestMenuPayload.QuestData quest(boolean accepted) {
        return new QuestMenuPayload.QuestData("honey-1", "Honey", Collections.emptyList(),
                Collections.emptyList(), Collections.emptyList(), null, accepted);
    }

    @Test
    void roundTrip_preservesAccepted() {
        QuestMenuPayload.QuestData decoded =
                GSON.fromJson(GSON.toJson(quest(true)), QuestMenuPayload.QuestData.class);

        assertTrue(decoded.isAccepted(), "the accepted flag must survive the round trip");
    }

    @Test
    void roundTrip_preservesNotAccepted() {
        QuestMenuPayload.QuestData decoded =
                GSON.fromJson(GSON.toJson(quest(false)), QuestMenuPayload.QuestData.class);

        assertFalse(decoded.isAccepted(), "an unaccepted quest must not decode as accepted");
    }

    /**
     * Pins the documented Gson behaviour rather than our preference: a payload from a server that
     * predates this field has no {@code accepted} key, and it has to decode rather than fail. So it
     * decodes as "nothing accepted": no node reads as {@code PARTIAL}, and every quest falls back
     * to the parent-availability rule.
     */
    @Test
    void absentAccepted_decodesToFalseRatherThanFailing() {
        QuestMenuPayload.QuestData decoded =
                GSON.fromJson("{\"id\":\"honey-1\"}", QuestMenuPayload.QuestData.class);

        assertFalse(decoded.isAccepted(), "a payload without the key must read as not accepted");
    }

    /**
     * Pins the wire key itself, not just that encode and decode agree: Gson uses the field name on
     * both sides, so a rename would still round-trip. The client decodes this key by name, and
     * {@code QuestHudPayloadTest} establishes the idiom.
     */
    @Test
    void serializedShape_namesTheWireKeyAccepted() {
        String json = GSON.toJson(quest(true));

        assertTrue(json.contains("\"accepted\""), "the wire must carry the key `accepted`: " + json);
    }

    /**
     * Pins that {@code isCompleted()} is vacuously true on an empty requirement list. The flag
     * passed here is decorative: {@code isCompleted()} never reads it, and the assertion holds for
     * {@code quest(false)} identically. What the case establishes is the precondition the later
     * client mapping relies on, because that mapping checks completion before acceptance.
     */
    @Test
    void acceptedQuestWithNoRequirements_isCompleted() {
        assertTrue(quest(true).isCompleted(),
                "an accepted quest with no requirements satisfies every requirement vacuously");
    }
}
