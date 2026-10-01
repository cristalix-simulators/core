package dev.matswuuu.simulator.quest.payload;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requirement.RequirementData;
import dev.matswuuu.simulator.requirement.RequirementDescription;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class QuestHudPayloadTest {

    private static final Gson GSON = new GsonBuilder().create();

    private static RequirementData requirement(String displayName, double required, double completed) {
        RequirementDescription description = new RequirementDescription();
        description.setDisplayName(displayName);
        RequirementData data = new RequirementData();
        data.setDescription(description);
        data.setRequired(new BigNumber(required));
        data.setCompleted(new BigNumber(completed));
        data.setProgress(completed / required);
        return data;
    }

    @Test
    void roundTrip_preservesQuestsAndRequirements() {
        QuestHudPayload payload = new QuestHudPayload(Collections.singletonList(
                new QuestHudPayload.Quest("honey-1", "Собрать мёд",
                        Arrays.asList(requirement("Мёд", 2000, 500)))
        ));

        QuestHudPayload decoded = GSON.fromJson(GSON.toJson(payload), QuestHudPayload.class);

        assertEquals(1, decoded.getQuests().size());
        QuestHudPayload.Quest quest = decoded.getQuests().get(0);
        assertEquals("honey-1", quest.getId());
        assertEquals("Собрать мёд", quest.getDisplayName());
        assertEquals(1, quest.getRequirements().size());

        RequirementData decodedRequirement = quest.getRequirements().get(0);
        assertNotNull(decodedRequirement.getDescription());
        assertEquals("Мёд", decodedRequirement.getDescription().getDisplayName());
        assertEquals(2000, decodedRequirement.getRequired().toDouble());
        assertEquals(500, decodedRequirement.getCompleted().toDouble());
    }

    @Test
    void emptyPayload_decodesToEmptyList() {
        QuestHudPayload decoded = GSON.fromJson(GSON.toJson(new QuestHudPayload()), QuestHudPayload.class);

        assertNotNull(decoded.getQuests());
        assertEquals(0, decoded.getQuests().size());
    }

    @Test
    void key_isStableAcrossTheWire() {
        assertEquals("quest-hud", QuestHudPayload.KEY);
    }
}