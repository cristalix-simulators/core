package dev.matswuuu.simulator.world.payload;

import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.requirement.RequirementData;
import dev.matswuuu.simulator.requirement.RequirementDescription;
import dev.matswuuu.simulator.util.Description;
import dev.matswuuu.simulator.world.WorldEntity;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Collections;
import java.util.List;
import java.util.Map;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class RequestWorldDataPayload {

    public static final String REQUEST = "sim:world-d-req";
    public static final String RESPONSE = "sim:world-d-res";

    private String worldId;
    private Map<String, List<WorldEntity>> entities = Collections.emptyMap();
    private List<RequirementData> requirements = Collections.emptyList();

    public RequestWorldDataPayload(String worldId) {
        this.worldId = worldId;
    }

}