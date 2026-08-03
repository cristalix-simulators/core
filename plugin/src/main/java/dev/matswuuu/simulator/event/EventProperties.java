package dev.matswuuu.simulator.event;

import dev.matswuuu.config.bukkit.itemstack.ItemStackProperties;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NonNull;

import java.time.Duration;
import java.time.LocalTime;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

@Data
public class EventProperties {

    @NotBlank
    private String id;
    @NotBlank
    private String displayName;
    @NotBlank
    private String description;
    @NotBlank
    private String previewTexture;
    @NotEmpty
    private List<@NotBlank String> tags;
    @NotEmpty
    private Set<@NonNull LocalTime> time;
    @NotNull
    private ItemStackProperties titleItemStack;

    public int getMinDifference() {
        int now = LocalTime.now().toSecondOfDay();
        int minDiff = Integer.MAX_VALUE;
        for (LocalTime time : time) {
            int diff = (time.toSecondOfDay() - now + 86400) % 86400;
            if (diff < minDiff) {
                minDiff = diff;
            }
        }
        return minDiff;
    }

    public LocalTime getNextTime() {
        LocalTime now = LocalTime.now();
        return Collections.min(time, Comparator.comparingLong(t -> {
            long seconds = Duration.between(now, t).toSeconds();
            return seconds >= 0 ? seconds : seconds + 24 * 60 * 60;
        }));
    }

}
