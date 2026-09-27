package dev.matswuuu.simulator.chat.config;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalTime;
import java.time.ZoneId;
import java.util.LinkedHashSet;
import java.util.Set;

@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        property = "type"
)
@JsonSubTypes({
        @JsonSubTypes.Type(value = NotificationMessage.class, name = NotificationMessage.TYPE),
        @JsonSubTypes.Type(value = ChatMessage.class, name = ChatMessage.TYPE)
})
@Data
public abstract class AbstractMessage {

    @NotBlank
    private String id;
    @NotNull
    private Set<LocalTime> times = new LinkedHashSet<>();
    @NotNull
    private ZoneId zone = ZoneId.of("Europe/Moscow");

}
