package dev.matswuuu.simulator.upgrade.config;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        property = "type"
)
@JsonSubTypes({
        @JsonSubTypes.Type(value = StatUpgrade.class, name = "stat")
})
@Data
public abstract class Upgrade {

    public abstract boolean isAncestorTo(Upgrade upgrade);

}
