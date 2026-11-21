package dev.matswuuu.simulator.requirement.config;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import dev.matswuuu.simulator.requirement.config.rebirth.RebirthRequirement;
import dev.matswuuu.simulator.requirement.config.rebirth.RebornRequirement;
import dev.matswuuu.simulator.requirement.config.world.GoToPointRequirement;
import dev.matswuuu.simulator.requirement.config.world.TalkWithNpcRequirement;
import dev.matswuuu.simulator.requirement.config.world.TeleportToWorldRequirement;
import dev.matswuuu.simulator.requirement.config.world.WorldRequirement;
import lombok.Data;

@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        property = "type"
)
@JsonSubTypes({
        @JsonSubTypes.Type(value = ResourceRequirement.class, name = "resource"),
        @JsonSubTypes.Type(value = CollectResourceRequirement.class, name = "collect-resource"),
        @JsonSubTypes.Type(value = RebirthRequirement.class, name = "rebirth"),
        @JsonSubTypes.Type(value = RebornRequirement.class, name = "reborn"),
        @JsonSubTypes.Type(value = TeleportToWorldRequirement.class, name = "teleport-to-world"),
        @JsonSubTypes.Type(value = CompleteQuestRequirement.class, name = "complete-quest"),
        @JsonSubTypes.Type(value = JoinEventRequirement.class, name = "join-event"),
        @JsonSubTypes.Type(value = GoToPointRequirement.class, name = "go-to-point"),
        @JsonSubTypes.Type(value = BuyShopProductRequirement.class, name = "buy-shop-product"),
        @JsonSubTypes.Type(value = TalkWithNpcRequirement.class, name = "talk-with-npc"),
        @JsonSubTypes.Type(value = OpenLootBoxRequirement.class, name = "open-loot-box"),
        @JsonSubTypes.Type(value = AwakeObjectRequirement.class, name = "awake-object"),
        @JsonSubTypes.Type(value = WorldRequirement.class, name = "world"),
        @JsonSubTypes.Type(value = LogInRequirement.class, name = "log-in"),
        @JsonSubTypes.Type(value = UseItemRequirement.class, name = "use-item"),
        @JsonSubTypes.Type(value = PlayTimeRequirement.class, name = "play-time"),
})
@Data
public abstract class Requirement {

    private String id;

}
