package dev.matswuuu.simulator.event;

import com.google.gson.JsonObject;
import lombok.Builder;
import lombok.Data;

@Builder
@Data
public class EventSettings {

    private final String type;
    private final int minPlayers;
    private final int maxPlayers;
    private final JsonObject metadata;

    public static String getArenaName(String profile) {
        return "mtsw-simulator-event-" + profile;
    }

}
