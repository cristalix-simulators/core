package dev.matswuuu.simulator.tutorial.hint;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import dev.matswuuu.simulator.stat.FlatStat;
import dev.matswuuu.simulator.stat.PercentStat;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        include = JsonTypeInfo.As.PROPERTY,
        property = "type"
)
@JsonSubTypes({
        @JsonSubTypes.Type(value = ElementHint.class, name = ElementHint.TYPE),
        @JsonSubTypes.Type(value = EntityHint.class, name = EntityHint.TYPE),
        @JsonSubTypes.Type(value = LocationHint.class, name = LocationHint.TYPE)
})
@Data
public abstract class Hint {

    @NotBlank
    private String handlerId;
    @NotBlank
    private String text;

}
