package dev.matswuuu.simulator.event.config;

import com.fasterxml.jackson.annotation.JsonTypeInfo;
import dev.matswuuu.config.bukkit.itemstack.ItemStackProperties;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;
import org.hibernate.validator.constraints.time.DurationMin;

import java.time.Duration;
import java.time.LocalTime;
import java.util.*;

@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        property = "type"
)
@Data
public abstract class EventProperties {

    @NotBlank
    private String id;
    @NotBlank
    private String displayName;
    @NotBlank
    private String description;
    @Positive
    private int minPlayers;
    @Positive
    private int maxPlayers;

    private int participationPointsReward;
    @NotEmpty
    private NavigableMap<@Positive Integer, @Positive Integer> pointsReward;

    @NotBlank
    private String previewTexture;
    @NotEmpty
    private List<@NotBlank String> tags;
    @NotEmpty
    private Set<@NotNull LocalTime> time;
    @DurationMin(minutes = 1)
    private Duration duration;
    @NotNull
    private ItemStackProperties titleItemStack;

    public LocalTime getNextTime() {
        LocalTime now = LocalTime.now();
        return Collections.min(time, Comparator.comparingLong(t -> {
            long seconds = Duration.between(now, t).toSeconds();
            return seconds >= 0 ? seconds : seconds + 24 * 60 * 60;
        }));
    }

    public int getPointsReward(int place) {
        return Optional.ofNullable(pointsReward.floorEntry(place))
                .map(Map.Entry::getValue)
                .orElse(0);
    }

}
