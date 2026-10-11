package dev.matswuuu.simulator.game.booster.config;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import dev.matswuuu.simulator.game.booster.StatBoosterItem;

@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        property = "type"
)
@JsonSubTypes({
        @JsonSubTypes.Type(value = StatBoosterItemDefinition.class, name = StatBoosterItem.TYPE)
})
public abstract class BoosterItemDefinitionMixin {

}
