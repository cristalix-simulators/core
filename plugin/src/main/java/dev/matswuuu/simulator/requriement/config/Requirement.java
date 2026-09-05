package dev.matswuuu.simulator.requriement.config;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        property = "type"
)
@JsonSubTypes({
        @JsonSubTypes.Type(value = ResourceRequirement.class, name = "resource"),
        @JsonSubTypes.Type(value = RebirthRequirement.class, name = "rebirth"),
})
@Data
public abstract class Requirement {

}
