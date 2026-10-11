package dev.matswuuu.simulator.chat.config;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;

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

    /**
     * Normalises every time to the start of its minute. Checks run on whole minutes, so a
     * configured second or millisecond would never match and the message would never fire.
     */
    public void setTimes(Set<LocalTime> times) {
        if (times == null) {
            this.times = null;
            return;
        }
        this.times = times.stream()
                .map(time -> time.truncatedTo(ChronoUnit.MINUTES))
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

}
