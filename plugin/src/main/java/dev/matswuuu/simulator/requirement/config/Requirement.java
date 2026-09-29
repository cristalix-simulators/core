package dev.matswuuu.simulator.requirement.config;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import dev.matswuuu.simulator.guide.requirement.AwakeObjectRequirement;
import dev.matswuuu.simulator.guide.requirement.BuyShopProductRequirement;
import dev.matswuuu.simulator.guide.requirement.GoToPointRequirement;
import dev.matswuuu.simulator.guide.requirement.InteractEntityRequirement;
import dev.matswuuu.simulator.guide.requirement.OpenLootBoxRequirement;
import dev.matswuuu.simulator.guide.requirement.TalkWithNpcRequirement;
import dev.matswuuu.simulator.util.Description;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        property = "type"
)
@JsonSubTypes({
        @JsonSubTypes.Type(value = ResourceRequirement.class, name = "resource"),
        @JsonSubTypes.Type(value = RebirthRequirement.class, name = "rebirth"),
        @JsonSubTypes.Type(value = RebornRequirement.class, name = "reborn"),
        @JsonSubTypes.Type(value = TeleportToWorldRequirement.class, name = "teleport-to-world"),
        @JsonSubTypes.Type(value = CompleteQuestRequirement.class, name = "complete-quest"),
        @JsonSubTypes.Type(value = JoinEventRequirement.class, name = "join-event"),
        @JsonSubTypes.Type(value = InteractEntityRequirement.class, name = "interact-entity"),
        @JsonSubTypes.Type(value = GoToPointRequirement.class, name = "go-to-point"),
        @JsonSubTypes.Type(value = BuyShopProductRequirement.class, name = "buy-shop-product"),
        @JsonSubTypes.Type(value = TalkWithNpcRequirement.class, name = "talk-with-npc"),
        @JsonSubTypes.Type(value = OpenLootBoxRequirement.class, name = "open-loot-box"),
        @JsonSubTypes.Type(value = AwakeObjectRequirement.class, name = "awake-object"),
})
@Data
public abstract class Requirement {

    private String id;
    private Description description = Description.builder().build();

}
