package dev.matswuuu.simulator.event.payload;

import dev.matswuuu.simulator.event.EventState;
import lombok.Data;

import java.util.List;

@Data
public class EventMenuPayload {

    public static final String OPEN_MENU = "sim:event-open";
    public static final String REGISTER_REQUEST = "sim:event-register";

    private String eventId;
    private List<EventInfo> events;

    @Data
    public static class EventInfo {

        private String eventId;
        private String displayName;
        private String description;
        private String previewTexture;
        private List<String> tags;
        private EventState state;
        private long timeLeft;

    }

}
