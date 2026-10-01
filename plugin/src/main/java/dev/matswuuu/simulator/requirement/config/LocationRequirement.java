package dev.matswuuu.simulator.requirement.config;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import dev.matswuuu.simulator.requirement.config.world.GoToPointRequirement;
import dev.matswuuu.simulator.requirement.config.world.TalkWithNpcRequirement;

@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        property = "type"
)
@JsonSubTypes({
        @JsonSubTypes.Type(value = GoToPointRequirement.class, name = "go-to-point"),
        @JsonSubTypes.Type(value = TalkWithNpcRequirement.class, name = "talk-with-npc"),
})
public interface LocationRequirement {

    boolean isShowPathArrow();

    boolean isShowMarker();

    boolean isShowWaypointArrow();

}
