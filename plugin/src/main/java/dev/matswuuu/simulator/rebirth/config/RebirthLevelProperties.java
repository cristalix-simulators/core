package dev.matswuuu.simulator.rebirth.config;

import dev.matswuuu.simulator.number.BigNumber;
import jakarta.validation.constraints.Min;
import lombok.Data;

import java.util.Collections;
import java.util.Map;
import java.util.Set;

@Data
public class RebirthLevelProperties {

    @Min(1)
    private int rebirth;
    private Map<String, BigNumber> resourceRequirements = Collections.emptyMap();
    private Set<String> questRequirements = Collections.emptySet();

}
