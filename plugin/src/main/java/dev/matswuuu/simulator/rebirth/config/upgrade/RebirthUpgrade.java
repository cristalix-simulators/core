package dev.matswuuu.simulator.rebirth.config.upgrade;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import lombok.Data;

@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        property = "type"
)
@JsonSubTypes({
        @JsonSubTypes.Type(value = StatRebirthUpgrade.class, name = "stat"),
})
@Data
public abstract class RebirthUpgrade {

    public abstract boolean isAncestorTo(RebirthUpgrade upgrade);

}
