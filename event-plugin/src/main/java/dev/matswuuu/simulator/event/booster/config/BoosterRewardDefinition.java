package dev.matswuuu.simulator.event.booster.config;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        property = "type"
)
@JsonSubTypes({
        @JsonSubTypes.Type(value = EffectBoosterRewardDefinition.class, name = EffectBoosterRewardDefinition.TYPE)
})
public abstract class BoosterRewardDefinition {

    public abstract String getType();

}
