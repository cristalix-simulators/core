package dev.matswuuu.simulator.requriement.config;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import dev.matswuuu.simulator.guide.requirement.BuyShopProductRequirement;
import dev.matswuuu.simulator.guide.requirement.GoToPointRequirement;
import dev.matswuuu.simulator.guide.requirement.InteractEntityRequirement;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        property = "type"
)
@JsonSubTypes({
        @JsonSubTypes.Type(value = ResourceRequirement.class, name = "resource"),
        @JsonSubTypes.Type(value = RebirthRequirement.class, name = "rebirth"),
        @JsonSubTypes.Type(value = InteractEntityRequirement.class, name = "interact-entity"),
        @JsonSubTypes.Type(value = GoToPointRequirement.class, name = "go-to-point"),
        @JsonSubTypes.Type(value = BuyShopProductRequirement.class, name = "buy-shop-product"),
})
@Data
public abstract class Requirement {

    private String id;

}
