package dev.matswuuu.simulator.requirement.config;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import dev.matswuuu.simulator.stat.FlatStat;
import dev.matswuuu.simulator.stat.PercentStat;

@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        property = "type"
)
@JsonSubTypes({
        @JsonSubTypes.Type(value = InteractEntityRequirement.class, name = "interact-entity"),
        @JsonSubTypes.Type(value = GoToPointRequirement.class, name = "go-to-point"),
        @JsonSubTypes.Type(value = TalkWithNpcRequirement.class, name = "talk-with-npc"),
})
public interface LocationRequirement {

    boolean isShowPathArrow();

    boolean isShowMarker();

    boolean isShowWaypointArrow();

}
