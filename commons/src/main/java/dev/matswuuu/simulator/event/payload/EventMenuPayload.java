package dev.matswuuu.simulator.event.payload;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.event.EventState;
import lombok.Data;

import java.util.List;

@Data
public class EventMenuPayload {

    public static final String OPEN_MENU = "sim:event-open";
    public static final String REGISTER_REQUEST = "sim:event-register";

    @SerializedName("eventId")
    private String eventId;
    @SerializedName("events")
    private List<EventInfo> events;

    @Data
    public static class EventInfo {

        @SerializedName("eventId")
        private String eventId;
        @SerializedName("displayName")
        private String displayName;
        @SerializedName("description")
        private String description;
        @SerializedName("previewTexture")
        private String previewTexture;
        @SerializedName("tags")
        private List<String> tags;
        @SerializedName("state")
        private EventState state;
        @SerializedName("timeLeft")
        private long timeLeft;

    }

}
