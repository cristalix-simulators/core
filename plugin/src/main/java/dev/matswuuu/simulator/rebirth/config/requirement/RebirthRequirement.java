package dev.matswuuu.simulator.rebirth.config.requirement;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import lombok.Data;

@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        property = "type"
)
@JsonSubTypes({
        @JsonSubTypes.Type(value = ResourceRebirthRequirement.class, name = "resource"),
})
@Data
public abstract class RebirthRequirement {

}
