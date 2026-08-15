package dev.matswuuu.simulator.quest.config.requirement;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        property = "type"
)
@JsonSubTypes({
        @JsonSubTypes.Type(value = BooleanRequirementDefinition.class, name = "boolean"),
        @JsonSubTypes.Type(value = NumberRequirementDefinition.class, name = "number")
})
@Data
public abstract class QuestRequirementDefinition {

    @NotBlank
    private String id;

}
