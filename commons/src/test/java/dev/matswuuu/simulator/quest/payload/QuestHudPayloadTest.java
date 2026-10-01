package dev.matswuuu.simulator.quest.payload;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QuestHudPayloadTest {

    private static final Gson GSON = new GsonBuilder().create();

    /** Written as escapes: the root build passes no -encoding, so a literal here would depend on the JVM's charset. */
    private static final String QUEST_NAME = "\u0421\u043E\u0431\u0440\u0430\u0442\u044C \u043C\u0451\u0434";
    private static final String REQUIREMENT_NAME = "\u041C\u0451\u0434";
    private static final String PROGRESS_TEXT = "\u00A7c500\u00A7r \u0438\u0437 \u00A7c2K\u00A7r";

    @Test
    void roundTrip_preservesQuestsAndRequirements() {
        QuestHudPayload payload = new QuestHudPayload(Collections.singletonList(
                new QuestHudPayload.Quest("honey-1", QUEST_NAME,
                        Arrays.asList(new QuestHudPayload.Requirement(REQUIREMENT_NAME, 0.25, PROGRESS_TEXT)))
        ));

        QuestHudPayload decoded = GSON.fromJson(GSON.toJson(payload), QuestHudPayload.class);

        assertEquals(1, decoded.getQuests().size(), "the quest must survive the round trip");
        QuestHudPayload.Quest quest = decoded.getQuests().get(0);
        assertEquals("honey-1", quest.getId(), "the quest id must survive the round trip");
        assertEquals(QUEST_NAME, quest.getDisplayName(), "non-ASCII display names must survive Gson");
        assertEquals(1, quest.getRequirements().size(), "requirements must survive the round trip");

        QuestHudPayload.Requirement requirement = quest.getRequirements().get(0);
        assertEquals(REQUIREMENT_NAME, requirement.getDisplayName(), "the requirement name must survive the round trip");
        assertEquals(0.25, requirement.getProgress(), 1e-9, "the progress fraction must survive the round trip");
        assertEquals(PROGRESS_TEXT, requirement.getProgressText(), "the formatted line must survive the round trip");
    }

    @Test
    void emptyPayload_decodesToEmptyList() {
        QuestHudPayload decoded = GSON.fromJson(GSON.toJson(new QuestHudPayload()), QuestHudPayload.class);

        assertNotNull(decoded.getQuests(), "an empty payload must still decode a list");
        assertEquals(0, decoded.getQuests().size(), "an empty payload must decode to no quests");
    }

    @Test
    void key_isStableAcrossTheWire() {
        assertEquals("quest-hud", QuestHudPayload.KEY);
    }

    /**
     * Pins the wire shape itself, not just that encode and decode agree: a payload of the wrong shape would
     * still round-trip. {@code mantissa}/{@code exponent} are the {@code BigNumber} fields and must never
     * reappear - their presence would give the payload identity equality and defeat the server's HUD
     * change detection.
     */
    @Test
    void serializedShape_carriesTheThreeRequirementFieldsAndNoBigNumber() {
        QuestHudPayload payload = new QuestHudPayload(Collections.singletonList(
                new QuestHudPayload.Quest("honey-1", QUEST_NAME,
                        Arrays.asList(new QuestHudPayload.Requirement(REQUIREMENT_NAME, 0.25, PROGRESS_TEXT)))
        ));

        String json = GSON.toJson(payload);

        assertTrue(json.contains("\"displayName\""), "the wire must carry displayName: " + json);
        assertTrue(json.contains("\"progress\""), "the wire must carry progress: " + json);
        assertTrue(json.contains("\"progressText\""), "the wire must carry progressText: " + json);
        assertFalse(json.contains("mantissa"), "BigNumber must not reach the wire: " + json);
        assertFalse(json.contains("exponent"), "BigNumber must not reach the wire: " + json);
    }

    /** Pins the documented Gson behaviour: absent keys decode to defaults instead of failing. */
    @Test
    void partialJson_decodesWithDefaultsRatherThanFailing() {
        QuestHudPayload decoded = GSON.fromJson(
                "{\"quests\":[{\"id\":\"honey-1\",\"requirements\":[{}]}]}", QuestHudPayload.class);

        assertEquals(1, decoded.getQuests().size(), "a partial payload must still decode");
        QuestHudPayload.Requirement requirement = decoded.getQuests().get(0).getRequirements().get(0);
        assertNotNull(requirement, "an empty requirement object must still materialise");
        assertEquals(0.0, requirement.getProgress(), 1e-9, "an absent progress key must default to zero");
        assertNull(requirement.getProgressText(), "an absent progressText key must default to null");
    }
}
