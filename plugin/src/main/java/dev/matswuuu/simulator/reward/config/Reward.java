package dev.matswuuu.simulator.reward.config;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import lombok.Data;

@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        property = "type"
)
@JsonSubTypes({
        @JsonSubTypes.Type(value = StatReward.class, name = "stat")
})
@Data
public abstract class Reward {

    public abstract boolean isAncestorTo(Reward reward);

}
