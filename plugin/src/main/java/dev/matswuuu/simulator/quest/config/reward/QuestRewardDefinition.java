package dev.matswuuu.simulator.quest.config.reward;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import lombok.Data;

@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        property = "type"
)
@JsonSubTypes({
        @JsonSubTypes.Type(value = GameObjectRewardDefinition.class, name = "gameObject")
})
@Data
public abstract class QuestRewardDefinition {

}
