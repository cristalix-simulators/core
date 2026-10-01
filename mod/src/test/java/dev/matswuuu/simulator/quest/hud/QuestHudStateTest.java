package dev.matswuuu.simulator.quest.hud;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QuestHudStateTest {

    private static QuestHudState loaded(String json) {
        QuestHudState state = new QuestHudState();
        state.load(JsonParser.parseString(json).getAsJsonObject());
        return state;
    }

    @Test
    void absentState_defaultsToPinnedAndExpanded() {
        QuestHudState state = loaded("{}");

        assertTrue(state.isPinned("a"));
        assertFalse(state.isCollapsed("a"));
    }

    @Test
    void emptyStateObject_defaultsToPinnedAndExpanded() {
        QuestHudState state = loaded("{\"questHud\":{}}");

        assertTrue(state.isPinned("a"));
        assertFalse(state.isCollapsed("a"));
    }

    @Test
    void hiddenQuest_isUnpinned() {
        QuestHudState state = loaded("{\"questHud\":{\"hidden\":[\"a\"]}}");

        assertFalse(state.isPinned("a"));
        assertTrue(state.isPinned("b"));
    }

    @Test
    void collapsedQuest_isCollapsed() {
        QuestHudState state = loaded("{\"questHud\":{\"collapsed\":[\"a\"]}}");

        assertTrue(state.isCollapsed("a"));
        assertFalse(state.isCollapsed("b"));
    }

    @Test
    void pinAndCollapse_areIndependent() {
        QuestHudState state = new QuestHudState();

        state.setPinned("a", false);
        state.toggleCollapsed("a");

        assertFalse(state.isPinned("a"));
        assertTrue(state.isCollapsed("a"));
    }

    @Test
    void toggleCollapsed_flipsBothWays() {
        QuestHudState state = new QuestHudState();

        state.toggleCollapsed("a");
        assertTrue(state.isCollapsed("a"));

        state.toggleCollapsed("a");
        assertFalse(state.isCollapsed("a"));
    }

    @Test
    void setPinned_true_clearsHidden() {
        QuestHudState state = new QuestHudState();
        state.setPinned("a", false);
        state.setPinned("a", true);

        assertTrue(state.isPinned("a"));
    }

    @Test
    void roundTrip_preservesHiddenAndCollapsed() {
        QuestHudState state = new QuestHudState();
        state.setPinned("hidden-quest", false);
        state.toggleCollapsed("flat-quest");

        JsonObject data = new JsonObject();
        state.save(data);

        QuestHudState restored = new QuestHudState();
        restored.load(data);

        assertFalse(restored.isPinned("hidden-quest"));
        assertTrue(restored.isCollapsed("flat-quest"));
        assertTrue(restored.isPinned("flat-quest"));
        assertFalse(restored.isCollapsed("hidden-quest"));
    }

    @Test
    void savingTwice_doesNotDuplicateEntries() {
        QuestHudState state = new QuestHudState();
        state.setPinned("a", false);

        JsonObject data = new JsonObject();
        state.save(data);
        state.save(data);

        QuestHudState restored = new QuestHudState();
        restored.load(data);

        assertFalse(restored.isPinned("a"));
    }

    @Test
    void malformedArray_fallsBackToDefaults() {
        QuestHudState state = loaded("{\"questHud\":{\"hidden\":\"not-an-array\"}}");

        assertTrue(state.isPinned("a"));
        assertFalse(state.isCollapsed("a"));
    }

    @Test
    void unknownIdsInState_doNotBreakResolution() {
        QuestHudState state = loaded("{\"questHud\":{\"hidden\":[\"ghost\"],\"collapsed\":[\"ghost\"]}}");

        assertTrue(state.isPinned("a"));
        assertFalse(state.isCollapsed("a"));
    }
}
