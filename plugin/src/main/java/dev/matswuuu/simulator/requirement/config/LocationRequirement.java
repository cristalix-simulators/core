package dev.matswuuu.simulator.requirement.config;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import dev.matswuuu.simulator.requirement.config.world.GoToPointRequirement;

@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        property = "type"
)
@JsonSubTypes({
        @JsonSubTypes.Type(value = GoToPointRequirement.class, name = "go-to-point"),
})
public interface LocationRequirement {

    boolean isShowPathArrow();

    boolean isShowMarker();

    boolean isShowWaypointArrow();

}
