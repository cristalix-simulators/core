package dev.matswuuu.simulator.quest.payload;

import dev.matswuuu.simulator.requirement.RequirementData;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * The quests a player can currently work on, as the quest HUD renders them.
 *
 * <p>Flatter than {@link QuestMenuPayload}: the HUD needs no rewards, parents, or node settings.
 * Requirement order is stable because the server sorts by requirement id before emitting — see
 * {@code QuestHudProvider}.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class QuestHudPayload {

    /**
     * Key under which this payload travels in {@code UpdateHudPayload}.
     * Shared by the server provider registration and the client updater registration.
     */
    public static final String KEY = "quest-hud";

    private List<Quest> quests = new ArrayList<>();

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Quest {

        private String id;
        private String displayName;
        private List<RequirementData> requirements = new ArrayList<>();
    }

}