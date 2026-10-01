package dev.matswuuu.simulator.quest.hud;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
        String afterFirst = data.toString();
        state.save(data);

        // Reloading cannot catch a duplicated entry on its own, because load funnels every id
        // through a Set. Comparing the serialized form is what pins that save replaces the key.
        assertEquals(afterFirst, data.toString(), "a second save must not change the serialized form");
        assertEquals(1, data.getAsJsonObject("questHud").getAsJsonArray("hidden").size(),
                "saving twice must not duplicate entries");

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

    @Test
    void objectEntryInHidden_isSkippedWithoutThrowing() {
        QuestHudState state = loaded("{\"questHud\":{\"hidden\":[{}]}}");

        assertTrue(state.isPinned("a"));
        assertFalse(state.isCollapsed("a"));
    }

    @Test
    void nullEntryInHidden_isSkippedWithoutThrowing() {
        QuestHudState state = loaded("{\"questHud\":{\"hidden\":[null]}}");

        assertTrue(state.isPinned("a"));
        assertFalse(state.isCollapsed("a"));
    }

    @Test
    void malformedEntriesCollapsed_areSkippedWithoutThrowing() {
        // Asserting only the defaults would read the same as "collapsed was never looked at", so
        // the valid id sitting after the bad entries proves the field was read and partly kept.
        QuestHudState state = loaded("{\"questHud\":{\"hidden\":[null,{}],\"collapsed\":[\"c\",{},null]}}");

        assertTrue(state.isPinned("a"));
        assertFalse(state.isCollapsed("a"));

        assertTrue(state.isCollapsed("c"));
    }

    @Test
    void mixedArray_keepsValidIdsAndSkipsTheRest() {
        // The whole point of skipping the bad entries is that the good ones around them still land.
        QuestHudState state = loaded("{\"questHud\":{\"hidden\":[\"a\",null,{},\"b\"],\"collapsed\":[{},null,\"c\"]}}");

        assertFalse(state.isPinned("a"));
        assertFalse(state.isPinned("b"));
        assertTrue(state.isPinned("c"));

        assertTrue(state.isCollapsed("c"));
        assertFalse(state.isCollapsed("a"));
    }

    @Test
    void secondLoad_replacesRatherThanMerges() {
        QuestHudState state = loaded("{\"questHud\":{\"hidden\":[\"a\"],\"collapsed\":[\"b\"]}}");
        // Diverge from the first document in every direction, so anything the second load failed to
        // clear shows up as a surviving id rather than as an id that happens to look right.
        state.setPinned("a", true);
        state.toggleCollapsed("b");
        state.setPinned("ghost", false);
        state.toggleCollapsed("ghost");
        assertFalse(state.isPinned("ghost"));
        assertTrue(state.isCollapsed("ghost"));

        state.load(JsonParser.parseString("{\"questHud\":{\"hidden\":[\"c\"]}}").getAsJsonObject());

        assertFalse(state.isPinned("c"));
        assertTrue(state.isPinned("a"));
        assertTrue(state.isPinned("ghost"));
        assertFalse(state.isCollapsed("b"));
        assertFalse(state.isCollapsed("ghost"));
    }

    @Test
    void secondLoadOfEmptyDocument_clearsPreviousState() {
        // Nothing saved means everything pinned and expanded, so a load that finds no state at all
        // has to reset too rather than leave the previous document's ids in place.
        QuestHudState state = loaded("{\"questHud\":{\"hidden\":[\"a\"],\"collapsed\":[\"a\"]}}");
        assertFalse(state.isPinned("a"));
        assertTrue(state.isCollapsed("a"));

        state.load(new JsonObject());

        assertTrue(state.isPinned("a"));
        assertFalse(state.isCollapsed("a"));
    }

    @Test
    void loadOfNullDocument_clearsPreviousState() {
        // The null half of the same rule: a caller with no document to hand is in the "nothing
        // saved" case, so it must reset rather than keep whatever was in memory.
        QuestHudState state = loaded("{\"questHud\":{\"hidden\":[\"a\"],\"collapsed\":[\"a\"]}}");
        assertFalse(state.isPinned("a"));
        assertTrue(state.isCollapsed("a"));

        state.load(null);

        assertTrue(state.isPinned("a"));
        assertFalse(state.isCollapsed("a"));
    }

    @Test
    void saveToNullDocument_isIgnoredAndKeepsState() {
        // load absorbs a null document, so save must not be the half of the pair that throws.
        QuestHudState state = new QuestHudState();
        state.setPinned("a", false);

        state.save(null);

        assertFalse(state.isPinned("a"));
    }

    @Test
    void nullQuestIdOnWrite_isIgnored() {
        QuestHudState state = new QuestHudState();
        state.setPinned(null, false);
        state.toggleCollapsed(null);

        // A Set would happily hold the null, but load skips it, so storing one would write an entry
        // that silently comes back pinned. The write path refuses it instead.
        assertTrue(state.isPinned(null));
        assertFalse(state.isCollapsed(null));

        JsonObject data = new JsonObject();
        state.save(data);

        assertEquals(0, data.getAsJsonObject("questHud").getAsJsonArray("hidden").size());
        assertEquals(0, data.getAsJsonObject("questHud").getAsJsonArray("collapsed").size());
    }

    @Test
    void nullHiddenAndCollapsedValues_fallBackToDefaults() {
        // A bare null field is not an array, so the field guard covers it before the element guard
        // is ever reached.
        QuestHudState state = loaded("{\"questHud\":{\"hidden\":null,\"collapsed\":null}}");

        assertTrue(state.isPinned("a"));
        assertFalse(state.isCollapsed("a"));
    }

    @Test
    void duplicateIds_collapseToOneEntry() {
        // The LinkedHashSet is what makes a repeated id harmless, and it keeps first-seen order, so
        // a hand-edited file with duplicates re-saves as a single entry.
        QuestHudState state = loaded("{\"questHud\":{\"hidden\":[\"a\",\"a\",\"a\"]}}");
        assertFalse(state.isPinned("a"));

        JsonObject data = new JsonObject();
        state.save(data);

        JsonArray hidden = data.getAsJsonObject("questHud").getAsJsonArray("hidden");
        assertEquals(1, hidden.size());
        assertEquals("a", hidden.get(0).getAsString());
    }
}
