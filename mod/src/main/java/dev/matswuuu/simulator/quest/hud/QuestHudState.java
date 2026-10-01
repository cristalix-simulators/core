package dev.matswuuu.simulator.quest.hud;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Which quest HUD cards the player has hidden, and which they have folded down to their title.
 *
 * <p>Presentation state, not game state: the server still owns every quest's content, so this can
 * live client-side without the client becoming authoritative. Persisted through
 * {@code SimulatorMod.get().getData()}, the same store {@code NotificationService} uses for its
 * history.
 *
 * <p>Ids for quests that no longer exist are kept rather than pruned. That is deliberate: the
 * entries here are only ever the player's own toggles, so the sets stay small in practice, and
 * dropping stale ids would mean depending on a quest list this class has no business knowing
 * about. It is the only path here that can grow over time.
 */
public class QuestHudState {

    private static final String KEY = "questHud";
    private static final String HIDDEN = "hidden";
    private static final String COLLAPSED = "collapsed";

    private final Set<String> hidden = new LinkedHashSet<>();
    private final Set<String> collapsed = new LinkedHashSet<>();

    /**
     * Replaces the current state with whatever the document holds, so repeated loads cannot
     * accumulate. A document without a usable {@code questHud} object means "nothing saved", which
     * is the same as everything pinned and expanded.
     */
    public void load(JsonObject data) {
        hidden.clear();
        collapsed.clear();
        if (data == null || !data.has(KEY) || !data.get(KEY).isJsonObject()) {
            return;
        }
        JsonObject state = data.getAsJsonObject(KEY);
        readInto(state, HIDDEN, hidden);
        readInto(state, COLLAPSED, collapsed);
    }

    private static void readInto(JsonObject state, String field, Set<String> target) {
        if (!state.has(field) || !state.get(field).isJsonArray()) {
            return;
        }
        for (JsonElement element : state.getAsJsonArray(field)) {
            // Only quest ids belong here, and getAsString() throws on anything that is not a
            // primitive, so a hand-edited object or null entry would abort the whole load. Skip
            // them and keep the ids around them.
            if (!element.isJsonPrimitive()) {
                continue;
            }
            target.add(element.getAsString());
        }
    }

    public void save(JsonObject data) {
        if (data == null) {
            return;
        }
        JsonObject state = new JsonObject();
        state.add(HIDDEN, toArray(hidden));
        state.add(COLLAPSED, toArray(collapsed));
        data.add(KEY, state);
    }

    private static JsonArray toArray(Set<String> values) {
        JsonArray array = new JsonArray();
        for (String value : values) {
            array.add(value);
        }
        return array;
    }

    /**
     * A card is pinned unless the player hid it, so this is the negation of a membership test in
     * {@code hidden} rather than a lookup of its own. The polarity is load-bearing: callers read it
     * directly to decide whether to draw the card.
     */
    public boolean isPinned(String questId) {
        return !hidden.contains(questId);
    }

    public boolean isCollapsed(String questId) {
        return collapsed.contains(questId);
    }

    public void setPinned(String questId, boolean pinned) {
        // A null id is dropped rather than stored, because load skips it anyway: accepting it here
        // would write an entry that silently comes back as pinned.
        if (questId == null) {
            return;
        }
        if (pinned) {
            hidden.remove(questId);
        } else {
            hidden.add(questId);
        }
    }

    public void toggleCollapsed(String questId) {
        if (questId == null) {
            return;
        }
        if (!collapsed.remove(questId)) {
            collapsed.add(questId);
        }
    }
}
