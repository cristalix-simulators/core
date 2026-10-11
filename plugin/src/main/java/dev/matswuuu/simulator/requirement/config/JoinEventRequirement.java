package dev.matswuuu.simulator.requirement.config;

import jakarta.validation.constraints.Min;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class JoinEventRequirement extends Requirement {

    public static final String EVENT_ID = "eventId";

    /**
     * Joined event id. Null means any event.
     */
    private String eventId;

    @Min(1)
    private int times;

}
