package dev.matswuuu.simulator.stat.config;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import dev.matswuuu.simulator.stat.FlatStat;
import dev.matswuuu.simulator.stat.PercentStat;
import dev.matswuuu.simulator.stat.range.FlatStatRange;
import dev.matswuuu.simulator.stat.range.PercentStatRange;

@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        property = "type"
)
@JsonSubTypes({
        @JsonSubTypes.Type(value = FlatStatDefinition.class, name = FlatStat.TYPE),
        @JsonSubTypes.Type(value = PercentStatDefinition.class, name = PercentStat.TYPE)
})
public abstract class StatDefinitionMixin {

}
