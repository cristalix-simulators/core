package dev.matswuuu.simulator.stat;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import dev.matswuuu.simulator.stat.range.FlatStatRange;
import dev.matswuuu.simulator.stat.range.PercentStatRange;

@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        property = "type"
)
@JsonSubTypes({
        @JsonSubTypes.Type(value = FlatStat.class, name = FlatStat.TYPE),
        @JsonSubTypes.Type(value = PercentStat.class, name = PercentStat.TYPE)
})
public abstract class StatMixin {

}
