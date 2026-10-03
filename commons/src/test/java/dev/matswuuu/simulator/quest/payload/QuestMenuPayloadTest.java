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
     * predates this field has no {@code accepted} key, and it has to decode as "not accepted" so
     * the client renders every quest as available rather than failing to render the menu at all.
     */
    @Test
    void absentAccepted_decodesToFalseRatherThanFailing() {
        QuestMenuPayload.QuestData decoded =
                GSON.fromJson("{\"id\":\"honey-1\"}", QuestMenuPayload.QuestData.class);

        assertFalse(decoded.isAccepted(), "a payload without the key must read as not accepted");
    }

    /**
     * The client maps an accepted quest to {@code PARTIAL} only when it is not also completed, so
     * this vacuous case is load-bearing: an accepted quest with no requirements is complete, and
     * must read as completed rather than as in progress.
     */
    @Test
    void acceptedQuestWithNoRequirements_isCompleted() {
        assertTrue(quest(true).isCompleted(),
                "an accepted quest with no requirements satisfies every requirement vacuously");
    }
}
