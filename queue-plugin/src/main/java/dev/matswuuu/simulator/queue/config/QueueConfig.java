package dev.matswuuu.simulator.queue.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.List;

@Data
public class QueueConfig {

    @NotBlank
    private String realmType;
    @NotBlank
    private String groupName;
    private List<Integer> bounds = List.of();
    @Min(1)
    private int minLimit = 20;
    @Min(1)
    private int maxLimit = 100;
    @Min(1)
    private int limitPerRealm = 20;

    public int getLimit(int realms) {
        return Math.clamp((long) realms * limitPerRealm, minLimit, maxLimit);
    }

}
