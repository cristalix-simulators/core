package dev.matswuuu.simulator.lootbox;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import dev.matswuuu.simulator.lootbox.option.MultipleOpenOption;
import dev.matswuuu.simulator.lootbox.option.SpeedRollOption;
import dev.matswuuu.simulator.stat.range.PercentStatRange;

@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        property = "type"
)
@JsonSubTypes({
        @JsonSubTypes.Type(value = MultipleOpenOption.class, name = MultipleOpenOption.TYPE),
        @JsonSubTypes.Type(value = SpeedRollOption.class, name = SpeedRollOption.TYPE)
})
public abstract class LootBoxOptionMixin {

}
